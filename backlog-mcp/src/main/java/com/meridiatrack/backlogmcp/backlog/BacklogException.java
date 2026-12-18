package com.meridiatrack.backlogmcp.backlog;

/**
 * Paramètre invalide ou règle du workflow non respectée. Le message est renvoyé tel quel à l'agent.
 */
public class BacklogException extends RuntimeException {

    public BacklogException(String message) {
        super(message);
    }

    public BacklogException(String message, Throwable cause) {
        super(message, cause);
    }
}
