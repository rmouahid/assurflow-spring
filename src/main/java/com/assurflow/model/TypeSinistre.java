package com.assurflow.model;

/**
 * Nature d'un sinistre, avec le libellé français affiché dans les vues.
 */
public enum TypeSinistre {
    ACCIDENT("Accident"),
    VOL("Vol"),
    INCENDIE("Incendie"),
    DEGAT_DES_EAUX("Dégât des eaux"),
    BRIS_DE_GLACE("Bris de glace"),
    CATASTROPHE_NATURELLE("Catastrophe naturelle"),
    MALADIE("Maladie"),
    ANNULATION_VOYAGE("Annulation de voyage"),
    AUTRE("Autre");

    private final String libelle;

    TypeSinistre(String libelle) {
        this.libelle = libelle;
    }

    /** Libellé français affichable, par exemple « Dégât des eaux ». */
    public String libelle() {
        return libelle;
    }

    /** Même valeur que {@link #libelle()}, lisible en JSP par {@code ${type.libelle}}. */
    public String getLibelle() {
        return libelle;
    }
}
