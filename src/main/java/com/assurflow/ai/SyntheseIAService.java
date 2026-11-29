package com.assurflow.ai;

import com.assurflow.service.stats.PointMensuel;
import com.assurflow.service.stats.TableauAdmin;
import com.assurflow.service.stats.TableauAgent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Synthèse IA des statistiques de l'administrateur (document de conception, section 8) :
 * le modèle reçoit uniquement des indicateurs <b>agrégés</b> (compteurs, montants totaux,
 * taux) et renvoie un commentaire. Aucun nom, e-mail, numéro de client ou de contrat n'est
 * envoyé : {@link #indicateurs(TableauAdmin)} ne lit que les totaux du tableau.
 */
@Service
public class SyntheseIAService {

    private static final Logger JOURNAL = LoggerFactory.getLogger(SyntheseIAService.class);

    static final String CONSIGNE = """
            Tu es analyste d'une compagnie d'assurance. On te fournit les indicateurs agrégés \
            d'une période. Rédige en français une synthèse de 3 à 5 paragraphes courts, en texte \
            simple sans titres ni mise en forme : tendances (activité, revenus, sinistres), \
            points d'attention et une ou deux pistes d'action. Ne cite que les chiffres fournis, \
            n'en invente aucun et ne fais pas de calcul qui ne s'appuie pas sur eux. Un \
            indicateur noté « non calculable » n'a pas de données sur la période.""";
    static final String SANS_REPONSE = "Le modèle n'a pas renvoyé de synthèse. Réessayez dans un instant.";

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);

    private final LlmClient llm;

    public SyntheseIAService(LlmClient llm) {
        this.llm = llm;
    }

    /** Faux quand {@code AI_API_KEY} ou {@code AI_MODEL} manque. */
    public boolean estConfigure() {
        return !(llm instanceof LlmNonConfigure);
    }

    /**
     * Commentaire du modèle sur les indicateurs du tableau.
     *
     * @throws LlmIndisponibleException assistant non configuré ou fournisseur injoignable
     */
    public String analyser(TableauAdmin tableau) {
        Objects.requireNonNull(tableau);
        String indicateurs = indicateurs(tableau);
        JOURNAL.debug("Consigne et indicateurs envoyés au modèle pour la synthèse :\n{}\n{}", CONSIGNE, indicateurs);
        LlmReponse reponse = llm.envoyer(CONSIGNE, List.of(LlmMessage.utilisateur(indicateurs)), List.of());
        String texte = reponse.texte();
        return texte == null || texte.isBlank() ? SANS_REPONSE : texte.strip();
    }

    /** Texte envoyé au modèle : uniquement des totaux, des taux et des libellés de catégories. */
    static String indicateurs(TableauAdmin t) {
        TableauAgent a = t.activite();
        StringBuilder texte = new StringBuilder();
        texte.append("Période : du ").append(a.du().format(FORMAT_DATE))
                .append(" au ").append(a.au().format(FORMAT_DATE)).append(".\n\n");

        texte.append("Activité\n");
        ligne(texte, "Clients (total, à ce jour)", String.valueOf(a.clientsTotal()));
        ligne(texte, "Nouveaux clients sur la période", String.valueOf(a.nouveauxClients()));
        ligne(texte, "Contrats actifs (à ce jour)", String.valueOf(a.contratsActifs()));
        ligne(texte, "Sinistres déclarés sur la période et pas encore décidés", String.valueOf(a.sinistresEnCours()));
        ligne(texte, "Contrats par statut (à ce jour)", repartition(a.contratsParStatut()));
        ligne(texte, "Contrats créés par mois", mensuel(a.contratsParMois(), false));
        ligne(texte, "Sinistres déclarés par statut", repartition(a.sinistresParStatut()));
        ligne(texte, "Sinistres déclarés par type", repartition(a.sinistresParType()));
        // Les libellés libres du catalogue peuvent contenir des données personnelles.

        texte.append("\nFinances\n");
        ligne(texte, "Chiffre d'affaires encaissé sur la période", euros(t.chiffreAffaires()));
        ligne(texte, "Primes annuelles des contrats actifs (à ce jour)", euros(t.primesContratsActifs()));
        ligne(texte, "Indemnisations versées sur la période", euros(t.indemnisationsVersees()));
        ligne(texte, "Revenus encaissés par mois", mensuel(t.revenusParMois(), true));

        texte.append("\nPerformance\n");
        ligne(texte, "Taux de sinistralité (indemnisations / primes encaissées)", pourcentage(t.tauxSinistralite()));
        ligne(texte, "Taux de refus des sinistres décidés", pourcentage(t.tauxRefus()));
        ligne(texte, "Taux de renouvellement des contrats arrivés à échéance", pourcentage(t.tauxRenouvellement()));
        ligne(texte, "Échéances en retard parmi celles en attente (à ce jour)", pourcentage(t.tauxEcheancesEnRetard()));
        ligne(texte, "Délai moyen de traitement d'un sinistre", t.delaiMoyenTraitementJours() == null
                ? "non calculable"
                : BigDecimal.valueOf(t.delaiMoyenTraitementJours()).setScale(1, RoundingMode.HALF_UP)
                        .toPlainString().replace('.', ',') + " jours");
        return texte.toString();
    }

    private static void ligne(StringBuilder texte, String libelle, String valeur) {
        texte.append("- ").append(libelle).append(" : ").append(valeur).append('\n');
    }

    private static String repartition(Map<? extends Enum<?>, Long> valeurs) {
        if (valeurs == null || valeurs.isEmpty()) {
            return "aucun";
        }
        StringBuilder texte = new StringBuilder();
        valeurs.forEach((cle, nombre) -> texte.append(texte.isEmpty() ? "" : ", ").append(cle.name()).append(" ").append(nombre));
        return texte.toString();
    }

    private static String mensuel(List<PointMensuel> points, boolean enEuros) {
        if (points == null || points.isEmpty()) {
            return "aucun";
        }
        StringBuilder texte = new StringBuilder();
        for (PointMensuel point : points) {
            texte.append(texte.isEmpty() ? "" : ", ").append(point.mois().format(FORMAT_MOIS)).append(" ")
                    .append(enEuros ? euros(point.valeur()) : point.valeur().stripTrailingZeros().toPlainString());
        }
        return texte.toString();
    }

    static String euros(BigDecimal montant) {
        if (montant == null) {
            return "non calculable";
        }
        return montant.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + " €";
    }

    static String pourcentage(BigDecimal taux) {
        if (taux == null) {
            return "non calculable";
        }
        return taux.multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP)
                .toPlainString().replace('.', ',') + " %";
    }
}
