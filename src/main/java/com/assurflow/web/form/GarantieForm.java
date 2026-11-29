package com.assurflow.web.form;

import com.assurflow.model.Garantie;
import com.assurflow.util.Montants;
import com.assurflow.web.form.contrainte.FranchiseInferieureAuPlafond;
import com.assurflow.web.form.contrainte.Montant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Garantie du catalogue, saisie par l'agent. Les montants restent du texte pour être réaffichés
 * tels quels ; {@link Montants#lire} les convertit. Exposé à la JSP sous le nom {@code valeurs}.
 */
@FranchiseInferieureAuPlafond(message = Regles.FRANCHISE)
public class GarantieForm {

    @Pattern(regexp = Regles.FORMAT_CODE, message = Regles.CODE)
    private String code;

    @NotBlank(message = Regles.NOM)
    @Size(max = 100, message = Regles.NOM)
    private String nom;

    private String description;

    @Montant(message = Regles.PLAFOND)
    private String plafond;

    @Montant(message = Regles.FRANCHISE, strictementPositif = false)
    private String franchise;

    @Montant(message = Regles.TARIF)
    private String tarifAnnuel;

    public static GarantieForm de(Garantie g) {
        GarantieForm f = new GarantieForm();
        f.code = g.getCode();
        f.nom = g.getNom();
        f.description = g.getDescription();
        f.plafond = Montants.ecrire(g.getPlafond());
        f.franchise = Montants.ecrire(g.getFranchise());
        f.tarifAnnuel = Montants.ecrire(g.getTarifAnnuel());
        return f;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPlafond() { return plafond; }
    public void setPlafond(String plafond) { this.plafond = plafond; }
    public String getFranchise() { return franchise; }
    public void setFranchise(String franchise) { this.franchise = franchise; }
    public String getTarifAnnuel() { return tarifAnnuel; }
    public void setTarifAnnuel(String tarifAnnuel) { this.tarifAnnuel = tarifAnnuel; }
}
