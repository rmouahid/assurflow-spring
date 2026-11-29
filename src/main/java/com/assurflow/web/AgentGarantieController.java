package com.assurflow.web;

import com.assurflow.model.Garantie;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.web.form.GarantieForm;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Garanties du catalogue gérées par l'agent, aux mêmes URL que la version J2EE. */
@Controller
@RequestMapping("/agent/garanties")
public class AgentGarantieController {

    private static final String LISTE = "redirect:/agent/garanties";
    private static final String VUE_FORMULAIRE = "agent/garantie-form";

    private final CatalogueService catalogue;

    public AgentGarantieController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("garanties", catalogue.listerGaranties());
        return "agent/garanties";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        return formulaire(model, null, new GarantieForm(), Map.of());
    }

    @PostMapping("/nouveau")
    public String creer(@Valid @ModelAttribute("valeurs") GarantieForm form, BindingResult resultat,
                        Model model, RedirectAttributes redirect) {
        return enregistrer(null, form, resultat, model, redirect);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        Garantie g = catalogue.trouverGarantie(id);
        return formulaire(model, g, GarantieForm.de(g), Map.of());
    }

    @PostMapping("/{id}/modifier")
    public String enregistrerModification(@PathVariable Long id, @Valid @ModelAttribute("valeurs") GarantieForm form,
                                          BindingResult resultat, Model model, RedirectAttributes redirect) {
        return enregistrer(catalogue.trouverGarantie(id), form, resultat, model, redirect);
    }

    @PostMapping("/{id}/supprimer")
    public String supprimer(@PathVariable Long id, RedirectAttributes redirect) {
        Garantie g = catalogue.trouverGarantie(id);
        if (catalogue.supprimerOuDesactiverGarantie(id) == CatalogueService.Suppression.DESACTIVEE) {
            redirect.addFlashAttribute("flash", new Flash("warning", "Garantie utilisée par des contrats : elle a été désactivée."));
        } else {
            redirect.addFlashAttribute("flash", new Flash("success", "La garantie « " + g.getNom() + " » a été supprimée."));
        }
        return LISTE;
    }

    @PostMapping("/{id}/reactiver")
    public String reactiver(@PathVariable Long id, RedirectAttributes redirect) {
        Garantie g = catalogue.reactiverGarantie(id);
        redirect.addFlashAttribute("flash", new Flash("success", "La garantie « " + g.getNom() + " » est de nouveau proposée."));
        return LISTE;
    }

    @ExceptionHandler(RegleMetierException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }

    private String enregistrer(Garantie existante, GarantieForm form, BindingResult resultat,
                               Model model, RedirectAttributes redirect) {
        if (existante != null) {
            form.setCode(existante.getCode()); // le code d'une garantie existante n'est jamais lu de la requête
        }
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        if (existante != null) {
            erreurs.remove("code");
        }
        if (erreurs.isEmpty()) {
            try {
                if (existante == null) {
                    Garantie creee = catalogue.creerGarantie(form);
                    redirect.addFlashAttribute("flash", new Flash("success", "La garantie « " + creee.getNom() + " » a été créée."));
                } else {
                    catalogue.modifierGarantie(existante.getId(), form);
                    redirect.addFlashAttribute("flash",
                            new Flash("success", "La garantie « " + form.getNom().trim() + " » a été modifiée."));
                }
                return LISTE;
            } catch (RegleMetierException e) {
                erreurs.put(CatalogueService.CODE_EXISTANT.equals(e.getMessage()) ? "code" : "formulaire", e.getMessage());
            }
        }
        return formulaire(model, existante, form, erreurs);
    }

    private String formulaire(Model model, Garantie garantie, GarantieForm form, Map<String, String> erreurs) {
        model.addAttribute("garantie", garantie);
        model.addAttribute("valeurs", form);
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        return VUE_FORMULAIRE;
    }
}
