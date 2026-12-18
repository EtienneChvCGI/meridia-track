package com.meridiatrack.common;

/**
 * Ressource introuvable : traduite en réponse 404.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
