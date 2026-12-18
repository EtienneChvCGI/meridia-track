package com.meridiatrack.common;

import java.math.BigDecimal;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Validateur de {@link MaxDecimals} : compte les décimales significatives (zéros finaux ignorés).
 */
public class MaxDecimalsValidator implements ConstraintValidator<MaxDecimals, BigDecimal> {

    private int maxDecimals;

    @Override
    public void initialize(MaxDecimals constraint) {
        this.maxDecimals = constraint.value();
    }

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value.stripTrailingZeros().scale() <= maxDecimals;
    }
}
