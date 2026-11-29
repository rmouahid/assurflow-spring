package com.assurflow.repository;

import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutPaiement;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import com.assurflow.service.stats.PointMensuel;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Indicateurs des tableaux de bord en SQL, avec {@link JdbcTemplate} (document de conception,
 * sections 3 et 9) : le CRUD passe par JPA, les statistiques par JDBC. Mêmes requêtes que le
 * {@code StatistiqueDao} de la version J2EE. Chaque valeur est un paramètre lié ({@code ?}) ;
 * aucune n'est jamais concaténée dans le SQL.
 *
 * <p><strong>Périodes</strong> : {@code du} et {@code au} sont inclus tous les deux. Pour une
 * colonne horodatée, la période va de {@code du} à 00:00 jusqu'au lendemain de {@code au} exclu.
 *
 * <p>Ce dépôt ne renvoie que des comptes et des montants bruts ; les taux (divisions) sont
 * calculés par {@code StatistiqueService}.
 */
@Repository
public class StatistiqueRepository {

    static final String CLIENTS_TOTAL = "SELECT COUNT(*) FROM client";

    static final String NOUVEAUX_CLIENTS = "SELECT COUNT(*) FROM client cl"
            + " JOIN utilisateur u ON u.id = cl.utilisateur_id"
            + " WHERE u.date_creation >= ? AND u.date_creation < ?";

    static final String CLIENTS_PAR_TYPE = "SELECT t.nom, COUNT(DISTINCT c.client_id) FROM type_assurance t"
            + " LEFT JOIN contrat c ON c.type_assurance_id = t.id AND c.statut = ?"
            + " GROUP BY t.id, t.nom ORDER BY t.nom, t.id";

    static final String CONTRATS_PAR_STATUT = "SELECT statut, COUNT(*) FROM contrat GROUP BY statut";

    static final String CONTRATS_PAR_MOIS = "SELECT CAST(EXTRACT(YEAR FROM date_creation) AS INTEGER),"
            + " CAST(EXTRACT(MONTH FROM date_creation) AS INTEGER), COUNT(*) FROM contrat"
            + " WHERE date_creation >= ? AND date_creation < ? GROUP BY 1, 2";

    static final String SINISTRES_PAR_STATUT = "SELECT statut, COUNT(*) FROM sinistre"
            + " WHERE date_declaration >= ? AND date_declaration < ? GROUP BY statut";

    static final String SINISTRES_PAR_TYPE = "SELECT type_sinistre, COUNT(*) FROM sinistre"
            + " WHERE date_declaration >= ? AND date_declaration < ? GROUP BY type_sinistre";

    static final String CHIFFRE_AFFAIRES = "SELECT COALESCE(SUM(montant), 0) FROM paiement"
            + " WHERE statut = ? AND date_paiement >= ? AND date_paiement <= ?";

    static final String REVENUS_PAR_MOIS = "SELECT CAST(EXTRACT(YEAR FROM date_paiement) AS INTEGER),"
            + " CAST(EXTRACT(MONTH FROM date_paiement) AS INTEGER), SUM(montant) FROM paiement"
            + " WHERE statut = ? AND date_paiement >= ? AND date_paiement <= ? GROUP BY 1, 2";

    static final String PRIMES_CONTRATS_ACTIFS = "SELECT COALESCE(SUM(prime), 0) FROM contrat WHERE statut = ?";

    // la date d'indemnisation est celle de l'historique, ou la date de décision s'il n'y a pas d'historique
    static final String INDEMNISATIONS_VERSEES = "SELECT COALESCE(SUM(s.montant_indemnisation), 0) FROM sinistre s"
            + " LEFT JOIN (SELECT sinistre_id, MAX(date_changement) AS date_indemnisation"
            + " FROM historique_statut_sinistre WHERE nouveau_statut = ? GROUP BY sinistre_id) h"
            + " ON h.sinistre_id = s.id"
            + " WHERE s.statut = ? AND COALESCE(h.date_indemnisation, s.date_decision) >= ?"
            + " AND COALESCE(h.date_indemnisation, s.date_decision) < ?";

    static final String DELAI_MOYEN_TRAITEMENT = "SELECT AVG(EXTRACT(EPOCH FROM (date_decision - date_declaration)))"
            + " / 86400 FROM sinistre WHERE date_decision >= ? AND date_decision < ?";

    static final String REFUSES_ET_DECIDES = "SELECT COALESCE(SUM(CASE WHEN statut = ? THEN 1 ELSE 0 END), 0),"
            + " COUNT(*) FROM sinistre WHERE date_decision >= ? AND date_decision < ? AND statut IN (?, ?, ?)";

