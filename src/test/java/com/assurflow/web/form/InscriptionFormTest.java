package com.assurflow.web.form;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class InscriptionFormTest {

    private static Validator validator;

    @BeforeAll
    static void preparer() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    static InscriptionForm valide() {
        InscriptionForm f = new InscriptionForm();
        f.setEmail("lea.martin@exemple.fr");
        f.setMotDePasse("Secret123");
        f.setConfirmation("Secret123");
        f.setNom("Martin");
        f.setPrenom("Léa");
        f.setTelephone("06 12 34 56 78");
        f.setAdresse("3 rue des Écoles");
        f.setCodePostal("95000");
        f.setVille("Cergy");
        f.setDateNaissance(LocalDate.now().minusYears(30));
        return f;
    }

    /** Erreurs par champ ; échoue si un champ a deux messages différents. */
    private static Map<String, String> erreurs(Consumer<InscriptionForm> modif) {
        InscriptionForm f = valide();
        modif.accept(f);
        Set<ConstraintViolation<InscriptionForm>> v = validator.validate(f);
        return v.stream().collect(Collectors.toMap(c -> c.getPropertyPath().toString(),
                ConstraintViolation::getMessage, (a, b) -> {
                    assertThat(a).as("un seul message par champ").isEqualTo(b);
                    return a;
                }));
    }

    private static void refuse(Consumer<InscriptionForm> modif, String champ, String message) {
        assertThat(erreurs(modif)).containsExactly(Map.entry(champ, message));
    }

    @Test
    void formulaireValide() {
        assertThat(erreurs(f -> { })).isEmpty();
        assertThat(erreurs(f -> f.setTelephone(""))).as("téléphone facultatif").isEmpty();
    }

    @Test
    void emailObligatoire() {
        refuse(f -> f.setEmail(" "), "email", "L'e-mail est obligatoire.");
    }

    @Test
    void emailMalForme() {
        refuse(f -> f.setEmail("lea@exemple"), "email", "L'e-mail n'est pas valide.");
        refuse(f -> f.setEmail("a".repeat(250) + "@ex.fr"), "email", "L'e-mail n'est pas valide.");
    }

    @Test
    void motDePasseTropFaible() {
        String m = "Le mot de passe doit contenir au moins 8 caractères, dont une lettre et un chiffre.";
        refuse(f -> { f.setMotDePasse("abcdefgh"); f.setConfirmation("abcdefgh"); }, "motDePasse", m);
        refuse(f -> { f.setMotDePasse("Abc123"); f.setConfirmation("Abc123"); }, "motDePasse", m);
    }

    @Test
    void confirmationDifferente() {
        refuse(f -> f.setConfirmation("Autre1234"), "confirmation", "Les mots de passe ne correspondent pas.");
    }

    @Test
    void nomEtPrenomObligatoires() {
        refuse(f -> f.setNom(""), "nom", "Le nom est obligatoire.");
        refuse(f -> f.setPrenom("p".repeat(101)), "prenom", "Le prénom est obligatoire.");
    }

    @Test
    void telephoneMalForme() {
        refuse(f -> f.setTelephone("06-AB"), "telephone", "Le numéro de téléphone n'est pas valide.");
    }

    @Test
    void adresseObligatoire() {
        refuse(f -> f.setAdresse(null), "adresse", "L'adresse est obligatoire.");
    }

    @Test
    void codePostalSurCinqChiffres() {
        refuse(f -> f.setCodePostal("9500"), "codePostal", "Le code postal doit contenir 5 chiffres.");
        refuse(f -> f.setCodePostal(null), "codePostal", "Le code postal doit contenir 5 chiffres.");
    }

    @Test
    void villeObligatoire() {
        refuse(f -> f.setVille(" "), "ville", "La ville est obligatoire.");
    }

    @Test
    void dateDeNaissanceAbsenteOuFuture() {
        refuse(f -> f.setDateNaissance(null), "dateNaissance", "La date de naissance n'est pas valide.");
        refuse(f -> f.setDateNaissance(LocalDate.now().plusDays(1)), "dateNaissance",
                "La date de naissance n'est pas valide.");
    }

    @Test
    void auMoinsDixHuitAns() {
        refuse(f -> f.setDateNaissance(LocalDate.now().minusYears(18).plusDays(1)), "dateNaissance",
                "Vous devez avoir au moins 18 ans.");
        assertThat(erreurs(f -> f.setDateNaissance(LocalDate.now().minusYears(18)))).isEmpty();
    }
}
