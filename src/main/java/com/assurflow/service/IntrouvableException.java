package com.assurflow.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Élément inexistant ou appartenant à un autre client, sans distinguer les deux cas : non
 * rattrapée par un contrôleur, elle donne la page 404 (document de conception, section 5.3).
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class IntrouvableException extends RegleMetierException {

    public IntrouvableException(String message) {
        super(message);
    }
}
