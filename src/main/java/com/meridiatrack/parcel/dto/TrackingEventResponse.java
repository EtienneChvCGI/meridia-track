package com.meridiatrack.parcel.dto;

import java.time.Instant;

import com.meridiatrack.parcel.ParcelStatus;
import com.meridiatrack.parcel.TrackingEvent;

/**
 * Événement de l'historique de suivi renvoyé par l'API. {@code comment} vaut {@code null} s'il est absent.
 */
public record TrackingEventResponse(ParcelStatus status, Instant occurredAt, String comment) {

    public static TrackingEventResponse from(TrackingEvent event) {
        return new TrackingEventResponse(event.getStatus(), event.getOccurredAt(), event.getComment());
    }
}