    static final String RENOUVELES_ET_ECHUS = "SELECT COUNT(r.id), COUNT(*) FROM contrat c"
            + " LEFT JOIN contrat r ON r.contrat_origine_id = c.id"
            + " WHERE c.date_fin >= ? AND c.date_fin <= ? AND c.statut NOT IN (?, ?)";

    static final String ECHEANCES_EN_RETARD = "SELECT COALESCE(SUM(CASE WHEN date_echeance < ? THEN 1 ELSE 0 END), 0),"
            + " COUNT(*) FROM paiement WHERE statut = ?";

    /** Numérateur et dénominateur d'un taux, avant division. */
    public record Rapport(long numerateur, long denominateur) {
    }

    private final JdbcTemplate jdbc;

    public StatistiqueRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // --- Clients, contrats, sinistres ---

    /** Nombre total de clients. */
    public long clientsTotal() {
        return compter(CLIENTS_TOTAL);
    }

    /** Clients dont le compte a été créé dans la période {@code [du, au]}. */
    public long nouveauxClients(LocalDate du, LocalDate au) {
        return compter(NOUVEAUX_CLIENTS, debut(du), finExclue(au));
    }

    /**
     * Nombre de clients ayant au moins un contrat {@code ACTIF}, par nom de type d'assurance, triés
     * par nom. Tous les types y sont, même sans client (0) ; un client qui a des contrats actifs de
     * deux types compte dans les deux.
     */
    public Map<String, Long> clientsParType() {
        Map<String, Long> resultat = new LinkedHashMap<>();
        jdbc.query(CLIENTS_PAR_TYPE, (ResultSet rs) -> {
            resultat.merge(rs.getString(1), rs.getLong(2), Long::sum);
        }, StatutContrat.ACTIF.name());
        return resultat;
    }

    /** Nombre de contrats par statut, aujourd'hui ; chaque statut est présent (0 si aucun). */
    public Map<StatutContrat, Long> contratsParStatut() {
        return parEnum(CONTRATS_PAR_STATUT, StatutContrat.class);
    }

    /** Contrats créés chaque mois de {@code [du, au]}, dans l'ordre ; un mois sans création vaut 0. */
    public List<PointMensuel> contratsParMois(LocalDate du, LocalDate au) {
        Map<YearMonth, BigDecimal> parMois = new HashMap<>();
        jdbc.query(CONTRATS_PAR_MOIS, (ResultSet rs) -> {
            parMois.put(YearMonth.of(rs.getInt(1), rs.getInt(2)), BigDecimal.valueOf(rs.getLong(3)));
        }, debut(du), finExclue(au));
        return completerMois(du, au, parMois);
    }

    /** Sinistres déclarés dans {@code [du, au]}, par statut ; chaque statut est présent. */
    public Map<StatutSinistre, Long> sinistresParStatut(LocalDate du, LocalDate au) {
        return parEnum(SINISTRES_PAR_STATUT, StatutSinistre.class, debut(du), finExclue(au));
    }

    /** Sinistres déclarés dans {@code [du, au]}, par type ; chaque type est présent. */
    public Map<TypeSinistre, Long> sinistresParType(LocalDate du, LocalDate au) {
        return parEnum(SINISTRES_PAR_TYPE, TypeSinistre.class, debut(du), finExclue(au));
    }

    // --- Financier et performance (administrateur) ---

    /** Chiffre d'affaires : total des paiements {@code PAYE} dont la date de paiement est dans {@code [du, au]}. */
    public BigDecimal chiffreAffaires(LocalDate du, LocalDate au) {
        return montant(CHIFFRE_AFFAIRES, StatutPaiement.PAYE.name(), jour(du), jour(au));
    }

    /** Paiements encaissés chaque mois de {@code [du, au]}, dans l'ordre ; un mois sans paiement vaut 0. */
    public List<PointMensuel> revenusParMois(LocalDate du, LocalDate au) {
        Map<YearMonth, BigDecimal> parMois = new HashMap<>();
        jdbc.query(REVENUS_PAR_MOIS, (ResultSet rs) -> {
            parMois.put(YearMonth.of(rs.getInt(1), rs.getInt(2)), rs.getBigDecimal(3));
        }, StatutPaiement.PAYE.name(), jour(du), jour(au));
        return completerMois(du, au, parMois);
    }

    /** Somme des primes annuelles des contrats {@code ACTIF}, aujourd'hui. */
    public BigDecimal primesContratsActifs() {
        return montant(PRIMES_CONTRATS_ACTIFS, StatutContrat.ACTIF.name());
    }

