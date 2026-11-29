package com.assurflow.web.form;

import com.assurflow.web.form.contrainte.AvecConfirmation;
import com.assurflow.web.form.contrainte.MotsDePasseIdentiques;
import com.assurflow.web.form.contrainte.NouveauDifferent;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Changement de mot de passe. Le nouveau suit la règle de l'inscription ; l'exactitude de
 * l'ancien demande la base et est vérifiée par {@code CompteService}.
 */
@MotsDePasseIdentiques
@NouveauDifferent
public class MotDePasseForm implements AvecConfirmation {

    @NotEmpty(message = Regles.ANCIEN_OBLIGATOIRE)
    private String ancien;

    @NotNull(message = Regles.MOT_DE_PASSE)
    @Pattern(regexp = Regles.FORMAT_MOT_DE_PASSE, message = Regles.MOT_DE_PASSE)
    private String nouveau;

    private String confirmation;

    @Override
    public String motDePasseSaisi() {
        return nouveau;
    }

    public String getAncien() { return ancien; }
    public void setAncien(String ancien) { this.ancien = ancien; }
    public String getNouveau() { return nouveau; }
    public void setNouveau(String nouveau) { this.nouveau = nouveau; }
    @Override
    public String getConfirmation() { return confirmation; }
    public void setConfirmation(String confirmation) { this.confirmation = confirmation; }
}
