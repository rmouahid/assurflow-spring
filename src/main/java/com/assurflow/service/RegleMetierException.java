package com.assurflow.service;

/** Règle métier non respectée ; le message est destiné à l'utilisateur. */
public class RegleMetierException extends RuntimeException {

    public RegleMetierException(String message) {
        super(message);
    }
}
