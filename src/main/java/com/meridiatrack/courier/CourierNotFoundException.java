package com.meridiatrack.courier;

import com.meridiatrack.common.ResourceNotFoundException;

/**
 * Aucun livreur ne correspond à l'identifiant demandé (404).
 */
public class CourierNotFoundException extends ResourceNotFoundException {

    public CourierNotFoundException(Long id) {
        super("Livreur introuvable : " + id);
    }
}
