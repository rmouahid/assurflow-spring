package com.assurflow.service.stats;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Valeur d'un indicateur pour un mois, un point d'une courbe Chart.js.
 *
 * <p>Les getters existent pour les JSP : l'EL de Tomcat 10.1 ne lit pas les composants d'un record.
 *
 * @param mois   mois concerné
 * @param valeur valeur du mois ; {@code 0} quand il n'y a aucune donnée, jamais {@code null}
 */
public record PointMensuel(YearMonth mois, BigDecimal valeur) {

    public YearMonth getMois() {
        return mois;
    }

    public BigDecimal getValeur() {
        return valeur;
    }
}
