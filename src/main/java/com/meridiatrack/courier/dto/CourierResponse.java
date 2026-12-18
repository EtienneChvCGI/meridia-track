package com.meridiatrack.courier.dto;

import java.math.BigDecimal;

import com.meridiatrack.courier.Courier;

/**
 * Représentation d'un livreur renvoyée par l'API : exactement 4 champs.
 */
public record CourierResponse(
        Long id,
        String firstName,
        String lastName,
        BigDecimal maxCapacityKg) {

    public static CourierResponse from(Courier courier) {
        return new CourierResponse(
                courier.getId(),
                courier.getFirstName(),
                courier.getLastName(),
                courier.getMaxCapacityKg());
    }
}
