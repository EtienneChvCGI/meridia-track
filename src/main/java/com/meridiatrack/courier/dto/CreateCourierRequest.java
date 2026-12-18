package com.meridiatrack.courier.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.meridiatrack.common.MaxDecimals;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Requête de création d'un livreur.
 * Les champs inconnus (dont {@code id}) sont ignorés : l'identifiant est toujours généré par la base.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateCourierRequest(

        @NotBlank(message = "Le prénom du livreur est obligatoire")
        @Size(max = 50, message = "Le prénom du livreur ne doit pas dépasser 50 caractères")
        String firstName,

        @NotBlank(message = "Le nom du livreur est obligatoire")
        @Size(max = 50, message = "Le nom du livreur ne doit pas dépasser 50 caractères")
        String lastName,

        @NotNull(message = "La capacité maximale est obligatoire")
        @DecimalMin(value = "0", inclusive = false,
                message = "La capacité maximale doit être strictement supérieure à 0")
        @DecimalMax(value = "1000", message = "La capacité maximale ne doit pas dépasser 1000 kg")
        @MaxDecimals(value = 2, message = "La capacité maximale doit comporter au plus 2 décimales")
        BigDecimal maxCapacityKg) {
}
