package com.assurflow.web;

import com.assurflow.model.Role;
import com.assurflow.model.Utilisateur;
import com.assurflow.security.CompteUtilisateur;
import com.assurflow.service.CompteService;
import com.assurflow.service.RegleMetierException;
import com.assurflow.service.UtilisateurService;
import com.assurflow.util.Page;
import com.assurflow.web.form.UtilisateurAdminForm;
import jakarta.validation.Valid;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Gestion des utilisateurs par l'administrateur, aux mêmes URL que la version J2EE :
 * liste filtrée et paginée, création d'un agent ou d'un admin, fiche avec changement de rôle,
 * activation et désactivation.
 */
@Controller
@RequestMapping("/admin/utilisateurs")
public class AdminUtilisateurController {

    private static final String VUE_LISTE = "admin/utilisateurs";
    private static final String VUE_FORMULAIRE = "admin/utilisateur-form";
    private static final String VUE_FICHE = "admin/utilisateur";
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    /** Rôles proposés : jamais CLIENT, un client s'inscrit lui-même. */
    private static final List<Role> ROLES_PERSONNEL = List.of(Role.AGENT, Role.ADMIN);

    private final UtilisateurService service;
    private final CompteService compteService;

    public AdminUtilisateurController(UtilisateurService service, CompteService compteService) {
        this.service = service;
        this.compteService = compteService;
    }

    @GetMapping
    public String liste(@RequestParam(required = false) String q, @RequestParam(required = false) String role,
                        @RequestParam(required = false) String actif,
                        @RequestParam(defaultValue = "0") String page, Model model) {
        String texte = q == null || q.isBlank() ? null : q.trim();
        Role filtreRole = role(role);
        Boolean filtreActif = "true".equals(actif) ? Boolean.TRUE : "false".equals(actif) ? Boolean.FALSE : null;
        Page<Utilisateur> resultat = service.rechercher(texte, filtreRole, filtreActif, numeroPage(page));

        Map<String, String> valeurs = new LinkedHashMap<>();
        valeurs.put("q", texte == null ? "" : texte);
        valeurs.put("role", filtreRole == null ? "" : filtreRole.name());
        valeurs.put("actif", filtreActif == null ? "" : filtreActif.toString());

        model.addAttribute("page", resultat);
        model.addAttribute("valeurs", valeurs);
        model.addAttribute("filtresUrl", filtresUrl(valeurs));
        model.addAttribute("roles", Role.values());
        model.addAttribute("formatDate", FORMAT_DATE);
        return VUE_LISTE;
    }

    @GetMapping("/nouveau")
    public String formulaire(@ModelAttribute("valeurs") UtilisateurAdminForm form, Model model) {
        model.addAttribute("roles", ROLES_PERSONNEL);
        return VUE_FORMULAIRE;
    }

    @PostMapping("/nouveau")
    public String creer(@Valid @ModelAttribute("valeurs") UtilisateurAdminForm form, BindingResult resultat,
                        Model model, RedirectAttributes redirect) {
        Map<String, String> erreurs = FormErreurs.versMap(resultat);
        if (!erreurs.containsKey("email") && compteService.emailExiste(form.getEmail())) {
            erreurs.put("email", CompteService.EMAIL_DEJA_UTILISE);
        }
        if (erreurs.isEmpty()) {
            try {
                service.creer(form);
                redirect.addFlashAttribute("flash", new Flash("success", "Le compte a été créé."));
                return "redirect:/admin/utilisateurs";
            } catch (RegleMetierException e) {
                erreurs.put(UtilisateurService.ROLE_INVALIDE.equals(e.getMessage()) ? "role" : "email", e.getMessage());
            }
        }
        model.addAttribute(FormErreurs.ATTRIBUT, erreurs);
        model.addAttribute("roles", ROLES_PERSONNEL);
        return VUE_FORMULAIRE;
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Long id, @AuthenticationPrincipal CompteUtilisateur admin, Model model) {
        model.addAttribute("utilisateur", service.trouver(id));
        // sur sa propre fiche, l'admin ne voit ni le formulaire de rôle ni celui d'état
        model.addAttribute("estMoi", id.equals(admin.getId()));
        model.addAttribute("roles", ROLES_PERSONNEL);
        model.addAttribute("formatDate", FORMAT_DATE);
        return VUE_FICHE;
    }

    @PostMapping("/{id}/role")
    public String changerRole(@PathVariable Long id, @RequestParam(required = false) String role,
                              @AuthenticationPrincipal CompteUtilisateur admin, RedirectAttributes redirect) {
        return agir(id, redirect, "Le rôle a été modifié.", () -> service.changerRole(admin.getId(), id, role(role)));
    }

    @PostMapping("/{id}/activer")
    public String activer(@PathVariable Long id, @AuthenticationPrincipal CompteUtilisateur admin,
                          RedirectAttributes redirect) {
        return agir(id, redirect, "Le compte a été activé.", () -> service.activer(admin.getId(), id));
    }

    @PostMapping("/{id}/desactiver")
    public String desactiver(@PathVariable Long id, @AuthenticationPrincipal CompteUtilisateur admin,
                             RedirectAttributes redirect) {
        return agir(id, redirect, "Le compte a été désactivé.", () -> service.desactiver(admin.getId(), id));
    }

    /** Compte inexistant : page 404, comme en J2EE. */
    @ExceptionHandler(RegleMetierException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String introuvable() {
        return "common/erreur-404";
    }

    /** Exécute l'action ; un refus du service s'affiche en flash sur la fiche. */
    private String agir(Long id, RedirectAttributes redirect, String succes, Runnable action) {
        service.trouver(id);
        try {
            action.run();
            redirect.addFlashAttribute("flash", new Flash("success", succes));
        } catch (RegleMetierException e) {
            redirect.addFlashAttribute("flash", new Flash("danger", e.getMessage()));
        }
        return "redirect:/admin/utilisateurs/" + id;
    }

    private static Role role(String brut) {
        if (brut == null || brut.isBlank()) {
            return null;
        }
        try {
            return Role.valueOf(brut.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int numeroPage(String brut) {
        try {
            return Math.min(Math.max(0, Integer.parseInt(brut.trim())), 100_000);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** {@code ?q=…&role=…} avec les filtres renseignés, encodés ; vide s'il n'y en a pas. */
    static String filtresUrl(Map<String, String> valeurs) {
        StringBuilder url = new StringBuilder();
        valeurs.forEach((cle, valeur) -> {
            if (valeur != null && !valeur.isEmpty()) {
                url.append(url.isEmpty() ? '?' : '&').append(cle).append('=')
                        .append(URLEncoder.encode(valeur, StandardCharsets.UTF_8));
            }
        });
        return url.toString();
    }
}
