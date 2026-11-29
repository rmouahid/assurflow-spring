package com.assurflow.web;

import com.assurflow.model.ModePaiement;
import com.assurflow.model.StatutPaiement;
import com.assurflow.service.PaiementService;
import com.assurflow.service.RegleMetierException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Échéances de tous les contrats et enregistrement des règlements, pour les agents et les admins.
 * L'enregistrement depuis la fiche d'un contrat ({@code contratRetour}) y ramène.
 */
@Controller
@RequestMapping("/agent/paiements")
public class AgentPaiementController {

    private static final String VUE_LISTE = "agent/paiements";
    private static final String LISTE = "redirect:/agent/paiements";

    private final PaiementService paiements;

    public AgentPaiementController(PaiementService paiements) {
        this.paiements = paiements;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q, @RequestParam(required = false) String statut,
                        @RequestParam(required = false) String enRetard,
                        @RequestParam(defaultValue = "0") String page, Model model) {
        // un critère illisible est ignoré, et n'est ni réaffiché ni repris dans la pagination
        String texte = q == null || q.isBlank() ? null : q.trim();
        StatutPaiement choisi = lireEnum(StatutPaiement.class, statut);
        boolean retard = "1".equals(enRetard);
        Map<String, String> filtres = new LinkedHashMap<>();
        filtres.put("q", texte);
        filtres.put("statut", choisi == null ? null : choisi.name());
        filtres.put("enRetard", retard ? "1" : null);

        model.addAttribute("page", paiements.rechercher(new PaiementService.Filtre(texte, choisi, retard),
                AdminUtilisateurController.numeroPage(page)));
        model.addAttribute("q", texte);
        model.addAttribute("statut", choisi);
        model.addAttribute("enRetard", retard);
        model.addAttribute("filtresUrl", AdminUtilisateurController.filtresUrl(filtres));
        model.addAttribute("formatDate", AgentContratController.FORMAT_DATE);
        model.addAttribute("modesPaiement", ModePaiement.values());
        model.addAttribute("aujourdhui", LocalDate.now());
        return VUE_LISTE;
    }

    @PostMapping("/{id:\\d{1,18}}/enregistrer")
    public String enregistrer(@PathVariable Long id, @RequestParam(required = false) String datePaiement,
                              @RequestParam(required = false) String modePaiement,
                              @RequestParam(required = false) String contratRetour, RedirectAttributes redirect) {
        try {
            paiements.enregistrer(id, date(datePaiement), lireEnum(ModePaiement.class, modePaiement));
            redirect.addFlashAttribute("flash", new Flash("success", "Paiement enregistré."));
        } catch (RegleMetierException e) {
            redirect.addFlashAttribute("flash", new Flash("danger", e.getMessage()));
        }
        return contratRetour != null && contratRetour.matches("[1-9]\\d{0,17}")
                ? "redirect:/agent/contrats/" + contratRetour : LISTE;
    }

    static <E extends Enum<E>> E lireEnum(Class<E> type, String brut) {
        if (brut == null || brut.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, brut.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalDate date(String brut) {
        if (brut == null || !brut.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return null;
        }
        try {
            return LocalDate.parse(brut);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
