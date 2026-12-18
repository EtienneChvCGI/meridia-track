package com.meridiatrack.common;

/**
 * Violation d'une règle métier (transition interdite, capacité dépassée...) : traduite en réponse 409.
 */
public class BusinessRuleViolationException extends RuntimeException {

    public BusinessRuleViolationException(String message) {
        super(message);
    }
}
