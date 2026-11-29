package com.assurflow.ai;

import java.util.List;

/**
 * Réponse du modèle : un texte, des appels d'outils, ou les deux.
 *
 * @param texte  texte de la réponse ; {@code null} si le modèle ne fait qu'appeler des outils
 * @param appels outils que le modèle demande d'exécuter (vide s'il a fini)
 */
public record LlmReponse(String texte, List<AppelOutil> appels) {

    public LlmReponse {
        appels = appels == null ? List.of() : List.copyOf(appels);
    }

    /** Vrai si le modèle attend le résultat d'au moins un outil. */
    public boolean demandeDesOutils() {
        return !appels.isEmpty();
    }
}
