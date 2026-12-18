package com.meridiatrack.common;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Expose l'horloge utilisée par tous les calculs dépendant de la date ou de l'heure.
 * Fuseau applicatif : Europe/Paris, la « date du jour » est donc celle de Paris, quel que soit le fuseau du serveur.
 * Les tests la remplacent par une horloge fixe ({@code Clock.fixed(...)}).
 */
@Configuration
public class ClockConfig {

    /** Fuseau applicatif (décision du 2026-12-18). */
    public static final ZoneId APPLICATION_ZONE = ZoneId.of("Europe/Paris");

    @Bean
    public Clock clock() {
        return Clock.system(APPLICATION_ZONE);
    }
}
