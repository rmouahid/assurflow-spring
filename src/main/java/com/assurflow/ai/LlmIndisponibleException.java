package com.assurflow.ai;

/**
 * L'assistant ne peut pas répondre (non configuré, fournisseur injoignable, clé refusée…).
 * Le message est lisible par l'utilisateur et ne contient jamais la clé.
 */
public class LlmIndisponibleException extends RuntimeException {

    public LlmIndisponibleException(String message) {
        super(message);
    }

    public LlmIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
