package com.assurflow.model;

/**
 * Fréquence des échéances d'un contrat, avec le nombre d'échéances par an.
 */
public enum FrequencePaiement {
    MENSUELLE(12),
    TRIMESTRIELLE(4),
    ANNUELLE(1);

    private final int echeancesParAn;

    FrequencePaiement(int echeancesParAn) {
        this.echeancesParAn = echeancesParAn;
    }

    /** Nombre d'échéances sur un an : 12, 4 ou 1. */
    public int echeancesParAn() {
        return echeancesParAn;
    }
}
