package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.meridiatrack.FixedClockTestConfig;

/**
 * US-02 C4, US-04, US-05 et US-06 de bout en bout (contrôleur + service + H2), horloge fixe
 * {@link FixedClockTestConfig#FIXED_INSTANT} (18/12/2026 10:00 UTC).
 * <p>
 * Les colis placés directement dans un statut donné sont enregistrés avec un instant antérieur (PAST) :
 * un changement accepté fait passer {@code updatedAt} à l'instant de l'horloge, un refus le laisse à PAST.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockTestConfig.class)
class ParcelStatusIntegrationTest {

    private static final Instant NOW = FixedClockTestConfig.FIXED_INSTANT;
    private static final Instant PAST = Instant.parse("2026-12-17T08:00:00Z");
    private static final String SEEDED_NUMBER = "MT0000012345";
    private static final String UNKNOWN_NUMBER = "MT9999999999";

    private static final String CREATE_JSON = "{\"senderName\":\"Atelier Fictif SARL\","
            + "\"recipientName\":\"Jeanne Exemple\","
            + "\"deliveryAddress\":\"12 rue des Tests, 75000 Ville-Fictive\","
            + "\"weightKg\":2.5,\"expectedDeliveryDate\":\"2026-12-20\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private TrackingEventRepository trackingEventRepository;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        trackingEventRepository.deleteAll();
        parcelRepository.deleteAll();
    }

    // ----- utilitaires -----

    /** Crée un colis via l'API (événement CREATED « Colis créé » à NOW) et renvoie son numéro. */
    private String createParcelViaApi() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(CREATE_JSON))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.trackingNumber");
    }

    /** Enregistre directement un colis fictif dans le statut demandé, avec createdAt = updatedAt = PAST. */
    private Parcel seedParcel(ParcelStatus status) {
        Parcel parcel = new Parcel(SEEDED_NUMBER, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20), PAST);
        if (status != ParcelStatus.CREATED) {
            parcel.applyStatus(status, PAST);
        }
        Parcel saved = parcelRepository.save(parcel);
        trackingEventRepository.save(new TrackingEvent(saved, status, PAST, "Événement initial fictif"));
        return saved;
    }

    private ResultActions patchStatus(String trackingNumber, String json) throws Exception {
        return mockMvc.perform(patch("/api/parcels/" + trackingNumber + "/status")
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String body(ParcelStatus status, String comment) {
        return ParcelControllerStatusTest.statusBody(status.name(), comment);
    }

    private Parcel reload(String trackingNumber) {
        return parcelRepository.findByTrackingNumber(trackingNumber).orElseThrow();
    }

    private long eventCount(String trackingNumber) {
        return trackingEventRepository.findByParcelOrderByOccurredAtAscIdAsc(reload(trackingNumber)).size();
    }

    /** Vérifie en base que le colis amorcé est inchangé : statut, updatedAt et nombre d'événements. */
    private void assertSeededParcelUnchanged(ParcelStatus expectedStatus) {
        Parcel parcel = reload(SEEDED_NUMBER);
        assertThat(parcel.getStatus()).isEqualTo(expectedStatus);
        assertThat(parcel.getUpdatedAt()).isEqualTo(PAST);
        assertThat(eventCount(SEEDED_NUMBER)).isEqualTo(1);
        assertThat(trackingEventRepository.count()).isEqualTo(1);
    }

    // ----- US-05 -----

    @Nested
    @DisplayName("US-05 : modifier le statut d'un colis")
    class ChangeStatus {

        @Test
        @DisplayName("US-05 C3 : CREATED -> IN_TRANSIT -> 200, updatedAt = horloge, createdAt inchangé, événement ajouté en base")
        void patch_createdToInTransit_updatesParcelAndAddsEvent() throws Exception {
            // Given
            seedParcel(ParcelStatus.CREATED);

            // When / Then
            patchStatus(SEEDED_NUMBER, body(ParcelStatus.IN_TRANSIT, "Pris en charge au dépôt fictif"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(SEEDED_NUMBER))
                    .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
                    .andExpect(jsonPath("$.createdAt").value("2026-12-17T08:00:00Z"))
                    .andExpect(jsonPath("$.updatedAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$.id").doesNotExist());

            Parcel parcel = reload(SEEDED_NUMBER);
            assertThat(parcel.getStatus()).isEqualTo(ParcelStatus.IN_TRANSIT);
            assertThat(parcel.getUpdatedAt()).isEqualTo(NOW);
            assertThat(parcel.getCreatedAt()).isEqualTo(PAST);
            List<TrackingEvent> events = trackingEventRepository.findByParcelOrderByOccurredAtAscIdAsc(parcel);
            assertThat(events).hasSize(2);
            TrackingEvent added = events.get(1);
            assertThat(added.getStatus()).isEqualTo(ParcelStatus.IN_TRANSIT);
            assertThat(added.getOccurredAt()).isEqualTo(NOW);
            assertThat(added.getComment()).isEqualTo("Pris en charge au dépôt fictif");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.meridiatrack.parcel.ParcelControllerStatusTest#invalidBodies")
        @DisplayName("US-05 C4 : corps invalide -> 400, colis inchangé en base (statut, updatedAt, événements)")
        void patch_invalidBody_returns400AndParcelUnchanged(String label, String json, String field)
                throws Exception {
            // Given
            seedParcel(ParcelStatus.CREATED);

            // When / Then
            patchStatus(SEEDED_NUMBER, json)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field",
                            hasItem(field)));

            assertSeededParcelUnchanged(ParcelStatus.CREATED);
        }

        @Test
        @DisplayName("US-05 C5 : numéro inconnu -> 404 « Colis introuvable : MT9999999999 », aucun événement en base")
        void patch_unknown_returns404() throws Exception {
            // Given
            seedParcel(ParcelStatus.CREATED);

            // When / Then
            patchStatus(UNKNOWN_NUMBER, body(ParcelStatus.IN_TRANSIT, null))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Colis introuvable : MT9999999999"));

            assertSeededParcelUnchanged(ParcelStatus.CREATED);
        }

        @Test
        @DisplayName("US-05 C6 : numéro ABC123 -> 400 trackingNumber")
        void patch_malformedTrackingNumber_returns400() throws Exception {
            patchStatus("ABC123", body(ParcelStatus.IN_TRANSIT, null))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("trackingNumber")));

            assertThat(trackingEventRepository.count()).isZero();
        }

        @Test
        @DisplayName("Ordre des contrôles : numéro inconnu ET corps invalide -> 400 (et non 404)")
        void patch_unknownNumberAndInvalidBody_returns400() throws Exception {
            patchStatus(UNKNOWN_NUMBER, "{\"status\":\"LOST\"}")
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Ordre des contrôles : colis terminal ET corps invalide -> 400 (et non 409), colis inchangé")
        void patch_terminalParcelAndInvalidBody_returns400() throws Exception {
            // Given
            seedParcel(ParcelStatus.DELIVERED);

            // When / Then
            patchStatus(SEEDED_NUMBER, "{}").andExpect(status().isBadRequest());
            assertSeededParcelUnchanged(ParcelStatus.DELIVERED);
        }

        @Test
        @DisplayName("Ordre des contrôles : numéro mal formé ET corps invalide -> 400 (seul le code est vérifié)")
        void patch_malformedNumberAndInvalidBody_returns400() throws Exception {
            patchStatus("ABC123", "{\"status\":\"LOST\"}").andExpect(status().isBadRequest());
        }
    }

    // ----- US-06 -----

    @Nested
    @DisplayName("US-06 : refuser les transitions interdites")
    class ForbiddenTransitions {

        @Test
        @DisplayName("US-06 C1 : CREATED -> DELIVERED -> 409 message exact, statut CREATED, updatedAt et événements inchangés")
        void patch_createdToDelivered_returns409AndNoSideEffect() throws Exception {
            // Given
            seedParcel(ParcelStatus.CREATED);

            // When / Then
            patchStatus(SEEDED_NUMBER, body(ParcelStatus.DELIVERED, "Livré (fictif)"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message").value("Transition interdite : CREATED -> DELIVERED"));

            assertSeededParcelUnchanged(ParcelStatus.CREATED);
            mockMvc.perform(get("/api/parcels/" + SEEDED_NUMBER))
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.updatedAt").value("2026-12-17T08:00:00Z"));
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
        @DisplayName("US-06 C2 : statut terminal -> autre statut -> 409 message exact, colis inchangé en base")
        void patch_fromTerminal_returns409AndNoSideEffect(ParcelStatus terminal, ParcelStatus target)
                throws Exception {
            // Given
            seedParcel(terminal);

            // When / Then
            patchStatus(SEEDED_NUMBER, body(target, null))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Transition interdite : " + terminal + " -> " + target));

            assertSeededParcelUnchanged(terminal);
        }

        @ParameterizedTest(name = "{0} -> {0}")
        @EnumSource(ParcelStatus.class)
        @DisplayName("US-06 C3 : même statut -> 409 message exact, aucun événement ajouté, colis inchangé")
        void patch_sameStatus_returns409AndNoEvent(ParcelStatus status) throws Exception {
            // Given
            seedParcel(status);

            // When / Then
            patchStatus(SEEDED_NUMBER, body(status, "Commentaire fictif"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Transition interdite : " + status + " -> " + status));

            assertSeededParcelUnchanged(status);
        }
    }

    // ----- US-04 -----

    @Nested
    @DisplayName("US-04 : consulter l'historique de suivi")
    class History {

        @Test
        @DisplayName("US-04 C1 : colis tout juste créé -> 200, exactement un événement CREATED, occurredAt = horloge, « Colis créé »")
        void history_newParcel_returnsSingleCreatedEvent() throws Exception {
            // Given
            String trackingNumber = createParcelViaApi();

            // When / Then
            mockMvc.perform(get("/api/parcels/" + trackingNumber + "/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].status").value("CREATED"))
                    .andExpect(jsonPath("$[0].occurredAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$[0].comment").value("Colis créé"));
        }

        @Test
        @DisplayName("US-04 C2 : un événement par changement accepté, occurredAt égaux (horloge fixe) triés par ordre d'enregistrement, comment null si absent")
        void history_severalChanges_oneEventEachSortedWithTies() throws Exception {
            // Given
            String trackingNumber = createParcelViaApi();
            patchStatus(trackingNumber, body(ParcelStatus.IN_TRANSIT, "Pris en charge au dépôt fictif"))
                    .andExpect(status().isOk());
            patchStatus(trackingNumber, body(ParcelStatus.OUT_FOR_DELIVERY, null)).andExpect(status().isOk());
            patchStatus(trackingNumber, body(ParcelStatus.DELIVERY_FAILED, "Destinataire absent (fictif)"))
                    .andExpect(status().isOk());
            patchStatus(trackingNumber, body(ParcelStatus.OUT_FOR_DELIVERY, "Seconde présentation"))
                    .andExpect(status().isOk());
            patchStatus(trackingNumber, body(ParcelStatus.DELIVERED, null)).andExpect(status().isOk());

            // When / Then
            mockMvc.perform(get("/api/parcels/" + trackingNumber + "/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(6))
                    .andExpect(jsonPath("$[*].status").value(contains("CREATED",
                            "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERY_FAILED", "OUT_FOR_DELIVERY", "DELIVERED")))
                    .andExpect(jsonPath("$[*].occurredAt").value(
                            everyItem(is("2026-12-18T10:00:00Z"))))
                    .andExpect(jsonPath("$[0].comment").value("Colis créé"))
                    .andExpect(jsonPath("$[1].comment").value("Pris en charge au dépôt fictif"))
                    .andExpect(jsonPath("$[2]", hasKey("comment")))
                    .andExpect(jsonPath("$[2].comment").value(nullValue()))
                    .andExpect(jsonPath("$[3].comment").value("Destinataire absent (fictif)"))
                    .andExpect(jsonPath("$[4].comment").value("Seconde présentation"))
                    .andExpect(jsonPath("$[5]", hasKey("comment")))
                    .andExpect(jsonPath("$[5].comment").value(nullValue()));
        }

        @Test
        @DisplayName("US-04 C2 : tri par occurredAt croissant entre un événement antérieur et un événement à l'instant de l'horloge")
        void history_seededPastEventThenChange_sortedByOccurredAt() throws Exception {
            // Given
            seedParcel(ParcelStatus.CREATED);
            patchStatus(SEEDED_NUMBER, body(ParcelStatus.CANCELLED, null)).andExpect(status().isOk());

            // When / Then
            mockMvc.perform(get("/api/parcels/" + SEEDED_NUMBER + "/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].occurredAt").value("2026-12-17T08:00:00Z"))
                    .andExpect(jsonPath("$[1].status").value("CANCELLED"))
                    .andExpect(jsonPath("$[1].occurredAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$[1].comment").value(nullValue()));
        }

        @Test
        @DisplayName("US-04 C3 : après des refus 400, 404 et 409, aucun événement ajouté à l'historique")
        void history_afterRefusals_noEventAdded() throws Exception {
            // Given
            String trackingNumber = createParcelViaApi();

            // When : refus 400 (corps), 400 (numéro mal formé), 404 et 409
            patchStatus(trackingNumber, "{\"status\":\"LOST\"}").andExpect(status().isBadRequest());
            patchStatus(trackingNumber, body(ParcelStatus.IN_TRANSIT, "x".repeat(256)))
                    .andExpect(status().isBadRequest());
            patchStatus("ABC123", body(ParcelStatus.IN_TRANSIT, null)).andExpect(status().isBadRequest());
            patchStatus(UNKNOWN_NUMBER, body(ParcelStatus.IN_TRANSIT, null)).andExpect(status().isNotFound());
            patchStatus(trackingNumber, body(ParcelStatus.DELIVERED, null)).andExpect(status().isConflict());
            patchStatus(trackingNumber, body(ParcelStatus.CREATED, null)).andExpect(status().isConflict());

            // Then
            mockMvc.perform(get("/api/parcels/" + trackingNumber + "/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].status").value("CREATED"));
            assertThat(trackingEventRepository.count()).isEqualTo(1);
            assertThat(parcelRepository.count()).isEqualTo(1);
        }

        @Test
        @DisplayName("US-04 C4 : numéro inconnu -> 404 « Colis introuvable : MT9999999999 »")
        void history_unknown_returns404() throws Exception {
            mockMvc.perform(get("/api/parcels/" + UNKNOWN_NUMBER + "/history"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Colis introuvable : MT9999999999"));
        }

        @Test
        @DisplayName("US-04 C5 : numéro ABC123 -> 400 trackingNumber")
        void history_malformedTrackingNumber_returns400() throws Exception {
            mockMvc.perform(get("/api/parcels/ABC123/history"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("trackingNumber")));
        }
    }

    // ----- US-02 C4 -----

    @Nested
    @DisplayName("US-02 C4 : numéro de suivi immuable")
    class ImmutableTrackingNumber {

        @Test
        @DisplayName("US-02 C4 : trackingNumber identique après consultation et après changements de statut, utilisable dans toutes les URL")
        void trackingNumber_unchangedAfterGetAndStatusChange() throws Exception {
            // Given
            String trackingNumber = createParcelViaApi();
            Long technicalId = reload(trackingNumber).getId();

            // When / Then : consultation
            mockMvc.perform(get("/api/parcels/" + trackingNumber))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(trackingNumber));

            // When / Then : changements de statut
            patchStatus(trackingNumber, body(ParcelStatus.IN_TRANSIT, null))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(trackingNumber));
            patchStatus(trackingNumber, body(ParcelStatus.OUT_FOR_DELIVERY, null))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(trackingNumber));

            // Then : même numéro en consultation, en historique et en base
            mockMvc.perform(get("/api/parcels/" + trackingNumber))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(trackingNumber))
                    .andExpect(jsonPath("$.status").value("OUT_FOR_DELIVERY"));
            mockMvc.perform(get("/api/parcels/" + trackingNumber + "/history"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(3));
            assertThat(parcelRepository.count()).isEqualTo(1);
            Parcel parcel = reload(trackingNumber);
            assertThat(parcel.getId()).isEqualTo(technicalId);
            assertThat(parcel.getTrackingNumber()).isEqualTo(trackingNumber);
        }

        @Test
        @DisplayName("US-02 C4 : trackingNumber inchangé après une transition refusée (409)")
        void trackingNumber_unchangedAfterRefusedChange() throws Exception {
            // Given
            String trackingNumber = createParcelViaApi();

            // When
            patchStatus(trackingNumber, body(ParcelStatus.DELIVERED, null)).andExpect(status().isConflict());

            // Then
            mockMvc.perform(get("/api/parcels/" + trackingNumber))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(trackingNumber));
            assertThat(reload(trackingNumber).getTrackingNumber()).isEqualTo(trackingNumber);
        }
    }
}
