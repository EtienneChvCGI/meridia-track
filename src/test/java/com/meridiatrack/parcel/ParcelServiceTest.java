package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.meridiatrack.common.InvalidFieldException;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;

@ExtendWith(MockitoExtension.class)
class ParcelServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 18);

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

    private static CreateParcelRequest requestFor(LocalDate expectedDeliveryDate) {
        return new CreateParcelRequest("Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), expectedDeliveryDate);
    }

    @Nested
    @DisplayName("US-01 : création d'un colis")
    class Create {

        @Test
        @DisplayName("US-01 C1 : colis enregistré au statut CREATED, createdAt issu de l'horloge injectée")
        void create_validRequest_savesParcelWithCreatedStatusAndClockInstant() {
            // Given
            when(trackingNumberGenerator.generate()).thenReturn("MT0000012345");
            when(parcelRepository.existsByTrackingNumber("MT0000012345")).thenReturn(false);

            // When
            ParcelResponse response = parcelService.create(requestFor(LocalDate.of(2026, 12, 20)));

            // Then
            ArgumentCaptor<Parcel> parcelCaptor = ArgumentCaptor.forClass(Parcel.class);
            verify(parcelRepository).save(parcelCaptor.capture());
            Parcel saved = parcelCaptor.getValue();
            assertThat(saved.getStatus()).isEqualTo(ParcelStatus.CREATED);
            assertThat(saved.getTrackingNumber()).isEqualTo("MT0000012345");
            assertThat(saved.getSenderName()).isEqualTo("Atelier Fictif SARL");
            assertThat(saved.getRecipientName()).isEqualTo("Jeanne Exemple");
            assertThat(saved.getDeliveryAddress()).isEqualTo("12 rue des Tests, 75000 Ville-Fictive");
            assertThat(saved.getWeightKg()).isEqualByComparingTo("2.5");
            assertThat(saved.getExpectedDeliveryDate()).isEqualTo(LocalDate.of(2026, 12, 20));
            assertThat(saved.getCreatedAt()).isEqualTo(NOW);
            assertThat(saved.getUpdatedAt()).isEqualTo(NOW);

            assertThat(response.status()).isEqualTo(ParcelStatus.CREATED);
            assertThat(response.trackingNumber()).isEqualTo("MT0000012345");
            assertThat(response.createdAt()).isEqualTo(NOW);
            assertThat(response.updatedAt()).isEqualTo(response.createdAt());
        }

        @Test
        @DisplayName("US-01 C1 : l'événement de suivi CREATED « Colis créé » est enregistré à l'instant de l'horloge")
        void create_validRequest_savesCreatedTrackingEvent() {
            // Given
            when(trackingNumberGenerator.generate()).thenReturn("MT0000012345");
            when(parcelRepository.existsByTrackingNumber("MT0000012345")).thenReturn(false);

            // When
            parcelService.create(requestFor(LocalDate.of(2026, 12, 20)));

            // Then
            ArgumentCaptor<TrackingEvent> eventCaptor = ArgumentCaptor.forClass(TrackingEvent.class);
            verify(trackingEventRepository).save(eventCaptor.capture());
            TrackingEvent event = eventCaptor.getValue();
            assertThat(event.getStatus()).isEqualTo(ParcelStatus.CREATED);
            assertThat(event.getOccurredAt()).isEqualTo(NOW);
            assertThat(event.getComment()).isEqualTo("Colis créé");
            assertThat(event.getParcel().getTrackingNumber()).isEqualTo("MT0000012345");
        }

        @Test
        @DisplayName("US-01 C4 : date de livraison égale à la date du jour acceptée")
        void create_expectedDeliveryDateToday_isAccepted() {
            // Given
            when(trackingNumberGenerator.generate()).thenReturn("MT0000012345");
            when(parcelRepository.existsByTrackingNumber("MT0000012345")).thenReturn(false);

            // When
            ParcelResponse response = parcelService.create(requestFor(TODAY));

            // Then
            assertThat(response.expectedDeliveryDate()).isEqualTo(TODAY);
            verify(parcelRepository).save(any(Parcel.class));
        }

        @Test
        @DisplayName("US-01 C4 : date de livraison à la veille refusée (champ expectedDeliveryDate), aucun enregistrement")
        void create_expectedDeliveryDateYesterday_throwsInvalidFieldAndSavesNothing() {
            // Given
            CreateParcelRequest request = requestFor(TODAY.minusDays(1));

            // When / Then
            assertThatThrownBy(() -> parcelService.create(request))
                    .isInstanceOf(InvalidFieldException.class)
                    .satisfies(ex -> assertThat(((InvalidFieldException) ex).getField())
                            .isEqualTo("expectedDeliveryDate"));
            verify(parcelRepository, never()).save(any());
            verifyNoInteractions(trackingEventRepository, trackingNumberGenerator);
        }

        @Test
        @DisplayName("US-01 C4 : la date du jour est celle du fuseau de l'horloge injectée")
        void create_dateComparedInClockZone() {
            // Given : 23 h 30 UTC le 18/12 = 00 h 30 le 19/12 à Paris
            parcelService = new ParcelService(parcelRepository, trackingEventRepository, trackingNumberGenerator,
                    Clock.fixed(Instant.parse("2026-12-18T23:30:00Z"), ZoneId.of("Europe/Paris")));

            // When / Then
            assertThatThrownBy(() -> parcelService.create(requestFor(LocalDate.of(2026, 12, 18))))
                    .isInstanceOf(InvalidFieldException.class);
            verify(parcelRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("US-02 : attribution du numéro de suivi")
    class TrackingNumberAllocation {

        @Test
        @DisplayName("US-02 C3 : en cas de collision, un nouveau numéro est généré et le numéro libre est retenu")
        void create_collisions_retriesUntilFreeNumber() {
            // Given
            when(trackingNumberGenerator.generate()).thenReturn("MT0000000001", "MT0000000002", "MT0000000003");
            when(parcelRepository.existsByTrackingNumber("MT0000000001")).thenReturn(true);
            when(parcelRepository.existsByTrackingNumber("MT0000000002")).thenReturn(true);
            when(parcelRepository.existsByTrackingNumber("MT0000000003")).thenReturn(false);

            // When
            ParcelResponse response = parcelService.create(requestFor(TODAY));

            // Then
            assertThat(response.trackingNumber()).isEqualTo("MT0000000003");
            ArgumentCaptor<Parcel> parcelCaptor = ArgumentCaptor.forClass(Parcel.class);
            verify(parcelRepository).save(parcelCaptor.capture());
            assertThat(parcelCaptor.getValue().getTrackingNumber()).isEqualTo("MT0000000003");
            verify(trackingNumberGenerator, times(3)).generate();
        }

        @Test
        @DisplayName("US-02 C3 : 4 collisions puis numéro libre à la 5e tentative, colis enregistré")
        void create_fourCollisions_succeedsOnFifthAttempt() {
            // Given
            when(trackingNumberGenerator.generate()).thenReturn("MT0000000001", "MT0000000002", "MT0000000003",
                    "MT0000000004", "MT0000000005");
            when(parcelRepository.existsByTrackingNumber(anyString())).thenReturn(true, true, true, true, false);

            // When
            ParcelResponse response = parcelService.create(requestFor(TODAY));

            // Then
            assertThat(response.trackingNumber()).isEqualTo("MT0000000005");
            verify(trackingNumberGenerator, times(5)).generate();
            verify(parcelRepository).save(any(Parcel.class));
        }

        @Test
        @DisplayName("US-02 C5 : 5 collisions successives, exception explicite (500) et aucun colis enregistré")
        void create_fiveCollisions_throwsAndSavesNothing() {
            // Given
            when(trackingNumberGenerator.generate()).thenReturn("MT0000000001", "MT0000000002", "MT0000000003",
                    "MT0000000004", "MT0000000005", "MT0000000006");
            when(parcelRepository.existsByTrackingNumber(anyString())).thenReturn(true);

            // When / Then
            assertThatThrownBy(() -> parcelService.create(requestFor(TODAY)))
                    .isInstanceOf(TrackingNumberGenerationException.class)
                    .hasMessage("Impossible de générer un numéro de suivi unique après 5 tentatives");
            verify(trackingNumberGenerator, times(5)).generate();
            verify(parcelRepository, times(5)).existsByTrackingNumber(anyString());
            verify(parcelRepository, never()).save(any());
            verifyNoInteractions(trackingEventRepository);
        }
    }

    @Nested
    @DisplayName("US-03 : consultation d'un colis")
    class GetByTrackingNumber {

        @Test
        @DisplayName("US-03 C1 : colis existant renvoyé avec ses 9 champs, updatedAt égal à createdAt")
        void getByTrackingNumber_existing_returnsResponse() {
            // Given
            Parcel parcel = new Parcel("MT0000012345", "Atelier Fictif SARL", "Jeanne Exemple",
                    "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20), NOW);
            when(parcelRepository.findByTrackingNumber("MT0000012345")).thenReturn(Optional.of(parcel));

            // When
            ParcelResponse response = parcelService.getByTrackingNumber("MT0000012345");

            // Then
            assertThat(response.trackingNumber()).isEqualTo("MT0000012345");
            assertThat(response.senderName()).isEqualTo("Atelier Fictif SARL");
            assertThat(response.recipientName()).isEqualTo("Jeanne Exemple");
            assertThat(response.deliveryAddress()).isEqualTo("12 rue des Tests, 75000 Ville-Fictive");
            assertThat(response.weightKg()).isEqualByComparingTo("2.5");
            assertThat(response.expectedDeliveryDate()).isEqualTo(LocalDate.of(2026, 12, 20));
            assertThat(response.status()).isEqualTo(ParcelStatus.CREATED);
            assertThat(response.createdAt()).isEqualTo(NOW);
            assertThat(response.updatedAt()).isEqualTo(response.createdAt());
        }

        @Test
        @DisplayName("US-03 C2 : numéro inconnu, ParcelNotFoundException « Colis introuvable : MT9999999999 »")
        void getByTrackingNumber_unknown_throwsNotFound() {
            // Given
            when(parcelRepository.findByTrackingNumber("MT9999999999")).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> parcelService.getByTrackingNumber("MT9999999999"))
                    .isInstanceOf(ParcelNotFoundException.class)
                    .hasMessage("Colis introuvable : MT9999999999");
        }
    }
}
