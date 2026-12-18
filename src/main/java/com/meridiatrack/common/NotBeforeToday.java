package com.meridiatrack.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Refuse une {@link java.time.LocalDate} antérieure à la date du jour, calculée dans le fuseau applicatif
 * (Europe/Paris) à partir de la {@link java.time.Clock} injectée. La date du jour est acceptée.
 * {@code null} est valide : l'obligation est portée par {@code @NotNull}.
 * <p>
 * Le validateur reçoit la {@code Clock} par son constructeur : il est instancié par la fabrique de validateurs
 * de Spring, qui exige un bean {@code Clock} dans le contexte.
 */
@Documented
@Constraint(validatedBy = NotBeforeTodayValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.METHOD,
        ElementType.ANNOTATION_TYPE, ElementType.TYPE_USE })
@Retention(RetentionPolicy.RUNTIME)
public @interface NotBeforeToday {

    String message() default "La date ne peut pas être antérieure à la date du jour";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
