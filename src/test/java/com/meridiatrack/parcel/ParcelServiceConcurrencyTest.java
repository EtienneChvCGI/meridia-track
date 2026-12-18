package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import com.meridiatrack.common.BusinessRuleViolationException;
import com.meridiatrack.common.ClockConfig;
import com.meridiatrack.parcel.dto.ParcelResponse;

/**
 * US-13 (T1) : traduction d'un conflit de version en {@link ParcelConcurrentUpdateException} dans
 * {@link ParcelService#changeStatus}, repositories mockés, horloge fixe dans le fuseau applicatif.
 */
@ExtendWith(MockitoExtension.class)
class ParcelServiceConcurrencyTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");
    private static final Instant CREATED_AT = Instant.parse("2026-12-17T08:00:00Z");
    private static final String TRACKING_NUMBER = "MT0000054321";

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
                Clock.fixed(NOW, ClockConfig.APPLICATION_ZONE));
    }

    private static Parcel createdParcel() {
        return new Parcel(TRACKING_NUMBER, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20),
                CREATED_AT);
    }

    @Test
    @DisplayName("US-13 C2 : conflit de version au flush -> ParcelConcurrentUpdateException (409) au message exact")
    void changeStatus_versionConflictOnFlush_throwsConcurrentUpdateWithExactMessage() {
        // Given
        when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER)).thenReturn(Optional.of(createdParcel()));
        doThrow(new ObjectOptimisticLockingFailureException(Parcel.class, 1L)).when(parcelRepository).flush();

        // When
        ParcelConcurrentUpdateException ex = catchThrowableOfType(ParcelConcurrentUpdateException.class,
                () -> parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, "Commentaire fictif"));

        // Then
        assertThat(ex).isNotNull().isInstanceOf(BusinessRuleViolationException.class);
        assertThat(ex.getMessage())
                .isEqualTo("Modification concurrente du colis MT0000054321, veuillez réessayer");
        assertThat(ex.getTrackingNumber()).isEqualTo(TRACKING_NUMBER);
    }

    @Test
    @DisplayName("US-13 C3 : conflit de version au flush -> aucun événement de suivi enregistré")
    void changeStatus_versionConflictOnFlush_savesNoTrackingEvent() {
        // Given
        when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER)).thenReturn(Optional.of(createdParcel()));
        doThrow(new ObjectOptimisticLockingFailureException(Parcel.class, 1L)).when(parcelRepository).flush();

        // When
        catchThrowableOfType(ParcelConcurrentUpdateException.class,
                () -> parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.CANCELLED, null));

        // Then
        verify(parcelRepository).flush();
        verify(trackingEventRepository, never()).save(any());
    }

    @Test
    @DisplayName("US-13 C1 / C3 : sans conflit -> save, puis flush (contrôle de version), puis événement de suivi")
    void changeStatus_noConflict_flushesBeforeSavingTrackingEvent() {
        // Given
        Parcel parcel = createdParcel();
        when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER)).thenReturn(Optional.of(parcel));

        // When
        ParcelResponse response = parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, null);

        // Then
        InOrder order = inOrder(parcelRepository, trackingEventRepository);
        order.verify(parcelRepository).save(parcel);
        order.verify(parcelRepository).flush();
        ArgumentCaptor<TrackingEvent> event = ArgumentCaptor.forClass(TrackingEvent.class);
        order.verify(trackingEventRepository).save(event.capture());
        assertThat(event.getValue().getStatus()).isEqualTo(ParcelStatus.IN_TRANSIT);
        assertThat(response.status()).isEqualTo(ParcelStatus.IN_TRANSIT);
    }

    @Test
    @DisplayName("US-13 C4 : transition interdite -> 409 de transition, ni écriture ni flush (comportement US-06 inchangé)")
    void changeStatus_forbiddenTransition_neverFlushes() {
        // Given
        when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER)).thenReturn(Optional.of(createdParcel()));

        // When
        ForbiddenStatusTransitionException ex = catchThrowableOfType(ForbiddenStatusTransitionException.class,
                () -> parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.DELIVERED, null));

        // Then
        assertThat(ex).isNotNull();
        assertThat(ex.getMessage()).isEqualTo("Transition interdite : CREATED -> DELIVERED");
        verify(parcelRepository, never()).save(any());
        verify(parcelRepository, never()).flush();
        verify(trackingEventRepository, never()).save(any());
    }
}
