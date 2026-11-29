package com.assurflow.web;

import com.assurflow.ai.LlmIndisponibleException;
import com.assurflow.ai.SyntheseIAService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.StatistiqueService;
import com.assurflow.service.stats.TableauAdmin;
import java.io.Serializable;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Statistiques globales de l'administrateur : l'activité (comme l'agent), plus les finances, la
 * courbe des revenus et les indicateurs de performance.
 */
@Controller
@RequestMapping("/admin/statistiques")
public class AdminStatistiqueController {

    private static final String RETOUR = "redirect:/admin/statistiques";

    private final StatistiqueService statistiques;
    private final GraphiquesStatistiques graphiques;
    private final SyntheseIAService syntheses;

    public AdminStatistiqueController(StatistiqueService statistiques, GraphiquesStatistiques graphiques,
                                     SyntheseIAService syntheses) {
        this.statistiques = statistiques;
        this.graphiques = graphiques;
        this.syntheses = syntheses;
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
        model.addAttribute("iaConfiguree", syntheses.estConfigure());
        return "admin/statistiques";
    }

    @GetMapping("/analyse")
    public String retourAuTableau() {
        return RETOUR;
    }

    @PostMapping("/analyse")
    public String analyser(@RequestParam(defaultValue = "") String du, @RequestParam(defaultValue = "") String au,
                           RedirectAttributes redirection) {
        LocalDate debut;
        LocalDate fin;
        try {
            debut = PeriodeStatistiques.date(du.trim());
            fin = PeriodeStatistiques.date(au.trim());
        } catch (RegleMetierException e) {
            redirection.addFlashAttribute("flash", new Flash("danger", "Date invalide."));
            return RETOUR;
        }
        redirection.addAttribute("du", debut.toString());
        redirection.addAttribute("au", fin.toString());
        try {
            TableauAdmin tableau = statistiques.tableauAdmin(debut, fin);
            String texte = syntheses.analyser(tableau);
            redirection.addFlashAttribute("synthese", new Synthese(debut, fin, texte));
            return RETOUR + "#synthese-ia";
        } catch (RegleMetierException | LlmIndisponibleException e) {
            redirection.addFlashAttribute("flash", new Flash("danger", e.getMessage()));
            return RETOUR;
        }
    }

    /** Synthèse conservée en session jusqu'à la redirection, avec des getters pour l'EL. */
    public record Synthese(LocalDate du, LocalDate au, String texte) implements Serializable {

        public LocalDate getDu() {
            return du;
        }

        public LocalDate getAu() {
            return au;
        }

        public String getTexte() {
            return texte;
        }
    }
}
