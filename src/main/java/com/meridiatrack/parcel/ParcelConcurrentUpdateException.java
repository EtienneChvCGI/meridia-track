package com.meridiatrack.parcel;

import com.meridiatrack.common.BusinessRuleViolationException;

/**
 * Modification concurrente d'un colis détectée par le verrouillage optimiste (409) : la mise à jour
 * se fondait sur une version périmée du colis et a été refusée.
 */
public class ParcelConcurrentUpdateException extends BusinessRuleViolationException {

    private final String trackingNumber;

    public ParcelConcurrentUpdateException(String trackingNumber) {
        super("Modification concurrente du colis " + trackingNumber + ", veuillez réessayer");
        this.trackingNumber = trackingNumber;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }
}
