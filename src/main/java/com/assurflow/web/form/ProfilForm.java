package com.assurflow.web.form;

import com.assurflow.model.Client;
import com.assurflow.web.form.contrainte.Majeur;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Informations modifiables d'un client, avec les règles et messages de l'inscription.
 * Pas de champ e-mail : un e-mail posté est ignoré. Exposé à la JSP sous le nom {@code valeurs}.
 */
public class ProfilForm {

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

    /** Formulaire pré-rempli avec le profil actuel ; l'utilisateur du client doit être chargé. */
    public static ProfilForm de(Client c) {
        ProfilForm f = new ProfilForm();
        f.nom = c.getUtilisateur().getNom();
        f.prenom = c.getUtilisateur().getPrenom();
        f.telephone = c.getUtilisateur().getTelephone();
        f.adresse = c.getAdresse();
        f.codePostal = c.getCodePostal();
        f.ville = c.getVille();
        f.dateNaissance = c.getDateNaissance();
        return f;
    }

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
