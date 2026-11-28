package com.assurflow.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Référentiel des documents à fournir pour un type de sinistre
 * (par exemple « Constat amiable » pour un accident).
 */
@Entity
@Table(name = "piece_requise")
public class PieceRequise extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "type_sinistre", nullable = false, length = 25)
    private TypeSinistre typeSinistre;

    @Column(name = "libelle", nullable = false, length = 255)
    private String libelle;

    public PieceRequise() {
    }

    public TypeSinistre getTypeSinistre() {
        return typeSinistre;
    }

    public void setTypeSinistre(TypeSinistre typeSinistre) {
        this.typeSinistre = typeSinistre;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }
}
