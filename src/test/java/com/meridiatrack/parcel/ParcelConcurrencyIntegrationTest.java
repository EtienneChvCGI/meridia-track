package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.tuple;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.meridiatrack.FixedClockTestConfig;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.TrackingEventResponse;

/**
 * US-13 (T3) : modification concurrente simulée de façon déterministe, sans threads, avec H2.
 * <p>
 * Une transaction externe charge le colis (version 0) dans son contexte de persistance. Une transaction
 * {@code REQUIRES_NEW} accepte un premier changement de statut et le valide (version 1). Le second changement,
 * traité dans la transaction externe, repose sur l'instance périmée : il doit être refusé.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockTestConfig.class)
class ParcelConcurrencyIntegrationTest {

    @Autowired
    private ParcelService parcelService;

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private TrackingEventRepository trackingEventRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private MockMvc mockMvc;

    private TransactionTemplate outerTransaction;
    private TransactionTemplate newTransaction;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        trackingEventRepository.deleteAll();
        parcelRepository.deleteAll();
    }

    @BeforeEach
    void setUpTransactions() {
        outerTransaction = new TransactionTemplate(transactionManager);
        newTransaction = new TransactionTemplate(transactionManager);
        newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    private String createParcel() {
        return parcelService.create(new CreateParcelRequest("Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20)))
                .trackingNumber();
    }

    /**
     * Rejoue deux mises à jour fondées sur la même version : la première (IN_TRANSIT) est validée dans une
     * transaction indépendante, la seconde (CANCELLED) est traitée avec l'instance chargée avant la première.
     *
     * @return l'exception levée par la transaction externe
     */
    private Throwable replayConcurrentUpdates(String trackingNumber) {
        return catchThrowable(() -> outerTransaction.executeWithoutResult(outer -> {
            // Lecture initiale : le colis (version 0) entre dans le contexte de persistance externe
            assertThat(parcelRepository.findByTrackingNumber(trackingNumber)).isPresent();

            // Première mise à jour, validée de façon indépendante (version 0 -> 1)
            newTransaction.executeWithoutResult(inner ->
                    parcelService.changeStatus(trackingNumber, ParcelStatus.IN_TRANSIT, "Première mise à jour"));

            // Seconde mise à jour, fondée sur la version 0 périmée
            parcelService.changeStatus(trackingNumber, ParcelStatus.CANCELLED, "Seconde mise à jour");
        }));
    }

    @Test
    @DisplayName("US-13 C2 : seconde mise à jour sur la même version -> 409 au message exact, statut de la première mise à jour")
    void concurrentUpdates_secondIsRejected_statusIsFromFirst() {
        // Given
        String trackingNumber = createParcel();

        // When
        Throwable thrown = replayConcurrentUpdates(trackingNumber);

        // Then
        assertThat(thrown).isInstanceOf(ParcelConcurrentUpdateException.class)
                .hasMessage("Modification concurrente du colis " + trackingNumber + ", veuillez réessayer");
        assertThat(parcelService.getByTrackingNumber(trackingNumber).status()).isEqualTo(ParcelStatus.IN_TRANSIT);
    }

    @Test
    @DisplayName("US-13 C3 : après le refus 409, l'historique ne contient que CREATED puis IN_TRANSIT (aucun événement de la requête refusée)")
    void concurrentUpdates_rejectedRequestAddsNoTrackingEvent() {
        // Given
        String trackingNumber = createParcel();

        // When
        Throwable thrown = replayConcurrentUpdates(trackingNumber);

        // Then
        assertThat(thrown).isInstanceOf(ParcelConcurrentUpdateException.class);
        assertThat(parcelService.getHistory(trackingNumber))
                .extracting(TrackingEventResponse::status, TrackingEventResponse::comment)
                .containsExactly(
                        tuple(ParcelStatus.CREATED, "Colis créé"),
                        tuple(ParcelStatus.IN_TRANSIT, "Première mise à jour"));
        assertThat(trackingEventRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("US-13 C4 : changements successifs sans concurrence -> tous acceptés, historique complet")
    void successiveUpdatesWithoutConcurrency_areAllAccepted() {
        // Given
        String trackingNumber = createParcel();

        // When
        parcelService.changeStatus(trackingNumber, ParcelStatus.IN_TRANSIT, null);
        parcelService.changeStatus(trackingNumber, ParcelStatus.OUT_FOR_DELIVERY, null);
        parcelService.changeStatus(trackingNumber, ParcelStatus.DELIVERED, "Remis en main propre");

        // Then
        assertThat(parcelService.getByTrackingNumber(trackingNumber).status()).isEqualTo(ParcelStatus.DELIVERED);
        assertThat(parcelService.getHistory(trackingNumber)).extracting(TrackingEventResponse::status)
                .containsExactly(ParcelStatus.CREATED, ParcelStatus.IN_TRANSIT, ParcelStatus.OUT_FOR_DELIVERY,
                        ParcelStatus.DELIVERED);
    }

    @Test
    @DisplayName("US-13 C1 : après un changement de statut, GET /api/parcels/{tn} garde exactement ses 9 champs, sans version")
    void afterStatusChange_responseKeepsNineFieldsWithoutVersion() throws Exception {
        // Given
        String trackingNumber = createParcel();
        parcelService.changeStatus(trackingNumber, ParcelStatus.IN_TRANSIT, null);

        // When / Then
        mockMvc.perform(get("/api/parcels/" + trackingNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keys()", containsInAnyOrder("trackingNumber", "senderName", "recipientName",
                        "deliveryAddress", "weightKg", "expectedDeliveryDate", "status", "createdAt", "updatedAt")))
                .andExpect(jsonPath("$.version").doesNotExist());
    }
}
