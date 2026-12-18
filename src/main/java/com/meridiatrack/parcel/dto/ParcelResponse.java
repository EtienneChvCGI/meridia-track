package com.meridiatrack.parcel.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.meridiatrack.parcel.Parcel;
import com.meridiatrack.parcel.ParcelStatus;

/**
 * Représentation d'un colis renvoyée par l'API : exactement 9 champs, sans identifiant technique.
 */
public record ParcelResponse(
        String trackingNumber,
        String senderName,
        String recipientName,
        String deliveryAddress,
        BigDecimal weightKg,
        LocalDate expectedDeliveryDate,
        ParcelStatus status,
        Instant createdAt,
        Instant updatedAt) {

    public static ParcelResponse from(Parcel parcel) {
        return new ParcelResponse(
                parcel.getTrackingNumber(),
                parcel.getSenderName(),
                parcel.getRecipientName(),
                parcel.getDeliveryAddress(),
                parcel.getWeightKg(),
                parcel.getExpectedDeliveryDate(),
                parcel.getStatus(),
                parcel.getCreatedAt(),
                parcel.getUpdatedAt());
    }
}
