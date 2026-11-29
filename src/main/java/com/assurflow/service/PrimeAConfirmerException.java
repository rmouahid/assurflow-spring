package com.assurflow.service;

/** La prime que le client a vue n'est pas celle de sa demande : rien n'est créé tant qu'il ne l'a pas vue. */
public class PrimeAConfirmerException extends RegleMetierException {

    public PrimeAConfirmerException(String message) {
        super(message);
    }
}
