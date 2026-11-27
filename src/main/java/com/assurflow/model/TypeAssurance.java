package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

/**
 * Type d'assurance du catalogue (auto, habitation, santé…). C'est une donnée,
 * pas une classe : ajouter un type ne demande aucun code.
 *
 * <p>Les garanties disponibles sont chargées à la demande ; pour les afficher
 * dans une JSP, charger le type avec {@code TypeAssuranceDao.findAvecGaranties}.
 */
@Entity
@Table(name = "type_assurance")
public class TypeAssurance extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "prix_base", nullable = false, precision = 12, scale = 2)
    private BigDecimal prixBase;

    @Column(name = "actif", nullable = false)
    private boolean actif = true;

    @ManyToMany
    @JoinTable(name = "type_assurance_garantie",
            joinColumns = @JoinColumn(name = "type_assurance_id"),
            inverseJoinColumns = @JoinColumn(name = "garantie_id"))
    private Set<Garantie> garantiesDisponibles = new HashSet<>();

    public TypeAssurance() {
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrixBase() {
        return prixBase;
    }

    public void setPrixBase(BigDecimal prixBase) {
        this.prixBase = prixBase;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public Set<Garantie> getGarantiesDisponibles() {
        return garantiesDisponibles;
    }

    public void setGarantiesDisponibles(Set<Garantie> garantiesDisponibles) {
        this.garantiesDisponibles = garantiesDisponibles;
    }
}
