package com.assurflow.web;

import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.ContratService;
import com.assurflow.service.IntrouvableException;
import com.assurflow.service.PaiementService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Échéances et historique des paiements du client connecté, éventuellement limités à un de ses
 * contrats ({@code ?contrat={id}}) ; le contrat d'un autre client donne la page 404.
 */
@Controller
public class ClientPaiementController {

    private final PaiementService paiements;
    private final ContratService contrats;

    public ClientPaiementController(PaiementService paiements, ContratService contrats) {
        this.paiements = paiements;
        this.contrats = contrats;
    }

    @GetMapping("/client/paiements")
    public String paiements(@RequestParam(required = false) String contrat,
                            @AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        Long clientId = compte.getClientId();
        if (clientId == null) {
            throw new IntrouvableException(ContratService.CLIENT_INTROUVABLE);
        }
        Long contratId = null;
        if (contrat != null) {
            if (!contrat.matches("[1-9]\\d{0,17}")) {
                throw new IntrouvableException(ContratService.CONTRAT_INTROUVABLE);
            }
            model.addAttribute("contrat", contrats.trouverPourClient(Long.valueOf(contrat), clientId));
            contratId = Long.valueOf(contrat);
        }
        model.addAttribute("resume", paiements.resumeClient(clientId, contratId));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return "client/paiements";
    }
}
