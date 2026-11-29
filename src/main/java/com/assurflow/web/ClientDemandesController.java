package com.assurflow.web;

import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.HistoriqueService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.dto.DemandeLigne;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Affiche l'historique des demandes du client connecté. */
@Controller
public class ClientDemandesController {

    private final HistoriqueService historique;

    public ClientDemandesController(HistoriqueService historique) {
        this.historique = historique;
    }

    @GetMapping("/client/demandes")
    public String liste(@AuthenticationPrincipal CompteUtilisateur compte,
                        @RequestParam(defaultValue = "") String type, Model model) {
        var demandes = historique.demandesDuClient(ClientSinistreController.clientId(compte));
        String typeSelectionne = type.trim();
        if (DemandeLigne.SOUSCRIPTION.equals(typeSelectionne) || DemandeLigne.SINISTRE.equals(typeSelectionne)) {
            demandes = demandes.stream().filter(demande -> typeSelectionne.equals(demande.type())).toList();
            model.addAttribute("typeSelectionne", typeSelectionne);
        }

        model.addAttribute("demandes", demandes);
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return "client/demandes";
    }

    @ExceptionHandler(IntrouvableException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }
}
