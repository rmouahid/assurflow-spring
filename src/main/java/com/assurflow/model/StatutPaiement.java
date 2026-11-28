package com.assurflow.model;

/**
 * Statut d'une échéance de paiement. Une échéance {@code PAYE} a toujours une
 * date et un mode de paiement (contrainte de la table {@code paiement}).
 */
public enum StatutPaiement {
    EN_ATTENTE,
    PAYE,
    ANNULE
}
