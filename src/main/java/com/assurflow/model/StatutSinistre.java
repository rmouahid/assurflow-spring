package com.assurflow.model;

/**
 * Statut d'un sinistre. Les transitions autorisées sont portées par
 * {@code SinistreService} (document de conception, section 7.4).
 */
public enum StatutSinistre {
    DECLARE,
    EN_ANALYSE,
    ACCEPTE,
    REFUSE,
    INDEMNISE
}
