package com.assurflow.web.form;

import com.assurflow.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Création d'un compte agent ou administrateur par l'admin. Mêmes règles et messages que
 * l'inscription ; jamais de compte {@code CLIENT} ici. Exposé à la JSP sous le nom {@code valeurs}.
 */
public class UtilisateurAdminForm {

    @NotBlank(message = Regles.EMAIL_OBLIGATOIRE)
    @Size(max = 255, message = Regles.EMAIL_INVALIDE)
    @Pattern(regexp = Regles.FORMAT_EMAIL, message = Regles.EMAIL_INVALIDE)
    private String email;

    @NotBlank(message = Regles.NOM)
    @Size(max = 100, message = Regles.NOM)
    private String nom;

    @NotBlank(message = Regles.PRENOM)
    @Size(max = 100, message = Regles.PRENOM)
    private String prenom;

    @Pattern(regexp = Regles.FORMAT_TELEPHONE, message = Regles.TELEPHONE)
    private String telephone;

    @NotBlank(message = Regles.ROLE_OBLIGATOIRE)
    @Pattern(regexp = "^\\s*$|^(AGENT|ADMIN)$", message = Regles.ROLE_INVALIDE)
    private String role;

    @NotNull(message = Regles.MOT_DE_PASSE)
    @Pattern(regexp = Regles.FORMAT_MOT_DE_PASSE, message = Regles.MOT_DE_PASSE)
    private String motDePasse;

    /** Rôle choisi ; le formulaire doit avoir été validé. */
    public Role roleChoisi() {
        return Role.valueOf(role);
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
}
