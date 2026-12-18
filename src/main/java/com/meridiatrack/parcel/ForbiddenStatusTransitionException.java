package com.meridiatrack.parcel;

import com.meridiatrack.common.BusinessRuleViolationException;

/**
 * Transition de statut non autorisée par {@link ParcelStatus} (409).
 * Message identique pour tous les refus, y compris vers le même statut et depuis un statut terminal.
 */
public class ForbiddenStatusTransitionException extends BusinessRuleViolationException {

    private final ParcelStatus currentStatus;
    private final ParcelStatus requestedStatus;

    public ForbiddenStatusTransitionException(ParcelStatus currentStatus, ParcelStatus requestedStatus) {
        super("Transition interdite : " + currentStatus + " -> " + requestedStatus);
        this.currentStatus = currentStatus;
        this.requestedStatus = requestedStatus;
    }

    public ParcelStatus getCurrentStatus() {
        return currentStatus;
    }

    public ParcelStatus getRequestedStatus() {
        return requestedStatus;
    }
}
