package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * US-02 C2 : contrainte d'unicité du numéro de suivi en base (H2).
 */
@DataJpaTest
class ParcelRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    @Autowired
    private ParcelRepository parcelRepository;

    private static Parcel parcel(String trackingNumber, String recipientName) {
        return new Parcel(trackingNumber, "Atelier Fictif SARL", recipientName,
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20), NOW);
    }

    @Test
    @DisplayName("US-02 C2 : deux colis avec le même trackingNumber sont refusés par la base")
    void save_duplicateTrackingNumber_violatesUniqueConstraint() {
        // Given
        parcelRepository.saveAndFlush(parcel("MT0000012345", "Jeanne Exemple"));

        // When / Then
        assertThatThrownBy(() -> parcelRepository.saveAndFlush(parcel("MT0000012345", "Paul Fictif")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("US-02 C2 : des trackingNumber différents sont enregistrés, existsBy et findBy fonctionnent")
    void save_distinctTrackingNumbers_areStoredAndFound() {
        // Given
        parcelRepository.saveAndFlush(parcel("MT0000000001", "Jeanne Exemple"));
        parcelRepository.saveAndFlush(parcel("MT0000000002", "Paul Fictif"));

        // When / Then
        assertThat(parcelRepository.count()).isEqualTo(2);
        assertThat(parcelRepository.existsByTrackingNumber("MT0000000001")).isTrue();
        assertThat(parcelRepository.existsByTrackingNumber("MT0000000003")).isFalse();
        assertThat(parcelRepository.findByTrackingNumber("MT0000000002"))
                .hasValueSatisfying(p -> assertThat(p.getRecipientName()).isEqualTo("Paul Fictif"));
    }
}
