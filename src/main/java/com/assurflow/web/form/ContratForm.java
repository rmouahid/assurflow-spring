package com.assurflow.web.form;

import com.assurflow.model.Contrat;
import com.assurflow.model.FrequencePaiement;
import com.assurflow.model.Garantie;
import com.assurflow.service.ContratService;
import com.assurflow.web.form.contrainte.DateFinApresDateDebut;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Contrat saisi par un agent, avec les noms de champs de la JSP J2EE. Le client est désigné par son
 * numéro. Les règles métier (garanties du type, garanties actives…) sont vérifiées par
 * {@code ContratService}. Exposé à la JSP sous le nom {@code valeurs}.
 */
@DateFinApresDateDebut(message = ContratService.DATE_FIN_AVANT_DEBUT)
public class ContratForm {

    @NotBlank(message = Regles.CLIENT)
    private String numeroClient;

    @NotNull(message = Regles.TYPE_ASSURANCE)
    private Long type;

    @NotEmpty(message = ContratService.AUCUNE_GARANTIE)
    private Set<Long> garanties = new LinkedHashSet<>();

    @NotNull(message = ContratService.DATE_DEBUT_OBLIGATOIRE)
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    /** Facultative : sans date de fin, le contrat dure un an. */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    @NotNull(message = ContratService.FREQUENCE_OBLIGATOIRE)
    private FrequencePaiement frequencePaiement;

    public static ContratForm de(Contrat c) {
        ContratForm f = new ContratForm();
        f.numeroClient = c.getClient().getNumeroClient();
        f.type = c.getTypeAssurance().getId();
        c.getGaranties().stream().map(Garantie::getId).forEach(f.garanties::add);
        f.dateDebut = c.getDateDebut();
        f.dateFin = c.getDateFin();
        f.frequencePaiement = c.getFrequencePaiement();
        return f;
    }

    public String getNumeroClient() { return numeroClient; }
    /** Sans espaces autour et en majuscules : {@code cli-000001} désigne {@code CLI-000001}. */
    public void setNumeroClient(String numeroClient) {
        this.numeroClient = numeroClient == null ? null : numeroClient.strip().toUpperCase(Locale.ROOT);
    }
    public Long getType() { return type; }
    public void setType(Long type) { this.type = type; }
    public Set<Long> getGaranties() { return garanties; }
    public void setGaranties(Set<Long> garanties) { this.garanties = garanties; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }
    public FrequencePaiement getFrequencePaiement() { return frequencePaiement; }
    public void setFrequencePaiement(FrequencePaiement frequencePaiement) {
        this.frequencePaiement = frequencePaiement;
    }
}
