package com.meridiatrack.parcel;

import com.meridiatrack.common.ResourceNotFoundException;

/**
 * Aucun colis ne correspond au numéro de suivi demandé (404).
 */
public class ParcelNotFoundException extends ResourceNotFoundException {

    public ParcelNotFoundException(String trackingNumber) {
        super("Colis introuvable : " + trackingNumber);
    }
}
