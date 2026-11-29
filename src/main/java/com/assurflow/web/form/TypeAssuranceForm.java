package com.assurflow.web.form;

import com.assurflow.model.Garantie;
import com.assurflow.model.TypeAssurance;
import com.assurflow.util.Montants;
import com.assurflow.web.form.contrainte.Montant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Type d'assurance saisi par l'administrateur, avec les garanties disponibles cochées.
 * Exposé à la JSP sous le nom {@code valeurs}.
 */
public class TypeAssuranceForm {

    @Pattern(regexp = Regles.FORMAT_CODE, message = Regles.CODE)
    private String code;

    @NotBlank(message = Regles.NOM)
    @Size(max = 100, message = Regles.NOM)
    private String nom;

    private String description;

    @Montant(message = Regles.PRIX_BASE)
    private String prixBase;

    @NotEmpty(message = Regles.GARANTIES)
    private Set<Long> garantieIds = new LinkedHashSet<>();

    /** Formulaire pré-rempli ; les garanties du type doivent être chargées. */
    public static TypeAssuranceForm de(TypeAssurance t) {
        TypeAssuranceForm f = new TypeAssuranceForm();
        f.code = t.getCode();
        f.nom = t.getNom();
        f.description = t.getDescription();
        f.prixBase = Montants.ecrire(t.getPrixBase());
        f.garantieIds = t.getGarantiesDisponibles().stream().map(Garantie::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return f;
    }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPrixBase() { return prixBase; }
    public void setPrixBase(String prixBase) { this.prixBase = prixBase; }
    public Set<Long> getGarantieIds() { return garantieIds; }
    public void setGarantieIds(Set<Long> garantieIds) {
        this.garantieIds = garantieIds == null ? new LinkedHashSet<>() : garantieIds;
    }
}
