package com.assurflow.service;

import com.assurflow.service.dto.DemandeLigne;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Historique commun des souscriptions et des sinistres d'un client. */
@Service
public class HistoriqueService {

    private final ContratService contrats;
    private final SinistreService sinistres;

    public HistoriqueService(ContratService contrats, SinistreService sinistres) {
        this.contrats = contrats;
        this.sinistres = sinistres;
    }

    /** Liste les demandes du client de la plus récente à la plus ancienne. */
    @Transactional(readOnly = true)
    public List<DemandeLigne> demandesDuClient(Long clientId) {
        var souscriptions = contrats.contratsDuClient(clientId).stream()
                .map(c -> new DemandeLigne(DemandeLigne.SOUSCRIPTION, c.getNumero(), c.getDateCreation(),
                        c.getStatut().name(), "/client/contrats/" + c.getId()));
        var declarations = sinistres.sinistresDuClient(clientId).stream()
                .map(s -> new DemandeLigne(DemandeLigne.SINISTRE, s.getNumero(), s.getDateDeclaration(),
                        s.getStatut().name(), "/client/sinistres/" + s.getId()));
        return Stream.concat(souscriptions, declarations)
                .sorted(Comparator.comparing(DemandeLigne::date).reversed())
                .toList();
    }
}
