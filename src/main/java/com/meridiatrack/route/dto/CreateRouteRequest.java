package com.meridiatrack.route.dto;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.meridiatrack.common.NotBeforeToday;

import jakarta.validation.constraints.NotNull;

/**
 * Requête de création d'une tournée.
 * Les champs inconnus (dont {@code id}) sont ignorés : l'identifiant est toujours généré par la base.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateRouteRequest(

        @NotNull(message = "Le livreur est obligatoire")
        Long courierId,

        @NotNull(message = "La date de tournée est obligatoire (format AAAA-MM-JJ)")
        @NotBeforeToday(message = "La date de tournée ne peut pas être antérieure à la date du jour")
        LocalDate routeDate) {
}
