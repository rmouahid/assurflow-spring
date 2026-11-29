package com.assurflow.ai;

import java.util.List;

/**
 * Implémentation de repli quand {@code AI_API_KEY} ou {@code AI_MODEL} est absente : l'application
 * démarre normalement et l'assistant affiche « non configuré ».
 */
public class LlmNonConfigure implements LlmClient {

    static final String MESSAGE = "L'assistant n'est pas configuré.";

    @Override
    public LlmReponse envoyer(String consigneSysteme, List<LlmMessage> messages, List<OutilDefinition> outils) {
        throw new LlmIndisponibleException(MESSAGE);
    }
}
