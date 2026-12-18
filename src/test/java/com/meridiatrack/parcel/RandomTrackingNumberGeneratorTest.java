package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RandomTrackingNumberGeneratorTest {

    /** Graine fixe : rend les tests déterministes (option B validée par l'utilisateur le 2026-12-18). */
    private static final long SEED = 20261218L;

    private final RandomTrackingNumberGenerator generator = new RandomTrackingNumberGenerator();

    @Test
    @DisplayName("US-02 C1 : le format imposé est exactement ^MT[0-9]{10}$")
    void formatRegex_isExpectedPattern() {
        assertThat(TrackingNumberGenerator.FORMAT_REGEX).isEqualTo("^MT[0-9]{10}$");
    }

    @Test
    @DisplayName("US-02 C1 : chaque numéro généré respecte ^MT[0-9]{10}$")
    void generate_respectsFormat() {
        for (int i = 0; i < 1_000; i++) {
            assertThat(generator.generate()).matches("^MT[0-9]{10}$");
        }
    }

    @Test
    @DisplayName("US-02 C2 : 1 000 numéros générés successivement sont tous différents (graine fixe, déterministe)")
    void generate_thousandNumbers_allDistinct() {
        // Given
        RandomTrackingNumberGenerator seeded = new RandomTrackingNumberGenerator(new Random(SEED));

        // When
        Set<String> numbers = new HashSet<>();
        for (int i = 0; i < 1_000; i++) {
            numbers.add(seeded.generate());
        }

        // Then
        assertThat(numbers).hasSize(1_000);
    }

    @Test
    @DisplayName("Décision (b) : deux générateurs de même graine produisent la même séquence")
    void generate_sameSeed_sameSequence() {
        // Given
        RandomTrackingNumberGenerator first = new RandomTrackingNumberGenerator(new Random(SEED));
        RandomTrackingNumberGenerator second = new RandomTrackingNumberGenerator(new Random(SEED));

        // When
        List<String> firstSequence = new ArrayList<>();
        List<String> secondSequence = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            firstSequence.add(first.generate());
            secondSequence.add(second.generate());
        }

        // Then
        assertThat(firstSequence).isEqualTo(secondSequence);
    }

    @Test
    @DisplayName("Décision (b) : avec graine fixe, chaque numéro respecte ^MT[0-9]{10}$")
    void generate_seeded_respectsFormat() {
        // Given
        RandomTrackingNumberGenerator seeded = new RandomTrackingNumberGenerator(new Random(SEED));

        // When / Then
        for (int i = 0; i < 1_000; i++) {
            assertThat(seeded.generate()).matches("^MT[0-9]{10}$");
        }
    }

    @Test
    @DisplayName("Décision (b) : source d'aléa null refusée -> NullPointerException")
    void constructor_nullRandom_throwsNullPointerException() {
        assertThatThrownBy(() -> new RandomTrackingNumberGenerator(null))
                .isInstanceOf(NullPointerException.class);
    }
}
