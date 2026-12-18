package com.meridiatrack.parcel.dto;

import com.meridiatrack.parcel.ParcelStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Requête de changement de statut d'un colis.
 * Un statut hors de la liste de {@link ParcelStatus} est refusé à la lecture du JSON (400, champ {@code status}).
 */
public record UpdateStatusRequest(

        @NotNull(message = "Le statut est obligatoire")
        ParcelStatus status,

        @Size(max = 255, message = "Le commentaire ne doit pas dépasser 255 caractères")
        String comment) {
}
