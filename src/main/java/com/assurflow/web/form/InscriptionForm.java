package com.assurflow.web.form;

import com.assurflow.web.form.contrainte.AvecConfirmation;
import com.assurflow.web.form.contrainte.Majeur;
import com.assurflow.web.form.contrainte.MotsDePasseIdentiques;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Formulaire d'inscription d'un client. Exposé à la JSP sous le nom {@code valeurs}, comme en J2EE.
 * L'unicité de l'e-mail demande la base : elle est vérifiée par le contrôleur.
 */
@MotsDePasseIdentiques
public class InscriptionForm implements AvecConfirmation {

    @NotBlank(message = Regles.EMAIL_OBLIGATOIRE)
    @Size(max = 255, message = Regles.EMAIL_INVALIDE)
    @Pattern(regexp = Regles.FORMAT_EMAIL, message = Regles.EMAIL_INVALIDE)
    private String email;

    @NotNull(message = Regles.MOT_DE_PASSE)
    @Pattern(regexp = Regles.FORMAT_MOT_DE_PASSE, message = Regles.MOT_DE_PASSE)
    private String motDePasse;

    private String confirmation;

    @NotBlank(message = Regles.NOM)
    @Size(max = 100, message = Regles.NOM)
    private String nom;

    @NotBlank(message = Regles.PRENOM)
    @Size(max = 100, message = Regles.PRENOM)
    private String prenom;

    @Pattern(regexp = Regles.FORMAT_TELEPHONE, message = Regles.TELEPHONE)
    private String telephone;

    @NotBlank(message = Regles.ADRESSE)
    @Size(max = 255, message = Regles.ADRESSE)
    private String adresse;

    @NotNull(message = Regles.CODE_POSTAL)
    @Pattern(regexp = Regles.FORMAT_CODE_POSTAL, message = Regles.CODE_POSTAL)
    private String codePostal;

    @NotBlank(message = Regles.VILLE)
    @Size(max = 100, message = Regles.VILLE)
    private String ville;

    @NotNull(message = Regles.DATE_NAISSANCE)
    @PastOrPresent(message = Regles.DATE_NAISSANCE)
    @Majeur
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateNaissance;

    @Override
    public String motDePasseSaisi() {
        return motDePasse;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
    @Override
    public String getConfirmation() { return confirmation; }
    public void setConfirmation(String confirmation) { this.confirmation = confirmation; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public String getCodePostal() { return codePostal; }
    public void setCodePostal(String codePostal) { this.codePostal = codePostal; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
}
