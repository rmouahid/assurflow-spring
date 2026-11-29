package com.assurflow.web;

import com.assurflow.service.ClientService;
import com.assurflow.service.ContratService;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Clients vus par l'agent et l'administrateur : recherche paginée et fiche avec les contrats. */
@Controller
@RequestMapping("/agent/clients")
public class AgentClientController {

    private final ClientService clients;
    private final ContratService contrats;

    public AgentClientController(ClientService clients, ContratService contrats) {
        this.clients = clients;
        this.contrats = contrats;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q,
                        @RequestParam(defaultValue = "0") String page, Model model) {
        String texte = q == null ? "" : q.trim();
        model.addAttribute("page", clients.rechercher(texte, AdminUtilisateurController.numeroPage(page)));
        model.addAttribute("q", texte);
        model.addAttribute("filtresUrl", AdminUtilisateurController.filtresUrl(Map.of("q", texte)));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return "agent/clients";
    }

    @GetMapping("/{id:\\d{1,18}}")
    public String fiche(@PathVariable Long id, Model model) {
        model.addAttribute("client", clients.trouver(id));
        model.addAttribute("contrats", contrats.contratsDuClient(id));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        return "agent/client";
    }
}