    /**
     * Total des indemnisations des sinistres indemnisés dans {@code [du, au]}. La date retenue est
     * celle du passage à {@code INDEMNISE} dans l'historique ; sans historique (données importées),
     * c'est la date de décision.
     */
    public BigDecimal indemnisationsVersees(LocalDate du, LocalDate au) {
        String indemnise = StatutSinistre.INDEMNISE.name();
        return montant(INDEMNISATIONS_VERSEES, indemnise, indemnise, debut(du), finExclue(au));
    }

    /**
     * Délai moyen en jours entre déclaration et décision (acceptation ou refus) des sinistres
     * décidés dans {@code [du, au]} ; {@code null} si aucun ne l'a été.
     */
    public Double delaiMoyenTraitementJours(LocalDate du, LocalDate au) {
        return jdbc.queryForObject(DELAI_MOYEN_TRAITEMENT, Double.class, debut(du), finExclue(au));
    }

    /** Sinistres refusés / sinistres décidés (acceptés, refusés ou indemnisés) dans {@code [du, au]}. */
    public Rapport refusesEtDecides(LocalDate du, LocalDate au) {
        return rapport(REFUSES_ET_DECIDES, StatutSinistre.REFUSE.name(), debut(du), finExclue(au),
                StatutSinistre.ACCEPTE.name(), StatutSinistre.REFUSE.name(), StatutSinistre.INDEMNISE.name());
    }

    /**
     * Contrats renouvelés / contrats arrivés à échéance dans {@code [du, au]} ; les contrats résiliés
     * ou jamais validés ({@code EN_ATTENTE}) ne comptent pas.
     */
    public Rapport renouvelesEtEchus(LocalDate du, LocalDate au) {
        return rapport(RENOUVELES_ET_ECHUS, jour(du), jour(au),
                StatutContrat.EN_ATTENTE.name(), StatutContrat.RESILIE.name());
    }

    /** Échéances en attente dépassées au {@code aujourdhui} / échéances en attente. */
    public Rapport echeancesEnRetard(LocalDate aujourdhui) {
        return rapport(ECHEANCES_EN_RETARD, jour(aujourdhui), StatutPaiement.EN_ATTENTE.name());
    }

    // --- Outils ---

    /**
     * Un point par mois de {@code du} à {@code au} inclus, dans l'ordre ; un mois absent de
     * {@code valeurs} vaut 0. Du 1er décembre au 30 novembre : 12 points.
     */
    static List<PointMensuel> completerMois(LocalDate du, LocalDate au, Map<YearMonth, BigDecimal> valeurs) {
        List<PointMensuel> points = new ArrayList<>();
        YearMonth dernier = YearMonth.from(au);
        for (YearMonth mois = YearMonth.from(du); !mois.isAfter(dernier); mois = mois.plusMonths(1)) {
            points.add(new PointMensuel(mois, valeurs.getOrDefault(mois, BigDecimal.ZERO)));
        }
        return points;
    }

    private long compter(String sql, Object... parametres) {
        Long n = jdbc.queryForObject(sql, Long.class, parametres);
        return n == null ? 0L : n;
    }

    private BigDecimal montant(String sql, Object... parametres) {
        BigDecimal m = jdbc.queryForObject(sql, BigDecimal.class, parametres);
        return m == null ? BigDecimal.ZERO : m;
    }

    private Rapport rapport(String sql, Object... parametres) {
        return jdbc.queryForObject(sql, (rs, i) -> new Rapport(rs.getLong(1), rs.getLong(2)), parametres);
    }

    /**
     * Requête (nom d'une constante, nombre) rangée dans une map où toutes les constantes de l'enum
     * sont présentes, à 0 par défaut ; une valeur inconnue (donnée corrompue) est ignorée.
     */
    private <E extends Enum<E>> Map<E, Long> parEnum(String sql, Class<E> type, Object... parametres) {
        Map<E, Long> resultat = new EnumMap<>(type);
        for (E constante : type.getEnumConstants()) {
            resultat.put(constante, 0L);
        }
        jdbc.query(sql, (ResultSet rs) -> {
            for (E constante : type.getEnumConstants()) {
                if (constante.name().equals(rs.getString(1))) {
                    resultat.put(constante, rs.getLong(2));
                }
            }
        }, parametres);
        return resultat;
    }

    /** Début de la période : {@code du} à minuit. */
    static Timestamp debut(LocalDate du) {
        return Timestamp.valueOf(du.atStartOfDay());
    }

    /** Fin exclue de la période : le lendemain de {@code au} à minuit. */
    static Timestamp finExclue(LocalDate au) {
        return Timestamp.valueOf(au.plusDays(1).atStartOfDay());
    }

    /** Un jour, pour les colonnes {@code DATE} (bornes incluses). */
    static Date jour(LocalDate date) {
        return Date.valueOf(date);
    }
}
