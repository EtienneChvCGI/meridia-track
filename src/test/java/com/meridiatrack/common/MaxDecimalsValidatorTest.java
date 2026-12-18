package com.meridiatrack.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Décision du 2026-12-18 (a) : {@code @MaxDecimals(2)} compte les décimales significatives (zéros finaux ignorés).
 */
class MaxDecimalsValidatorTest {

    /** Porteur de l'annotation à tester, avec value = 2. */
    private static final class Holder {
        @MaxDecimals(2)
        private BigDecimal value;
    }

    private MaxDecimalsValidator validator;

    @BeforeEach
    void setUp() throws NoSuchFieldException {
        MaxDecimals annotation = Holder.class.getDeclaredField("value").getAnnotation(MaxDecimals.class);
        validator = new MaxDecimalsValidator();
        validator.initialize(annotation);
    }

    @Test
    @DisplayName("Décision (a) : null est valide (l'obligation relève de @NotNull)")
    void isValid_null_returnsTrue() {
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @ParameterizedTest(name = "{0} est valide")
    @ValueSource(strings = { "2.5", "2.50", "2.500", "30", "3E+1" })
    @DisplayName("Décision (a) : au plus 2 décimales significatives -> valide (zéros finaux et notation exponentielle)")
    void isValid_atMostTwoSignificantDecimals_returnsTrue(String value) {
        // Given
        BigDecimal number = new BigDecimal(value);

        // When / Then
        assertThat(validator.isValid(number, null)).isTrue();
    }

    @ParameterizedTest(name = "{0} est refusé")
    @ValueSource(strings = { "2.555", "0.001" })
    @DisplayName("Décision (a) : plus de 2 décimales significatives -> refusé")
    void isValid_moreThanTwoSignificantDecimals_returnsFalse(String value) {
        // Given
        BigDecimal number = new BigDecimal(value);

        // When / Then
        assertThat(validator.isValid(number, null)).isFalse();
    }
}
