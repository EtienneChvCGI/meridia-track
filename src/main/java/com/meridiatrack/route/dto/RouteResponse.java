package com.meridiatrack.route.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.meridiatrack.route.DeliveryRoute;

/**
 * Représentation d'une tournée renvoyée par l'API : exactement 5 champs.
 * {@code trackingNumbers} est trié par ordre croissant.
 */
public record RouteResponse(
        Long id,
        Long courierId,
        LocalDate routeDate,
        List<String> trackingNumbers,
        BigDecimal totalWeightKg) {

    public static RouteResponse from(DeliveryRoute route, List<String> trackingNumbers) {
        return new RouteResponse(
                route.getId(),
                route.getCourier().getId(),
                route.getRouteDate(),
                List.copyOf(trackingNumbers),
                route.getTotalWeightKg());
    }
}
