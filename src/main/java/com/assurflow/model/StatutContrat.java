package com.assurflow.model;

/**
 * Statut d'un contrat. Les transitions autorisées sont portées par
 * {@code ContratService} (document de conception, section 7.2).
 */
public enum StatutContrat {
    EN_ATTENTE,
    ACTIF,
    SUSPENDU,
    EXPIRE,
    RESILIE
}
