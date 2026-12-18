package com.meridiatrack.parcel.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.meridiatrack.common.MaxDecimals;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Requête de création d'un colis.
 * Les champs inconnus (dont {@code status} et {@code trackingNumber}) sont ignorés :
 * le statut et le numéro de suivi sont toujours fixés par le serveur.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CreateParcelRequest(

        @NotBlank(message = "Le nom de l'expéditeur est obligatoire")
        @Size(max = 100, message = "Le nom de l'expéditeur ne doit pas dépasser 100 caractères")
        String senderName,

        @NotBlank(message = "Le nom du destinataire est obligatoire")
        @Size(max = 100, message = "Le nom du destinataire ne doit pas dépasser 100 caractères")
        String recipientName,

        @NotBlank(message = "L'adresse de livraison est obligatoire")
        @Size(max = 255, message = "L'adresse de livraison ne doit pas dépasser 255 caractères")
        String deliveryAddress,

        @NotNull(message = "Le poids est obligatoire")
        @DecimalMin(value = "0", inclusive = false, message = "Le poids doit être strictement supérieur à 0")
        @DecimalMax(value = "30", message = "Le poids ne doit pas dépasser 30 kg")
        @MaxDecimals(value = 2, message = "Le poids doit comporter au plus 2 décimales")
        BigDecimal weightKg,

        @NotNull(message = "La date de livraison prévue est obligatoire (format AAAA-MM-JJ)")
        LocalDate expectedDeliveryDate) {
}
