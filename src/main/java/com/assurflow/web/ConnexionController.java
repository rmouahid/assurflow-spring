package com.assurflow.web;

import com.assurflow.security.Accueils;
import com.assurflow.security.CompteUtilisateur;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Formulaire de connexion ; le POST est traité par Spring Security. */
@Controller
public class ConnexionController {

    @GetMapping("/connexion")
    public String connexion(@AuthenticationPrincipal CompteUtilisateur compte,
                            @RequestParam(required = false) String deconnecte, Model model) {
        if (compte != null) {
            return "redirect:" + Accueils.cheminAccueil(compte.getRole());
        }
        if (deconnecte != null) {
            model.addAttribute("flash", new Flash("info", "Vous êtes déconnecté."));
        }
        return "common/connexion";
    }
}
