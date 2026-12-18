package com.meridiatrack.route;

import com.meridiatrack.common.ResourceNotFoundException;

/**
 * Aucune tournée ne correspond à l'identifiant demandé (404).
 */
public class RouteNotFoundException extends ResourceNotFoundException {

    public RouteNotFoundException(Long id) {
        super("Tournée introuvable : " + id);
    }
}
