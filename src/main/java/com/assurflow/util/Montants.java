package com.assurflow.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Lecture d'un montant saisi en euros, comme en J2EE : {@code 12.50} ou {@code 12,50}, deux décimales au plus. */
public final class Montants {

    private static final Pattern MONTANT = Pattern.compile("-?\\d{1,10}([.,]\\d{1,2})?");

    private Montants() {
    }

    /** Montant à l'échelle 2 ({@code 12} → {@code 12.00}), ou {@code null} s'il est absent ou illisible. */
    public static BigDecimal lire(String brut) {
        if (brut == null || !MONTANT.matcher(brut.trim()).matches()) {
            return null;
        }
        return new BigDecimal(brut.trim().replace(',', '.')).setScale(2);
    }

    /** Montant affiché dans un champ de formulaire ({@code 1500.00}). */
    public static String ecrire(BigDecimal montant) {
        return montant == null ? "" : montant.toPlainString();
    }
}
