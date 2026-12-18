package com.meridiatrack.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Décision du 2026-12-18 (c) : le fuseau applicatif est Europe/Paris.
 */
class ClockConfigTest {

    @Test
    @DisplayName("Décision (c) : le fuseau applicatif est Europe/Paris")
    void applicationZone_isEuropeParis() {
        assertThat(ClockConfig.APPLICATION_ZONE).isEqualTo(ZoneId.of("Europe/Paris"));
    }

    @Test
    @DisplayName("Décision (c) : le bean Clock utilise le fuseau Europe/Paris")
    void clockBean_usesEuropeParisZone() {
        // When
        Clock clock = new ClockConfig().clock();

        // Then
        assertThat(clock.getZone()).isEqualTo(ZoneId.of("Europe/Paris"));
    }
}
