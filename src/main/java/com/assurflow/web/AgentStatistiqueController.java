package com.assurflow.web;

import com.assurflow.service.StatistiqueService;
import com.assurflow.service.stats.TableauAgent;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Tableau de bord de l'agent (et de l'admin) : clients, contrats et sinistres de la période. */
@Controller
public class AgentStatistiqueController {

    private final StatistiqueService statistiques;
    private final GraphiquesStatistiques graphiques;

    public AgentStatistiqueController(StatistiqueService statistiques, GraphiquesStatistiques graphiques) {
        this.statistiques = statistiques;
        this.graphiques = graphiques;
    }

    @GetMapping("/agent/statistiques")
    public String tableau(@RequestParam(required = false) String du, @RequestParam(required = false) String au,
                          Model model) {
        TableauAgent tableau = PeriodeStatistiques.appliquer(du, au, statistiques, statistiques::tableauAgent, model);
        model.addAttribute("tableau", tableau);
        model.addAttribute("donneesJson", graphiques.agent(tableau));
        return "agent/statistiques";
    }
}
