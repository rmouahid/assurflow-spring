package com.assurflow.service.stats;

import java.math.BigDecimal;
import java.util.List;

/**
 * Statistiques globales de l'administrateur pour une période {@code [du, au]} : l'activité
 * (le même tableau que l'agent) plus les indicateurs financiers et de performance
 * (document de conception, section 9).
 *
 * <p>Les getters existent pour les JSP : l'EL de Tomcat 10.1 ne lit pas les composants d'un record.
 * Un taux ou un délai vaut {@code null} quand il n'y a rien à diviser ; la page affiche alors « — ».
 *
 * @param activite tableau de l'agent sur la même période
 * @param chiffreAffaires paiements encaissés sur la période
 * @param primesContratsActifs primes annuelles des contrats actifs, à ce jour
 * @param indemnisationsVersees indemnisations versées sur la période
 * @param revenusParMois paiements encaissés chaque mois de la période
 * @param tauxSinistralite indemnisations / primes encaissées (peut dépasser 1)
 * @param tauxRefus sinistres refusés parmi ceux décidés sur la période
 * @param tauxRenouvellement contrats arrivés à échéance sur la période et renouvelés
 * @param tauxEcheancesEnRetard échéances en attente déjà dépassées, à ce jour
 * @param delaiMoyenTraitementJours délai moyen entre déclaration et décision, en jours
 */
public record TableauAdmin(TableauAgent activite, BigDecimal chiffreAffaires, BigDecimal primesContratsActifs,
                           BigDecimal indemnisationsVersees, List<PointMensuel> revenusParMois,
                           BigDecimal tauxSinistralite, BigDecimal tauxRefus, BigDecimal tauxRenouvellement,
                           BigDecimal tauxEcheancesEnRetard, Double delaiMoyenTraitementJours) {

    public TableauAgent getActivite() {
        return activite;
    }

    public BigDecimal getChiffreAffaires() {
        return chiffreAffaires;
    }

    public BigDecimal getPrimesContratsActifs() {
        return primesContratsActifs;
    }

    public BigDecimal getIndemnisationsVersees() {
        return indemnisationsVersees;
    }

    public List<PointMensuel> getRevenusParMois() {
        return revenusParMois;
    }

    public BigDecimal getTauxSinistralite() {
        return tauxSinistralite;
    }

    public BigDecimal getTauxRefus() {
        return tauxRefus;
    }

    public BigDecimal getTauxRenouvellement() {
        return tauxRenouvellement;
    }

    public BigDecimal getTauxEcheancesEnRetard() {
        return tauxEcheancesEnRetard;
    }

    public Double getDelaiMoyenTraitementJours() {
        return delaiMoyenTraitementJours;
    }
}
