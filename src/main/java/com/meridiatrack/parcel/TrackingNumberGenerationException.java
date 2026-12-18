package com.meridiatrack.parcel;

import com.meridiatrack.common.TechnicalException;

/**
 * Aucun numéro de suivi libre n'a pu être obtenu dans le nombre de tentatives autorisé (500).
 */
public class TrackingNumberGenerationException extends TechnicalException {

    public TrackingNumberGenerationException(int attempts) {
        super("Impossible de générer un numéro de suivi unique après " + attempts + " tentatives");
    }
}
