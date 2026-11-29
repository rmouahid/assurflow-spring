package com.assurflow.ai;

/**
 * Appel d'outil demandé par le modèle.
 *
 * @param id            identifiant de l'appel, à renvoyer avec le résultat
 * @param nom           nom de l'outil
 * @param argumentsJson arguments, en JSON (objet), tels que le modèle les a écrits : à valider avant usage
 */
public record AppelOutil(String id, String nom, String argumentsJson) {
}
