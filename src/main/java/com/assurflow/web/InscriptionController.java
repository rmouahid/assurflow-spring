package com.assurflow.web;

import com.assurflow.security.Accueils;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.CompteService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.web.form.InscriptionForm;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Création d'un compte client par un visiteur. Les règles de saisie sont portées par
 * {@link InscriptionForm} ; seul l'e-mail déjà utilisé est vérifié ici.
 */
@Controller
public class InscriptionController {

    private static final String VUE = "common/inscription";

    private final CompteService compteService;

    public InscriptionController(CompteService compteService) {
        this.compteService = compteService;
    }

    @GetMapping("/inscription")
    public String formulaire(@AuthenticationPrincipal CompteUtilisateur compte,
                             @ModelAttribute("valeurs") InscriptionForm form) {
        if (compte != null) {
            return "redirect:" + Accueils.cheminAccueil(compte.getRole());
        }
        return VUE;
    }

    @PostMapping("/inscription")
    public String inscrire(@Valid @ModelAttribute("valeurs") InscriptionForm form, BindingResult resultat,
                           Model model, RedirectAttributes redirect) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        if (!erreurs.containsKey("email") && compteService.emailExiste(form.getEmail())) {
            erreurs.put("email", CompteService.EMAIL_DEJA_UTILISE);
        }
        if (erreurs.isEmpty()) {
            try {
                compteService.inscrireClient(form);
                redirect.addFlashAttribute("flash",
                        new Flash("success", "Votre compte a été créé. Vous pouvez vous connecter."));
                return "redirect:/connexion";
            } catch (RegleMetierException e) {
                erreurs.put("email", e.getMessage());
            }
        }
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        return VUE;
    }
}
