package com.meridiatrack.parcel;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Contrainte de format d'un numéro de suivi ({@value TrackingNumberGenerator#FORMAT_REGEX}).
 * À placer sur les paramètres de chemin {@code {trackingNumber}} : une valeur invalide donne une réponse 400.
 */
@NotNull
@Pattern(regexp = TrackingNumberGenerator.FORMAT_REGEX)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Documented
@Target({ ElementType.PARAMETER, ElementType.FIELD })
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidTrackingNumber {

    String message() default "Le numéro de suivi doit respecter le format MT suivi de 10 chiffres";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
