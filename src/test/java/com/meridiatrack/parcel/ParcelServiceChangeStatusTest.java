package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import com.meridiatrack.common.BusinessRuleViolationException;
import com.meridiatrack.parcel.dto.ParcelResponse;

/**
 * US-05 et US-06 : {@link ParcelService#changeStatus} avec repositories mockés et horloge fixe.
 * Le colis est créé la veille (CREATED_AT) pour qu'une mise à jour de {@code updatedAt} soit observable.
 */
@ExtendWith(MockitoExtension.class)
class ParcelServiceChangeStatusTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");
    private static final Instant CREATED_AT = Instant.parse("2026-12-17T08:00:00Z");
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

    /** Colis fictif placé dans le statut demandé, avec createdAt = updatedAt = CREATED_AT. */
    static Parcel parcelIn(ParcelStatus status) {
        Parcel parcel = new Parcel(TRACKING_NUMBER, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20),
                CREATED_AT);
        if (status != ParcelStatus.CREATED) {
            parcel.applyStatus(status, CREATED_AT);
        }
        return parcel;
    }

    private Parcel givenExistingParcel(ParcelStatus status) {
        Parcel parcel = parcelIn(status);
        when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER)).thenReturn(Optional.of(parcel));
        return parcel;
    }

    /** Vérifie qu'un refus n'a eu aucun effet : colis inchangé, aucun enregistrement, aucun événement. */
    private void assertNoSideEffect(Parcel parcel, ParcelStatus expectedStatus) {
        assertThat(parcel.getStatus()).isEqualTo(expectedStatus);
        assertThat(parcel.getUpdatedAt()).isEqualTo(CREATED_AT);
        assertThat(parcel.getTrackingNumber()).isEqualTo(TRACKING_NUMBER);
        verify(parcelRepository, never()).save(any());
        verifyNoInteractions(trackingEventRepository);
    }

    @Nested
    @DisplayName("US-05 : changement de statut accepté")
    class Accepted {

        @Test
        @DisplayName("US-05 C3 : CREATED -> IN_TRANSIT, statut mis à jour, updatedAt = horloge, événement ajouté")
        void changeStatus_createdToInTransit_updatesParcelAndAddsEvent() {
            // Given
            Parcel parcel = givenExistingParcel(ParcelStatus.CREATED);

            // When
            ParcelResponse response = parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT,
                    "Pris en charge au dépôt fictif");

            // Then : réponse
            assertThat(response.status()).isEqualTo(ParcelStatus.IN_TRANSIT);
            assertThat(response.updatedAt()).isEqualTo(NOW);
            assertThat(response.createdAt()).isEqualTo(CREATED_AT);
            assertThat(response.trackingNumber()).isEqualTo(TRACKING_NUMBER);

            // Then : colis enregistré, puis événement enregistré
            InOrder order = inOrder(parcelRepository, trackingEventRepository);
            order.verify(parcelRepository).findByTrackingNumber(TRACKING_NUMBER);
            order.verify(parcelRepository).save(parcel);
            ArgumentCaptor<TrackingEvent> eventCaptor = ArgumentCaptor.forClass(TrackingEvent.class);
            order.verify(trackingEventRepository).save(eventCaptor.capture());
            assertThat(parcel.getStatus()).isEqualTo(ParcelStatus.IN_TRANSIT);
            assertThat(parcel.getUpdatedAt()).isEqualTo(NOW);
            assertThat(parcel.getCreatedAt()).isEqualTo(CREATED_AT);

            TrackingEvent event = eventCaptor.getValue();
            assertThat(event.getParcel()).isSameAs(parcel);
            assertThat(event.getStatus()).isEqualTo(ParcelStatus.IN_TRANSIT);
            assertThat(event.getOccurredAt()).isEqualTo(NOW);
            assertThat(event.getComment()).isEqualTo("Pris en charge au dépôt fictif");
        }

        @Test
        @DisplayName("US-04 C2 : comment absent -> événement enregistré avec comment null")
        void changeStatus_withoutComment_eventCommentIsNull() {
            // Given
            givenExistingParcel(ParcelStatus.CREATED);

            // When
            parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, null);

            // Then
            ArgumentCaptor<TrackingEvent> eventCaptor = ArgumentCaptor.forClass(TrackingEvent.class);
            verify(trackingEventRepository).save(eventCaptor.capture());
            assertThat(eventCaptor.getValue().getComment()).isNull();
            assertThat(eventCaptor.getValue().getOccurredAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("US-05 C3 / US-04 C2 : updatedAt et occurredAt identiques, instant de l'horloge tronqué à la microseconde")
        void changeStatus_clockWithNanos_updatedAtEqualsOccurredAtTruncatedToMicros() {
            // Given
            parcelService = new ParcelService(parcelRepository, trackingEventRepository, trackingNumberGenerator,
                    Clock.fixed(Instant.parse("2026-12-18T10:00:00.123456789Z"), ZoneOffset.UTC));
            givenExistingParcel(ParcelStatus.CREATED);

            // When
            ParcelResponse response = parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.CANCELLED, null);

            // Then
            ArgumentCaptor<TrackingEvent> eventCaptor = ArgumentCaptor.forClass(TrackingEvent.class);
            verify(trackingEventRepository).save(eventCaptor.capture());
            Instant expected = Instant.parse("2026-12-18T10:00:00.123456Z");
            assertThat(response.updatedAt()).isEqualTo(expected);
            assertThat(eventCaptor.getValue().getOccurredAt()).isEqualTo(expected);
        }
    }

    @Nested
    @DisplayName("US-05 C5 : colis introuvable")
    class NotFound {

        @Test
        @DisplayName("US-05 C5 : numéro inconnu -> ParcelNotFoundException (404), aucun enregistrement ni événement")
        void changeStatus_unknown_throwsNotFoundAndSavesNothing() {
            // Given
            when(parcelRepository.findByTrackingNumber("MT9999999999")).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> parcelService.changeStatus("MT9999999999", ParcelStatus.IN_TRANSIT, null))
                    .isInstanceOf(ParcelNotFoundException.class)
                    .hasMessage("Colis introuvable : MT9999999999");
            verify(parcelRepository, never()).save(any());
            verifyNoInteractions(trackingEventRepository);
        }
    }

    @Nested
    @DisplayName("US-06 : transitions interdites")
    class Forbidden {

        @Test
        @DisplayName("US-06 C1 : CREATED -> DELIVERED -> exception 409 « Transition interdite : CREATED -> DELIVERED », colis inchangé")
        void changeStatus_createdToDelivered_throwsAndHasNoSideEffect() {
            // Given
            Parcel parcel = givenExistingParcel(ParcelStatus.CREATED);

            // When
            ForbiddenStatusTransitionException ex = catchThrowableOfType(ForbiddenStatusTransitionException.class,
                    () -> parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.DELIVERED, "Livré (fictif)"));

            // Then
            assertThat(ex).isNotNull()
                    .isInstanceOf(BusinessRuleViolationException.class)
                    .hasMessage("Transition interdite : CREATED -> DELIVERED");
            assertThat(ex.getCurrentStatus()).isEqualTo(ParcelStatus.CREATED);
            assertThat(ex.getRequestedStatus()).isEqualTo(ParcelStatus.DELIVERED);
            assertNoSideEffect(parcel, ParcelStatus.CREATED);
        }

        static Stream<Arguments> terminalToOtherStatus() {
            List<Arguments> args = new ArrayList<>();
            for (ParcelStatus terminal : List.of(ParcelStatus.DELIVERED, ParcelStatus.RETURNED,
                    ParcelStatus.CANCELLED)) {
                for (ParcelStatus target : ParcelStatus.values()) {
                    if (target != terminal) {
                        args.add(Arguments.of(terminal, target));
                    }
                }
            }
            return args.stream();
        }

        @ParameterizedTest(name = "{0} -> {1}")
        @MethodSource("terminalToOtherStatus")
        @DisplayName("US-06 C2 : depuis un statut terminal, tout autre statut -> 409 avec le message exact, colis inchangé")
        void changeStatus_fromTerminal_throwsAndHasNoSideEffect(ParcelStatus terminal, ParcelStatus target) {
            // Given
            Parcel parcel = givenExistingParcel(terminal);

            // When / Then
            assertThatThrownBy(() -> parcelService.changeStatus(TRACKING_NUMBER, target, null))
                    .isInstanceOf(ForbiddenStatusTransitionException.class)
                    .hasMessage("Transition interdite : " + terminal + " -> " + target);
            assertNoSideEffect(parcel, terminal);
        }

        @ParameterizedTest(name = "{0} -> {0}")
        @EnumSource(ParcelStatus.class)
        @DisplayName("US-06 C3 : même statut -> 409 avec le message exact, aucun événement ajouté")
        void changeStatus_sameStatus_throwsAndHasNoSideEffect(ParcelStatus status) {
            // Given
            Parcel parcel = givenExistingParcel(status);

            // When / Then
            assertThatThrownBy(() -> parcelService.changeStatus(TRACKING_NUMBER, status, "Commentaire fictif"))
                    .isInstanceOf(ForbiddenStatusTransitionException.class)
                    .hasMessage("Transition interdite : " + status + " -> " + status);
            assertNoSideEffect(parcel, status);
        }
    }

    @Nested
    @DisplayName("US-06 C4 : les 49 couples (statut courant, statut demandé)")
    class AllCouples {

        static Stream<Arguments> allCouples() {
            List<Arguments> args = new ArrayList<>();
            for (ParcelStatus from : ParcelStatus.values()) {
                for (ParcelStatus to : ParcelStatus.values()) {
                    args.add(Arguments.of(from, to, ParcelStatusTest.isExpectedAllowed(from, to)));
                }
            }
            return args.stream();
        }

        @ParameterizedTest(name = "{0} -> {1} : acceptée = {2}")
        @MethodSource("allCouples")
        @DisplayName("US-06 C4 : chaque couple est accepté si et seulement s'il fait partie des 7 transitions de US-05")
        void changeStatus_eachCouple_acceptedOnlyIfAllowed(ParcelStatus from, ParcelStatus to, boolean allowed) {
            // Given
            Parcel parcel = givenExistingParcel(from);

            if (allowed) {
                // When
                ParcelResponse response = parcelService.changeStatus(TRACKING_NUMBER, to, null);

                // Then
                assertThat(response.status()).isEqualTo(to);
                assertThat(response.updatedAt()).isEqualTo(NOW);
                verify(parcelRepository).save(parcel);
                verify(trackingEventRepository).save(any(TrackingEvent.class));
            } else {
                // When / Then
                assertThatThrownBy(() -> parcelService.changeStatus(TRACKING_NUMBER, to, null))
                        .isInstanceOf(ForbiddenStatusTransitionException.class)
                        .isInstanceOf(BusinessRuleViolationException.class)
                        .hasMessage("Transition interdite : " + from + " -> " + to);
                assertNoSideEffect(parcel, from);
            }
        }

        @Test
        @DisplayName("US-06 C4 : sur les 49 couples, exactement 7 sont acceptés et 42 refusés")
        void changeStatus_allCouples_sevenAcceptedFortyTwoRefused() {
            // Given
            Set<String> accepted = new HashSet<>();
            int refused = 0;

            // When
            for (ParcelStatus from : ParcelStatus.values()) {
                for (ParcelStatus to : ParcelStatus.values()) {
                    Mockito.reset(parcelRepository, trackingEventRepository);
                    when(parcelRepository.findByTrackingNumber(TRACKING_NUMBER))
                            .thenReturn(Optional.of(parcelIn(from)));
                    try {
                        parcelService.changeStatus(TRACKING_NUMBER, to, null);
                        accepted.add(from + "->" + to);
                    } catch (ForbiddenStatusTransitionException ex) {
                        assertThat(ex).hasMessage("Transition interdite : " + from + " -> " + to);
                        refused++;
                    }
                }
            }

            // Then
            assertThat(accepted).hasSize(7).isEqualTo(ParcelStatusTest.EXPECTED_ALLOWED_TRANSITIONS);
            assertThat(refused).isEqualTo(42);
        }
    }
}
