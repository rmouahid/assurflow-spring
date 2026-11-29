package com.assurflow.web.form;

import com.assurflow.model.TypeSinistre;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/**
 * Déclaration d'un sinistre par un client, avec les noms de champs de la JSP J2EE. Aucune contrainte
 * ici : toutes les règles de la section 7.4 sont vérifiées par {@code SinistreService}.
 * Le montant reste du texte pour être réaffiché tel quel. Exposé à la JSP sous le nom {@code valeurs}.
 */
public class SinistreForm {

    private Long contrat;
    private Long garantie;
    private TypeSinistre type;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateSurvenance;

    private String montantEstime;
    private String description;

    public Long getContrat() { return contrat; }
    public void setContrat(Long contrat) { this.contrat = contrat; }
    public Long getGarantie() { return garantie; }
    public void setGarantie(Long garantie) { this.garantie = garantie; }
    public TypeSinistre getType() { return type; }
    public void setType(TypeSinistre type) { this.type = type; }
    public LocalDate getDateSurvenance() { return dateSurvenance; }
    public void setDateSurvenance(LocalDate dateSurvenance) { this.dateSurvenance = dateSurvenance; }
    public String getMontantEstime() { return montantEstime; }
    public void setMontantEstime(String montantEstime) { this.montantEstime = montantEstime; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
