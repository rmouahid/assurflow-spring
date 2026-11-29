package com.assurflow.web.form;

import static org.assertj.core.api.Assertions.assertThat;

import com.assurflow.model.FrequencePaiement;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ContratFormTest {

    private final Validator validateur = Validation.buildDefaultValidatorFactory().getValidator();

    private Map<String, String> erreurs(ContratForm f) {
        return validateur.validate(f).stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), v -> v.getMessage()));
    }

    private static ContratForm complet() {
        ContratForm f = new ContratForm();
        f.setNumeroClient(" cli-000001 ");
        f.setType(1L);
        f.setGaranties(Set.of(2L));
        f.setDateDebut(LocalDate.of(2027, 1, 1));
        f.setFrequencePaiement(FrequencePaiement.MENSUELLE);
        return f;
    }

    @Test
    void saisieCompleteSansDateDeFin() {
        ContratForm f = complet();
        assertThat(erreurs(f)).isEmpty();
        assertThat(f.getNumeroClient()).isEqualTo("CLI-000001");
    }

    @Test
    void champsObligatoires() {
        assertThat(erreurs(new ContratForm())).containsOnly(
                Map.entry("numeroClient", "Le client est obligatoire."),
                Map.entry("type", "Le type d'assurance est obligatoire."),
                Map.entry("garanties", "Au moins une garantie est obligatoire."),
                Map.entry("dateDebut", "La date de début est obligatoire."),
                Map.entry("frequencePaiement", "Choisissez une fréquence de paiement."));
    }

    @Test
    void datesAbsurdesRefusees() {
        ContratForm f = complet();
        f.setDateDebut(LocalDate.of(999_999_999, 1, 1));
        assertThat(erreurs(f)).containsOnly(Map.entry("dateDebut", "La date de début n'est pas valide."));

        f = complet();
        f.setDateFin(LocalDate.of(999_999_999, 1, 1));
        assertThat(erreurs(f)).containsOnly(Map.entry("dateFin", "La date de fin n'est pas valide."));
    }

    @Test
    void dateDeFinApresLaDateDeDebut() {
        ContratForm f = complet();
        f.setDateFin(f.getDateDebut());
        assertThat(erreurs(f)).containsOnly(Map.entry("dateFin", "La date de fin doit être après la date de début."));

        f.setDateFin(f.getDateDebut().plusDays(1));
        assertThat(erreurs(f)).isEmpty();
    }
}
