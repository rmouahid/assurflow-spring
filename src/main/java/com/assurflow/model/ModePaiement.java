package com.assurflow.model;

/**
 * Moyen utilisé pour régler une échéance.
 */
public enum ModePaiement {
    CARTE("Carte"),
    VIREMENT("Virement"),
    PRELEVEMENT("Prélèvement"),
    CHEQUE("Chèque"),
    ESPECES("Espèces");

    private final String libelle;

    ModePaiement(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
