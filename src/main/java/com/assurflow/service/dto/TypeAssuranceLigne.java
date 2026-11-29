package com.assurflow.service.dto;

import com.assurflow.model.TypeAssurance;

/**
 * Une ligne de la liste des types d'assurance de l'administrateur.
 *
 * @param type           le type, avec ses garanties chargées
 * @param nombreContrats nombre de contrats de ce type, quel que soit leur statut
 */
public record TypeAssuranceLigne(TypeAssurance type, long nombreContrats) {

    /** Nombre de garanties disponibles pour ce type. */
    public int getNombreGaranties() {
        return type.getGarantiesDisponibles().size();
    }

    public TypeAssurance getType() {
        return type;
    }

    public long getNombreContrats() {
        return nombreContrats;
    }
}
