package com.assurflow.web;

import com.assurflow.model.TypeAssurance;
import com.assurflow.service.CatalogueService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.web.form.TypeAssuranceForm;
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

/** Types d'assurance gérés par l'administrateur, aux mêmes URL que la version J2EE. */
@Controller
@RequestMapping("/admin/types-assurance")
public class AdminTypeAssuranceController {

    private static final String LISTE = "redirect:/admin/types-assurance";
    private static final String VUE_FORMULAIRE = "admin/type-assurance-form";

    private final CatalogueService catalogue;

    public AdminTypeAssuranceController(CatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("types", catalogue.listerTypes());
        return "admin/types-assurance";
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        return formulaire(model, null, new TypeAssuranceForm(), Map.of());
    }

    @PostMapping("/nouveau")
    public String creer(@Valid @ModelAttribute("valeurs") TypeAssuranceForm form, BindingResult resultat,
                        Model model, RedirectAttributes redirect) {
        return enregistrer(null, form, resultat, model, redirect);
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        TypeAssurance type = catalogue.trouverType(id);
        return formulaire(model, type, TypeAssuranceForm.de(type), Map.of());
    }

    @PostMapping("/{id}/modifier")
    public String enregistrerModification(@PathVariable Long id,
                                          @Valid @ModelAttribute("valeurs") TypeAssuranceForm form,
                                          BindingResult resultat, Model model, RedirectAttributes redirect) {
        return enregistrer(catalogue.trouverType(id), form, resultat, model, redirect);
    }

    @PostMapping("/{id}/desactiver")
    public String desactiver(@PathVariable Long id, RedirectAttributes redirect) {
        TypeAssurance t = catalogue.changerEtatType(id, false);
        redirect.addFlashAttribute("flash",
                new Flash("success", "Le type « " + t.getNom() + " » n'est plus proposé à la souscription."));
        return LISTE;
    }

    /** {@code /activer} demandé par l'issue, {@code /reactiver} utilisé par la vue J2EE. */
    @PostMapping({"/{id}/activer", "/{id}/reactiver"})
    public String activer(@PathVariable Long id, RedirectAttributes redirect) {
        TypeAssurance t = catalogue.changerEtatType(id, true);
        redirect.addFlashAttribute("flash", new Flash("success", "Le type « " + t.getNom() + " » est de nouveau proposé."));
        return LISTE;
    }

    @ExceptionHandler(RegleMetierException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }

    private String enregistrer(TypeAssurance existant, TypeAssuranceForm form, BindingResult resultat,
                               Model model, RedirectAttributes redirect) {
        if (existant != null) {
            form.setCode(existant.getCode()); // le code d'un type existant n'est jamais lu de la requête
        }
        Map<String, String> erreurs = erreurs(resultat);
        if (existant != null) {
            erreurs.remove("code");
        }
        if (erreurs.isEmpty()) {
            try {
                if (existant == null) {
                    TypeAssurance cree = catalogue.creerType(form);
                    redirect.addFlashAttribute("flash", new Flash("success", "Le type « " + cree.getNom() + " » a été créé."));
                } else {
                    catalogue.modifierType(existant.getId(), form);
                    redirect.addFlashAttribute("flash",
                            new Flash("success", "Le type « " + form.getNom().trim() + " » a été modifié."));
                }
                return LISTE;
            } catch (RegleMetierException e) {
                erreurs.put(CatalogueService.CODE_EXISTANT.equals(e.getMessage()) ? "code" : "formulaire", e.getMessage());
            }
        }
        return formulaire(model, existant, form, erreurs);
    }

    /** Erreurs du formulaire ; celle des garanties cochées est lue sous {@code erreurs.garanties}. */
    private static Map<String, String> erreurs(BindingResult resultat) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        String garanties = erreurs.remove("garantieIds");
        if (garanties != null) {
            erreurs.put("garanties", garanties);
        }
        return erreurs;
    }

    private String formulaire(Model model, TypeAssurance type, TypeAssuranceForm form, Map<String, String> erreurs) {
        model.addAttribute("type", type);
        model.addAttribute("valeurs", form);
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        model.addAttribute("garanties", catalogue.garantiesProposees());
        model.addAttribute("cochees", form.getGarantieIds());
        return VUE_FORMULAIRE;
    }
}
