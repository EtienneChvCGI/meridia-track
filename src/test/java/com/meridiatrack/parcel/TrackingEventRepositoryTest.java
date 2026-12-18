package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

/**
 * US-04 C2 : tri réel de l'historique en base H2 (occurredAt croissant, puis ordre d'enregistrement).
 */
@DataJpaTest
class TrackingEventRepositoryTest {

    private static final Instant T1 = Instant.parse("2026-12-18T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-18T11:00:00Z");
    private static final Instant T0 = Instant.parse("2026-12-18T09:00:00Z");

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private TrackingEventRepository trackingEventRepository;

    private Parcel saveParcel(String trackingNumber) {
        return parcelRepository.saveAndFlush(new Parcel(trackingNumber, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20), T0));
    }

    private TrackingEvent saveEvent(Parcel parcel, ParcelStatus status, Instant occurredAt, String comment) {
        return trackingEventRepository.saveAndFlush(new TrackingEvent(parcel, status, occurredAt, comment));
    }

    @Test
    @DisplayName("US-04 C2 : tri par occurredAt croissant, puis par ordre d'enregistrement (id) en cas d'égalité")
    void findByParcel_sortsByOccurredAtThenId() {
        // Given : enregistrements dans un ordre différent de l'ordre chronologique, avec des instants égaux
        Parcel parcel = saveParcel("MT0000000001");
        TrackingEvent late = saveEvent(parcel, ParcelStatus.OUT_FOR_DELIVERY, T2, "Tardif");
        TrackingEvent tieFirst = saveEvent(parcel, ParcelStatus.IN_TRANSIT, T1, "Égalité 1");
        TrackingEvent earliest = saveEvent(parcel, ParcelStatus.CREATED, T0, "Colis créé");
        TrackingEvent tieSecond = saveEvent(parcel, ParcelStatus.CANCELLED, T1, null);
        TrackingEvent tieThird = saveEvent(parcel, ParcelStatus.DELIVERED, T1, "Égalité 3");

        // When
        List<TrackingEvent> history = trackingEventRepository.findByParcelOrderByOccurredAtAscIdAsc(parcel);

        // Then
        assertThat(tieFirst.getId()).isLessThan(tieSecond.getId());
        assertThat(tieSecond.getId()).isLessThan(tieThird.getId());
        assertThat(history).extracting(TrackingEvent::getId)
                .containsExactly(earliest.getId(), tieFirst.getId(), tieSecond.getId(), tieThird.getId(),
                        late.getId());
        assertThat(history).extracting(TrackingEvent::getStatus, TrackingEvent::getOccurredAt,
                TrackingEvent::getComment)
                .containsExactly(
                        tuple(ParcelStatus.CREATED, T0, "Colis créé"),
                        tuple(ParcelStatus.IN_TRANSIT, T1, "Égalité 1"),
                        tuple(ParcelStatus.CANCELLED, T1, null),
                        tuple(ParcelStatus.DELIVERED, T1, "Égalité 3"),
                        tuple(ParcelStatus.OUT_FOR_DELIVERY, T2, "Tardif"));
    }

    @Test
    @DisplayName("US-04 C2 : seuls les événements du colis demandé sont renvoyés")
    void findByParcel_onlyEventsOfThatParcel() {
        // Given
        Parcel parcel = saveParcel("MT0000000001");
        Parcel other = saveParcel("MT0000000002");
        saveEvent(other, ParcelStatus.CREATED, T0, "Colis créé");
        saveEvent(parcel, ParcelStatus.CREATED, T1, "Colis créé");
        saveEvent(other, ParcelStatus.IN_TRANSIT, T1, null);

        // When
        List<TrackingEvent> history = trackingEventRepository.findByParcelOrderByOccurredAtAscIdAsc(parcel);

        // Then
        assertThat(history).singleElement().satisfies(event -> {
            assertThat(event.getParcel().getTrackingNumber()).isEqualTo("MT0000000001");
            assertThat(event.getOccurredAt()).isEqualTo(T1);
        });
    }
}
