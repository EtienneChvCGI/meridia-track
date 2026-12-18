package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.meridiatrack.parcel.dto.TrackingEventResponse;

/**
 * US-04 : {@link ParcelService#getHistory} avec repositories mockés.
 */
@ExtendWith(MockitoExtension.class)
class ParcelServiceHistoryTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");
    private static final String TRACKING_NUMBER = "MT0000012345";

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
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("US-04 C1 / C2 : historique lu via la requête triée (occurredAt puis id), ordre et champs conservés, comment null conservé")
    void getHistory_existing_returnsEventsFromSortedQuery() {
        // Given
        Parcel parcel = ParcelServiceChangeStatusTest.parcelIn(ParcelStatus.IN_TRANSIT);
        when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER)).thenReturn(Optional.of(parcel));
        when(trackingEventRepository.findByParcelOrderByOccurredAtAscIdAsc(parcel)).thenReturn(List.of(
                new TrackingEvent(parcel, ParcelStatus.CREATED, NOW, "Colis créé"),
                new TrackingEvent(parcel, ParcelStatus.IN_TRANSIT, NOW, null)));

        // When
        List<TrackingEventResponse> history = parcelService.getHistory(TRACKING_NUMBER);

        // Then
        assertThat(history).containsExactly(
                new TrackingEventResponse(ParcelStatus.CREATED, NOW, "Colis créé"),
                new TrackingEventResponse(ParcelStatus.IN_TRANSIT, NOW, null));
        verify(trackingEventRepository).findByParcelOrderByOccurredAtAscIdAsc(parcel);
    }

    @Test
    @DisplayName("US-04 C4 : numéro inconnu -> ParcelNotFoundException (404), historique non lu")
    void getHistory_unknown_throwsNotFound() {
        // Given
        when(parcelRepository.findByTrackingNumber("MT9999999999")).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> parcelService.getHistory("MT9999999999"))
                .isInstanceOf(ParcelNotFoundException.class)
                .hasMessage("Colis introuvable : MT9999999999");
        verifyNoInteractions(trackingEventRepository);
    }
}
