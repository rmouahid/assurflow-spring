package com.assurflow.ai;

/**
 * Outil proposé au modèle.
 *
 * @param nom         nom de l'outil ({@code mes_contrats})
 * @param description à quoi il sert, pour que le modèle sache quand l'appeler
 * @param schemaJson  schéma JSON (objet) de ses arguments, par exemple
 *                    {@code {"type":"object","properties":{},"required":[]}}
 */
public record OutilDefinition(String nom, String description, String schemaJson) {
}
