package com.meridiatrack.parcel;

/**
 * Génère des numéros de suivi candidats au format {@value #FORMAT_REGEX}.
 * L'unicité est vérifiée par {@link ParcelService}, pas par le générateur.
 */
public interface TrackingNumberGenerator {

    /** Format imposé d'un numéro de suivi. */
    String FORMAT_REGEX = "^MT[0-9]{10}$";

    String generate();
}
