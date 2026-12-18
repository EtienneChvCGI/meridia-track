package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import jakarta.persistence.EntityManager;

/**
 * US-13 C1 (T4) : la version du colis vaut 0 à la création et s'incrémente à chaque changement de statut écrit.
 * Lecture en JPQL : aucun getter de version n'existe (ni n'est ajouté pour les tests).
 */
@DataJpaTest
class ParcelVersionRepositoryTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-17T08:00:00Z");
    private static final Instant CHANGED_AT = Instant.parse("2026-12-18T10:00:00Z");
    private static final String TRACKING_NUMBER = "MT0000054321";

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private EntityManager entityManager;

    private Long versionOf(String trackingNumber) {
        return entityManager
                .createQuery("select p.version from Parcel p where p.trackingNumber = :tn", Long.class)
                .setParameter("tn", trackingNumber)
                .getSingleResult();
    }

    private Parcel savedParcel() {
        return parcelRepository.saveAndFlush(new Parcel(TRACKING_NUMBER, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20),
                CREATED_AT));
    }

    @Test
    @DisplayName("US-13 C1 : un colis créé a la version 0")
    void save_newParcel_hasVersionZero() {
        // Given / When
        savedParcel();

        // Then
        assertThat(versionOf(TRACKING_NUMBER)).isZero();
    }

    @Test
    @DisplayName("US-13 C1 : chaque changement de statut écrit incrémente la version (0 -> 1 -> 2)")
    void applyStatusThenFlush_incrementsVersionEachTime() {
        // Given
        Parcel parcel = savedParcel();

        // When
        parcel.applyStatus(ParcelStatus.IN_TRANSIT, CHANGED_AT);
        parcelRepository.flush();

        // Then
        assertThat(versionOf(TRACKING_NUMBER)).isEqualTo(1L);

        // When
        parcel.applyStatus(ParcelStatus.OUT_FOR_DELIVERY, CHANGED_AT.plusSeconds(60));
        parcelRepository.flush();

        // Then
        assertThat(versionOf(TRACKING_NUMBER)).isEqualTo(2L);
    }

    @Test
    @DisplayName("US-13 C1 : un flush sans modification n'incrémente pas la version")
    void flushWithoutChange_keepsVersion() {
        // Given
        savedParcel();

        // When
        parcelRepository.flush();

        // Then
        assertThat(versionOf(TRACKING_NUMBER)).isZero();
    }
}
