package com.assurflow.web;

import com.assurflow.model.Client;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.CompteService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.web.form.MotDePasseForm;
import com.assurflow.web.form.ProfilForm;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** « Mon profil » du client : informations personnelles et mot de passe. L'e-mail n'est pas modifiable. */
@Controller
@RequestMapping("/client/profil")
public class ProfilClientController {

    private static final String VUE_PROFIL = "client/profil";
    private static final String VUE_MOT_DE_PASSE = "client/mot-de-passe";

    private final CompteService compteService;

    public ProfilClientController(CompteService compteService) {
        this.compteService = compteService;
    }

    @GetMapping
    public String profil(@AuthenticationPrincipal CompteUtilisateur compte, Model model) {
        Client client = compteService.profilDuClient(compte.getClientId());
        model.addAttribute("client", client);
        model.addAttribute("valeurs", ProfilForm.de(client));
        return VUE_PROFIL;
    }

    @PostMapping
    public String modifier(@AuthenticationPrincipal CompteUtilisateur compte,
                           @Valid @ModelAttribute("valeurs") ProfilForm form, BindingResult resultat,
                           HttpSession session, Model model, RedirectAttributes redirect) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        if (!erreurs.isEmpty()) {
            model.addAttribute("client", compteService.profilDuClient(compte.getClientId()));
            model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
            return VUE_PROFIL;
        }
        Client client = compteService.modifierProfil(compte.getId(), form);
        // Le menu lit le prénom en session : mis à jour sans reconnexion.
        session.setAttribute(UtilisateurSession.ATTRIBUT, new UtilisateurSession(compte.getId(),
                client.getUtilisateur().getPrenom(), client.getUtilisateur().getNom(), compte.getRole(),
                compte.getClientId()));
        redirect.addFlashAttribute("flash", new Flash("success", "Vos informations ont été mises à jour."));
        return "redirect:/client/profil";
    }

    @GetMapping("/mot-de-passe")
    public String formulaireMotDePasse() {
        return VUE_MOT_DE_PASSE;
    }

    @PostMapping("/mot-de-passe")
    public String changerMotDePasse(@AuthenticationPrincipal CompteUtilisateur compte,
                                    @Valid @ModelAttribute("valeurs") MotDePasseForm form, BindingResult resultat,
                                    Model model, RedirectAttributes redirect) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        if (erreurs.isEmpty()) {
            try {
                compteService.changerMotDePasse(compte.getId(), form.getAncien(), form.getNouveau());
                redirect.addFlashAttribute("flash", new Flash("success", "Votre mot de passe a été modifié."));
                return "redirect:/client/profil";
            } catch (RegleMetierException e) {
                erreurs.put("ancien", e.getMessage());
            }
        }
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        return VUE_MOT_DE_PASSE;
    }
}
