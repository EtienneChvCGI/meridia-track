package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.meridiatrack.common.InvalidFieldException;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;

/**
 * Décision du 2026-12-18 (c) : la « date du jour » est celle de Paris.
 * Le 18/12/2026 à 23 h 30 UTC, il est déjà 00 h 30 le 19/12 à Paris.
 */
@ExtendWith(MockitoExtension.class)
class ParcelServiceParisZoneTest {

    private static final Clock PARIS_AFTER_MIDNIGHT =
            Clock.fixed(Instant.parse("2026-12-18T23:30:00Z"), ZoneId.of("Europe/Paris"));

    @Mock
    private ParcelRepository parcelRepository;

    @Mock
    private TrackingEventRepository trackingEventRepository;

    @Mock
    private TrackingNumberGenerator trackingNumberGenerator;

    private ParcelService parcelService;

    @BeforeEach
    void setUp() {
        parcelService = new ParcelService(parcelRepository, trackingEventRepository, trackingNumberGenerator,
                PARIS_AFTER_MIDNIGHT);
    }

    private static CreateParcelRequest requestFor(LocalDate expectedDeliveryDate) {
        return new CreateParcelRequest("Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), expectedDeliveryDate);
    }

    @Test
    @DisplayName("Décision (c) : 2026-12-18 refusée (veille à Paris) -> InvalidFieldException sur expectedDeliveryDate")
    void create_dateYesterdayInParis_throwsInvalidField() {
        // Given
        CreateParcelRequest request = requestFor(LocalDate.of(2026, 12, 18));

        // When / Then
        assertThatThrownBy(() -> parcelService.create(request))
                .isInstanceOfSatisfying(InvalidFieldException.class,
                        ex -> assertThat(ex.getField()).isEqualTo("expectedDeliveryDate"));
        verify(parcelRepository, never()).save(any());
        verifyNoInteractions(trackingEventRepository, trackingNumberGenerator);
    }

    @Test
    @DisplayName("Décision (c) : 2026-12-19 acceptée (date du jour à Paris)")
    void create_dateTodayInParis_accepted() {
        // Given
        when(trackingNumberGenerator.generate()).thenReturn("MT0000012345");
        when(parcelRepository.existsByTrackingNumber("MT0000012345")).thenReturn(false);

        // When
        ParcelResponse response = parcelService.create(requestFor(LocalDate.of(2026, 12, 19)));

        // Then
        assertThat(response.expectedDeliveryDate()).isEqualTo(LocalDate.of(2026, 12, 19));
        verify(parcelRepository).save(any(Parcel.class));
        verify(trackingEventRepository).save(any(TrackingEvent.class));
    }
}
