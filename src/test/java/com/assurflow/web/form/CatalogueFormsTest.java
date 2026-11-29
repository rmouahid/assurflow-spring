package com.assurflow.web.form;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CatalogueFormsTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private <T> Map<String, String> erreurs(T form) {
        return validator.validate(form).stream().collect(Collectors.toMap(
                v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage, (a, b) -> a));
    }

    private static GarantieForm garantie(String plafond, String franchise, String tarif) {
        GarantieForm f = new GarantieForm();
        f.setNom("Vol");
        f.setPlafond(plafond);
        f.setFranchise(franchise);
        f.setTarifAnnuel(tarif);
        return f;
    }

    @Test
    void garantieValideSansCode() {
        assertThat(erreurs(garantie("1000", "0", "12,50"))).isEmpty();
    }

    @Test
    void reglesDesMontantsDUneGarantie() {
        assertThat(erreurs(garantie("0", "0", "10"))).containsExactly(Map.entry("plafond", "Le plafond doit être positif."));
        assertThat(erreurs(garantie("1000", "1000", "10")))
                .containsExactly(Map.entry("franchise", "La franchise doit être positive et inférieure au plafond."));
        assertThat(erreurs(garantie("1000", "-1", "10")))
                .containsExactly(Map.entry("franchise", "La franchise doit être positive et inférieure au plafond."));
        assertThat(erreurs(garantie("1000", "0", "abc")))
                .containsExactly(Map.entry("tarifAnnuel", "Le tarif annuel doit être positif."));
    }

    @Test
    void codeEtNom() {
        GarantieForm f = garantie("1000", "0", "10");
        f.setCode("vol");
        f.setNom(" ");
        assertThat(erreurs(f)).containsOnly(
                Map.entry("code", "Le code doit contenir de 2 à 30 lettres majuscules ou « _ »."),
                Map.entry("nom", "Le nom est obligatoire."));
    }

    @Test
    void typeSansGarantieNiPrix() {
        TypeAssuranceForm f = new TypeAssuranceForm();
        f.setNom("Assurance animaux");
        f.setPrixBase("");
        assertThat(erreurs(f)).containsOnly(
                Map.entry("prixBase", "Le prix de base doit être positif."),
                Map.entry("garantieIds", "Choisissez au moins une garantie."));
        f.setPrixBase("99");
        f.setGarantieIds(Set.of(1L));
        assertThat(erreurs(f)).isEmpty();
    }
}
