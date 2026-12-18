package com.meridiatrack.common;

import java.util.List;

/**
 * Format JSON homogène de toutes les réponses d'erreur de l'API.
 *
 * @param status      code HTTP
 * @param error       libellé du code HTTP (ex. « Bad Request »)
 * @param message     message explicite en français
 * @param path        chemin de la requête
 * @param fieldErrors erreurs par champ (liste vide si l'erreur ne concerne pas un champ précis)
 */
public record ApiError(int status, String error, String message, String path, List<FieldErrorDetail> fieldErrors) {

    /**
     * Erreur portant sur un champ de la requête (corps ou paramètre de chemin).
     */
    public record FieldErrorDetail(String field, String message) {
    }
}
