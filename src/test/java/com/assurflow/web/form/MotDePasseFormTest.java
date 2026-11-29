package com.assurflow.web.form;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class MotDePasseFormTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Map<String, String> erreurs(String ancien, String nouveau, String confirmation) {
        MotDePasseForm f = new MotDePasseForm();
        f.setAncien(ancien);
        f.setNouveau(nouveau);
        f.setConfirmation(confirmation);
        return validator.validate(f).stream().collect(Collectors.toMap(
                v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage));
    }

    @Test
    void saisieValide() {
        assertThat(erreurs("Ancien123", "Nouveau123", "Nouveau123")).isEmpty();
    }

    @Test
    void reglesEtMessages() {
        assertThat(erreurs("", "Nouveau123", "Nouveau123"))
                .containsExactly(Map.entry("ancien", "L'ancien mot de passe est obligatoire."));
        assertThat(erreurs("Ancien123", "court1", "court1")).containsExactly(Map.entry("nouveau",
                "Le mot de passe doit contenir au moins 8 caractères, dont une lettre et un chiffre."));
        assertThat(erreurs("Ancien123", "Nouveau123", "Autre1234"))
                .containsExactly(Map.entry("confirmation", "Les mots de passe ne correspondent pas."));
        assertThat(erreurs("Ancien123", "Ancien123", "Ancien123"))
                .containsExactly(Map.entry("nouveau", "Le nouveau mot de passe doit être différent de l'ancien."));
    }
}
