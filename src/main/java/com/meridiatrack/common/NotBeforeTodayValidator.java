package com.meridiatrack.common;

import java.time.Clock;
import java.time.LocalDate;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validateur de {@link NotBeforeToday} : la date du jour est {@code LocalDate.now(clock)}, avec l'horloge
 * applicative (fuseau Europe/Paris).
 */
public class NotBeforeTodayValidator implements ConstraintValidator<NotBeforeToday, LocalDate> {

    private final Clock clock;

    public NotBeforeTodayValidator(Clock clock) {
        this.clock = clock;
    }

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return !value.isBefore(LocalDate.now(clock));
    }
}
