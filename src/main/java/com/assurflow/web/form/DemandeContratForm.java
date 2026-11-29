package com.assurflow.web.form;

import com.assurflow.model.FrequencePaiement;
import com.assurflow.service.ContratService;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Demande de souscription saisie par un client, avec les noms de champs de la JSP J2EE. Le client, la
 * date de fin, la prime et le statut ne se saisissent pas. Les règles métier (type actif, garanties du
 * type, date de début) sont vérifiées par {@code ContratService}. Exposé à la JSP sous le nom
 * {@code valeurs}.
 */
public class DemandeContratForm {

    @NotNull(message = Regles.TYPE_ASSURANCE)
    private Long type;

    @NotEmpty(message = ContratService.AUCUNE_GARANTIE)
    private Set<Long> garanties = new LinkedHashSet<>();

    @NotNull(message = ContratService.DATE_DEBUT_OBLIGATOIRE)
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    @NotNull(message = ContratService.FREQUENCE_OBLIGATOIRE)
    private FrequencePaiement frequencePaiement;

    public Long getType() { return type; }
    public void setType(Long type) { this.type = type; }
    public Set<Long> getGaranties() { return garanties; }
    public void setGaranties(Set<Long> garanties) { this.garanties = garanties; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public FrequencePaiement getFrequencePaiement() { return frequencePaiement; }
    public void setFrequencePaiement(FrequencePaiement frequencePaiement) {
        this.frequencePaiement = frequencePaiement;
    }
}
