package com.assurflow.ai;

import java.util.List;

/**
 * Un message de la conversation envoyée au modèle (la consigne système est à part).
 *
 * @param role        qui parle
 * @param contenu     texte du message ; pour {@link Role#OUTIL}, le résultat JSON de l'outil ;
 *                    peut être {@code null} pour un message de l'assistant qui ne fait qu'appeler des outils
 * @param appelsOutil outils demandés par l'assistant dans ce message (vide sinon)
 * @param idAppel     pour {@link Role#OUTIL} : identifiant de l'appel auquel ce message répond ; {@code null} sinon
 */
public record LlmMessage(Role role, String contenu, List<AppelOutil> appelsOutil, String idAppel) {

    /** Auteur d'un message. */
    public enum Role {
        UTILISATEUR,
        ASSISTANT,
        OUTIL
    }

    public LlmMessage {
        appelsOutil = appelsOutil == null ? List.of() : List.copyOf(appelsOutil);
    }

    /** Question du client. */
    public static LlmMessage utilisateur(String contenu) {
        return new LlmMessage(Role.UTILISATEUR, contenu, List.of(), null);
    }

    /** Réponse de l'assistant, avec éventuellement des appels d'outils. */
    public static LlmMessage assistant(String contenu, List<AppelOutil> appelsOutil) {
        return new LlmMessage(Role.ASSISTANT, contenu, appelsOutil, null);
    }

    /** Résultat de l'appel d'outil {@code idAppel}. */
    public static LlmMessage resultatOutil(String idAppel, String resultatJson) {
        return new LlmMessage(Role.OUTIL, resultatJson, List.of(), idAppel);
    }
}
