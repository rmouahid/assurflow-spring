package com.assurflow.web;

import java.io.Serializable;

/**
 * Message affiché une fois, après une redirection.
 *
 * <p>Convention : après un POST réussi, le contrôleur appelle
 * {@code redirectAttributes.addFlashAttribute("flash", new Flash("success", "…"))}
 * puis redirige. Le nom d'attribut {@code flash} est celui que lit {@code common/_flash.jsp},
 * identique à la version J2EE.
 *
 * <p>Les getters existent pour les JSP : l'EL de Tomcat 10.1 (EL 5.0) ne lit pas
 * les composants d'un record, seulement les propriétés JavaBean ({@code ${flash.type}}).
 *
 * @param type    classe d'alerte Bootstrap : {@code success}, {@code danger}, {@code warning} ou {@code info}
 * @param message texte affiché à l'utilisateur
 */
public record Flash(String type, String message) implements Serializable {

    public String getType() {
        return type;
    }

    public String getMessage() {
        return message;
    }
}
