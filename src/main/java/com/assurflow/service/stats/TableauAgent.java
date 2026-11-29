package com.assurflow.service.stats;

import com.assurflow.model.StatutContrat;
import com.assurflow.model.StatutSinistre;
import com.assurflow.model.TypeSinistre;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Tout ce qu'affiche le tableau de bord de l'agent pour une période {@code [du, au]}
 * (document de conception, section 9).
 *
 * <p>Les getters existent pour les JSP : l'EL de Tomcat 10.1 ne lit pas les composants d'un record.
 *
 * @param clientsTotal nombre total de clients, quelle que soit la période
 * @param nouveauxClients clients inscrits dans la période
 * @param contratsActifs contrats actifs aujourd'hui
 * @param sinistresEnCours sinistres déclarés dans la période qui attendent encore une décision
 *                         ({@code DECLARE} ou {@code EN_ANALYSE})
 * @param contratsParStatut tous les contrats par statut, aujourd'hui
 * @param contratsParMois contrats créés chaque mois de la période
 * @param sinistresParStatut sinistres déclarés dans la période, par statut
 * @param sinistresParType sinistres déclarés dans la période, par type
 * @param clientsParType clients ayant un contrat actif, par type d'assurance, aujourd'hui
 */
public record TableauAgent(LocalDate du, LocalDate au, long clientsTotal, long nouveauxClients,
                           long contratsActifs, long sinistresEnCours,
                           Map<StatutContrat, Long> contratsParStatut, List<PointMensuel> contratsParMois,
                           Map<StatutSinistre, Long> sinistresParStatut, Map<TypeSinistre, Long> sinistresParType,
                           Map<String, Long> clientsParType) {

    public LocalDate getDu() {
        return du;
    }

    public LocalDate getAu() {
        return au;
    }

    public long getClientsTotal() {
        return clientsTotal;
    }

    public long getNouveauxClients() {
        return nouveauxClients;
    }

    public long getContratsActifs() {
        return contratsActifs;
    }

    public long getSinistresEnCours() {
        return sinistresEnCours;
    }

    public Map<StatutContrat, Long> getContratsParStatut() {
        return contratsParStatut;
    }

    public List<PointMensuel> getContratsParMois() {
        return contratsParMois;
    }

    public Map<StatutSinistre, Long> getSinistresParStatut() {
        return sinistresParStatut;
    }

    public Map<TypeSinistre, Long> getSinistresParType() {
        return sinistresParType;
    }

    public Map<String, Long> getClientsParType() {
        return clientsParType;
    }
}
