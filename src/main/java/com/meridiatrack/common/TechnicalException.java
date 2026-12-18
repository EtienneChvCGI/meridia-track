package com.meridiatrack.common;

/**
 * Échec technique empêchant de traiter la requête : traduit en réponse 500 avec un message explicite.
 */
public class TechnicalException extends RuntimeException {

    public TechnicalException(String message) {
        super(message);
    }
}
