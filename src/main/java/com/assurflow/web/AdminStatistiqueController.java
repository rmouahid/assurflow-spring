package com.assurflow.web;

import com.assurflow.service.StatistiqueService;
import com.assurflow.service.stats.TableauAdmin;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Statistiques globales de l'administrateur : l'activité (comme l'agent), plus les finances, la
 * courbe des revenus et les indicateurs de performance.
 */
@Controller
@RequestMapping("/admin/statistiques")
public class AdminStatistiqueController {

    private final StatistiqueService statistiques;
    private final GraphiquesStatistiques graphiques;

    public AdminStatistiqueController(StatistiqueService statistiques, GraphiquesStatistiques graphiques) {
        this.statistiques = statistiques;
        this.graphiques = graphiques;
    }

    @GetMapping
    public String tableau(@RequestParam(required = false) String du, @RequestParam(required = false) String au,
                          Model model) {
        TableauAdmin tableau = PeriodeStatistiques.appliquer(du, au, statistiques, statistiques::tableauAdmin, model);
        // « tableau » est lu par le fragment des graphiques d'activité, commun avec la page de l'agent
        model.addAttribute("tableau", tableau.activite());
        model.addAttribute("admin", tableau);
        model.addAttribute("taux", GraphiquesStatistiques.taux(tableau));
        model.addAttribute("donneesJson", graphiques.admin(tableau));
        // synthèse IA : branchée par #25
        model.addAttribute("iaConfiguree", false);
        return "admin/statistiques";
    }
}
