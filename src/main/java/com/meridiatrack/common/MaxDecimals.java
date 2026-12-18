package com.meridiatrack.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Limite le nombre de décimales d'un {@link java.math.BigDecimal}, après suppression des zéros finaux
 * (2.500 compte 1 décimale). Ne contrôle ni la partie entière ni la borne : {@code null} est valide.
 */
@Documented
@Constraint(validatedBy = MaxDecimalsValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.METHOD,
        ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE })
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxDecimals {

    /** Nombre maximal de décimales significatives. */
    int value();

    String message() default "Le nombre de décimales ne doit pas dépasser {value}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
