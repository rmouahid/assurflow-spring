package com.assurflow.service;

import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.repository.StatistiqueRepository;
import com.assurflow.repository.StatistiqueRepository.Rapport;
import com.assurflow.service.stats.TableauAdmin;
import com.assurflow.service.stats.TableauAgent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Statistiques des tableaux de bord (document de conception, section 9). Les chiffres viennent de
 * {@link StatistiqueRepository}, en JDBC ; ce service vérifie la période, calcule les taux et
 * assemble ce que l'écran affiche.
 *
 * <p><strong>Taux</strong> : une fraction entre 0 et 1 (sauf la sinistralité, qui peut dépasser 1),
 * arrondie à {@value #DECIMALES_TAUX} décimales, soit un pourcentage à 1 décimale (0,123 = 12,3 %).
 * Un dénominateur nul donne {@code null}, que la page affiche « — ».
 */
@Service
public class StatistiqueService {

    public static final String PERIODE_INVALIDE = "La période n'est pas valide.";

    /** Décimales d'un taux : 3 pour un pourcentage à 1 décimale. */
    static final int DECIMALES_TAUX = 3;

    private final StatistiqueRepository statistiques;
    private final Clock horloge;

    @Autowired
    public StatistiqueService(StatistiqueRepository statistiques) {
        this(statistiques, Clock.systemDefaultZone());
    }

    StatistiqueService(StatistiqueRepository statistiques, Clock horloge) {
        this.statistiques = statistiques;
        this.horloge = horloge;
    }

    /**
     * Début de la période par défaut, les 12 derniers mois : le 1er du mois d'il y a 11 mois (le
     * 29/11/2026 donne le 01/12/2025), pour 12 mois entiers sur les courbes.
     */
    public static LocalDate debutParDefaut(LocalDate aujourdhui) {
        return aujourdhui.minusMonths(11).withDayOfMonth(1);
    }

    /** Date du jour, fin de la période par défaut. */
    public LocalDate aujourdhui() {
        return LocalDate.now(horloge);
    }

    /**
     * Tableau de bord de l'agent sur {@code [du, au]}, bornes incluses ; une période d'un seul jour
     * est acceptée.
     *
     * @throws RegleMetierException si une date manque, si {@code au} est avant {@code du} ou après
     *                              aujourd'hui
     */
    @Transactional(readOnly = true)
    public TableauAgent tableauAgent(LocalDate du, LocalDate au) {
        verifierPeriode(du, au);
        Map<StatutContrat, Long> contrats = statistiques.contratsParStatut();
        Map<StatutSinistre, Long> sinistres = statistiques.sinistresParStatut(du, au);
        long enCours = sinistres.getOrDefault(StatutSinistre.DECLARE, 0L)
                + sinistres.getOrDefault(StatutSinistre.EN_ANALYSE, 0L);
        return new TableauAgent(du, au,
                statistiques.clientsTotal(),
                statistiques.nouveauxClients(du, au),
                contrats.getOrDefault(StatutContrat.ACTIF, 0L),
                enCours,
                contrats,
                statistiques.contratsParMois(du, au),
                sinistres,
                statistiques.sinistresParType(du, au),
                statistiques.clientsParType());
    }

    /**
     * Statistiques globales de l'administrateur sur {@code [du, au]} : le tableau de l'agent et les
     * indicateurs financiers et de performance.
     *
     * @throws RegleMetierException comme {@link #tableauAgent}
     */
    @Transactional(readOnly = true)
    public TableauAdmin tableauAdmin(LocalDate du, LocalDate au) {
        TableauAgent activite = tableauAgent(du, au);
        BigDecimal encaisse = statistiques.chiffreAffaires(du, au);
        BigDecimal indemnise = statistiques.indemnisationsVersees(du, au);
        return new TableauAdmin(activite,
                encaisse,
                statistiques.primesContratsActifs(),
                indemnise,
                statistiques.revenusParMois(du, au),
                taux(indemnise, encaisse),
                taux(statistiques.refusesEtDecides(du, au)),
                taux(statistiques.renouvelesEtEchus(du, au)),
                taux(statistiques.echeancesEnRetard(aujourdhui())),
                arrondirJours(statistiques.delaiMoyenTraitementJours(du, au)));
    }

    /** Période valide : deux dates, {@code du ≤ au ≤ aujourd'hui}. */
    public void verifierPeriode(LocalDate du, LocalDate au) {
        if (du == null || au == null || au.isBefore(du) || au.isAfter(aujourdhui())) {
            throw new RegleMetierException(PERIODE_INVALIDE);
        }
    }

    static BigDecimal taux(Rapport r) {
        return taux(BigDecimal.valueOf(r.numerateur()), BigDecimal.valueOf(r.denominateur()));
    }

    /** {@code numerateur / denominateur} à {@value #DECIMALES_TAUX} décimales ; {@code null} si on divise par 0. */
    static BigDecimal taux(BigDecimal numerateur, BigDecimal denominateur) {
        if (numerateur == null || denominateur == null || denominateur.signum() == 0) {
            return null;
        }
        return numerateur.divide(denominateur, DECIMALES_TAUX, RoundingMode.HALF_UP);
    }

    /** Délai à 1 décimale ; {@code null} reste {@code null}. */
    static Double arrondirJours(Double jours) {
        return jours == null ? null : BigDecimal.valueOf(jours).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }
}
