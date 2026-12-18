package com.meridiatrack.common;

/**
 * Valeur de champ refusée par une règle de validation de la couche Service : traduite en réponse 400.
 */
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
