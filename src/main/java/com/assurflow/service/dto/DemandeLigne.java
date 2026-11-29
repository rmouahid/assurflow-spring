package com.assurflow.service.dto;

import java.time.LocalDateTime;

/** Ligne de l'historique des demandes, avec ses propriétés accessibles depuis la JSP. */
public record DemandeLigne(String type, String numero, LocalDateTime date, String statut, String lien) {

    public static final String SOUSCRIPTION = "Souscription";
    public static final String SINISTRE = "Sinistre";

    public String getType() {
        return type;
    }

    public String getNumero() {
        return numero;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public String getStatut() {
        return statut;
    }

    public String getLien() {
        return lien;
    }
}
