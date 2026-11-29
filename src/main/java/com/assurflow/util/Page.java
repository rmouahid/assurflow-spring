package com.assurflow.util;

import java.util.List;

/**
 * Une page d'une liste : les éléments à afficher et de quoi construire la
 * pagination ({@code common/_pagination.jsp}).
 *
 * <p>Les getters existent pour les JSP : l'EL de Tomcat 10.1 (EL 5.0) ne lit pas
 * les composants d'un record, seulement les propriétés JavaBean
 * ({@code ${page.nombrePages}}). Ceux qui calculent un numéro de page
 * ({@link #getNumeroAffiche()}, {@link #getNumeroPrecedent()},
 * {@link #getNumeroSuivant()}) évitent tout calcul dans la JSP.
 *
 * @param elements éléments de la page, dans l'ordre d'affichage
 * @param numero   numéro de la page, à partir de 0
 * @param taille   nombre d'éléments par page ({@link #TAILLE} pour les listes de l'application)
 * @param total    nombre d'éléments de la liste entière, toutes pages confondues
 * @param <T>      type des éléments
 */
public record Page<T>(List<T> elements, int numero, int taille, long total) {

    /** Nombre d'éléments par page de toutes les listes. */
    public static final int TAILLE = 20;

    /**
     * @throws IllegalArgumentException si {@code numero} ou {@code total} est négatif, ou si
     *                                  {@code taille} n'est pas strictement positive
     */
    public Page {
        if (numero < 0 || taille <= 0 || total < 0) {
            throw new IllegalArgumentException(
                    "numero >= 0, taille > 0 et total >= 0 attendus : " + numero + ", " + taille + ", " + total);
        }
        elements = List.copyOf(elements);
    }

    public List<T> getElements() {
        return elements;
    }

    public int getNumero() {
        return numero;
    }

    public int getTaille() {
        return taille;
    }

    public long getTotal() {
        return total;
    }

    /** Nombre de pages de la liste : au moins 1, une liste vide a une page vide. */
    public int getNombrePages() {
        long pages = (total + taille - 1) / taille;
        return (int) Math.min(Math.max(pages, 1), Integer.MAX_VALUE);
    }

    public boolean isPremiere() {
        return numero == 0;
    }

    public boolean isDerniere() {
        return numero >= getNombrePages() - 1;
    }

    /** Numéro à afficher à l'utilisateur, à partir de 1. */
    public int getNumeroAffiche() {
        return numero + 1;
    }

    /**
     * Numéro de la page du lien « Précédent ». Pour une page demandée au-delà de la
     * dernière, c'est la dernière page qui existe.
     */
    public int getNumeroPrecedent() {
        return Math.max(0, Math.min(numero, getNombrePages()) - 1);
    }

    /** Numéro de la page du lien « Suivant » ; reste sur la dernière page. */
    public int getNumeroSuivant() {
        return Math.min(numero + 1, getNombrePages() - 1);
    }
}
