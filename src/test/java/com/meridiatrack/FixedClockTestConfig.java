package com.meridiatrack;

import java.time.Clock;
import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import com.meridiatrack.common.ClockConfig;

/**
 * Remplace l'horloge de l'application par une horloge fixe pour rendre les tests déterministes.
 * <p>
 * L'horloge est fixée dans le fuseau applicatif {@link ClockConfig#APPLICATION_ZONE} (Europe/Paris),
 * comme l'horloge de production : la « date du jour » vue par les tests est donc calculée comme en production.
 * {@link #FIXED_INSTANT} vaut 10 h 00 UTC, soit 11 h 00 à Paris : la date du jour est le 18/12/2026
 * dans les deux fuseaux, ce qui ne change aucune assertion existante.
 */
@TestConfiguration
public class FixedClockTestConfig {

    /** Instant de référence des tests : 18 décembre 2026, 10 h 00 UTC (11 h 00 à Paris). */
    public static final Instant FIXED_INSTANT = Instant.parse("2026-12-18T10:00:00Z");

    /** Horloge fixe à {@link #FIXED_INSTANT}, dans le fuseau applicatif Europe/Paris. */
    public static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ClockConfig.APPLICATION_ZONE);

    @Bean
    @Primary
    public Clock fixedClock() {
        return FIXED_CLOCK;
    }
}
