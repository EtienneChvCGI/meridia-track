package com.meridiatrack.parcel;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.meridiatrack.parcel.dto.ParcelResponse;
import com.meridiatrack.parcel.dto.TrackingEventResponse;

/**
 * US-04, US-05 et US-06 côté HTTP : PATCH /api/parcels/{trackingNumber}/status et
 * GET /api/parcels/{trackingNumber}/history, service mocké.
 */
@WebMvcTest(ParcelController.class)
class ParcelControllerStatusTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");
    private static final Instant CREATED_AT = Instant.parse("2026-12-17T08:00:00Z");
    private static final String TRACKING_NUMBER = "MT0000012345";
    private static final String STATUS_URL = "/api/parcels/" + TRACKING_NUMBER + "/status";
    private static final String HISTORY_URL = "/api/parcels/" + TRACKING_NUMBER + "/history";
    private static final String COMMENT = "Pris en charge au dépôt fictif";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParcelService parcelService;

    private static ParcelResponse responseWith(ParcelStatus status) {
        return new ParcelResponse(TRACKING_NUMBER, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.50"), LocalDate.of(2026, 12, 20),
                status, CREATED_AT, NOW);
    }

    static String statusBody(String status, String comment) {
        StringBuilder json = new StringBuilder("{\"status\":\"").append(status).append('"');
        if (comment != null) {
            json.append(",\"comment\":\"").append(comment).append('"');
        }
        return json.append('}').toString();
    }

    /** Corps invalides : libellé, JSON, champ attendu en erreur. */
    static Stream<Arguments> invalidBodies() {
        return Stream.of(
                Arguments.of("status absent", "{\"comment\":\"Commentaire fictif\"}", "status"),
                Arguments.of("corps vide {}", "{}", "status"),
                Arguments.of("status null", "{\"status\":null}", "status"),
                Arguments.of("status hors liste", "{\"status\":\"LOST\"}", "status"),
                Arguments.of("status chaîne vide", "{\"status\":\"\"}", "status"),
                Arguments.of("comment de 256 caractères", statusBody("IN_TRANSIT", "x".repeat(256)), "comment"));
    }

    @Nested
    @DisplayName("PATCH /api/parcels/{trackingNumber}/status (US-05, US-06)")
    class ChangeStatus {

        @Test
        @DisplayName("US-05 C3 : {status: IN_TRANSIT, comment} -> 200, colis IN_TRANSIT, updatedAt de l'horloge")
        void patch_valid_returns200() throws Exception {
            // Given
            when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, COMMENT))
                    .thenReturn(responseWith(ParcelStatus.IN_TRANSIT));

            // When / Then
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON)
                    .content(statusBody("IN_TRANSIT", COMMENT)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value(TRACKING_NUMBER))
                    .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
                    .andExpect(jsonPath("$.createdAt").value("2026-12-17T08:00:00Z"))
                    .andExpect(jsonPath("$.updatedAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$.id").doesNotExist());
            verify(parcelService).changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, COMMENT);
        }

        @Test
        @DisplayName("US-05 C3 : comment absent -> 200, service appelé avec comment null")
        void patch_withoutComment_returns200WithNullComment() throws Exception {
            // Given
            when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, null))
                    .thenReturn(responseWith(ParcelStatus.IN_TRANSIT));

            // When / Then
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON)
                    .content(statusBody("IN_TRANSIT", null)))
                    .andExpect(status().isOk());
            verify(parcelService).changeStatus(eq(TRACKING_NUMBER), eq(ParcelStatus.IN_TRANSIT), isNull());
        }

        @Test
        @DisplayName("US-05 C4 : comment de 255 caractères exactement -> accepté (200)")
        void patch_commentAt255_returns200() throws Exception {
            // Given
            String comment = "x".repeat(255);
            when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, comment))
                    .thenReturn(responseWith(ParcelStatus.IN_TRANSIT));

            // When / Then
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON)
                    .content(statusBody("IN_TRANSIT", comment)))
                    .andExpect(status().isOk());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.meridiatrack.parcel.ParcelControllerStatusTest#invalidBodies")
        @DisplayName("US-05 C4 : corps invalide -> 400 avec le champ en erreur, service non appelé (colis inchangé)")
        void patch_invalidBody_returns400AndServiceNotCalled(String label, String json, String field)
                throws Exception {
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.path").value(STATUS_URL))
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem(field)));

            verify(parcelService, never()).changeStatus(anyString(), any(), any());
        }

        @Test
        @DisplayName("US-05 C4 : JSON illisible -> 400, service non appelé")
        void patch_unreadableJson_returns400() throws Exception {
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON).content("{\"status\":"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400));

            verify(parcelService, never()).changeStatus(anyString(), any(), any());
        }

        @Test
        @DisplayName("US-05 C5 : numéro inconnu -> 404 « Colis introuvable : MT9999999999 »")
        void patch_unknown_returns404() throws Exception {
            // Given
            when(parcelService.changeStatus("MT9999999999", ParcelStatus.IN_TRANSIT, null))
                    .thenThrow(new ParcelNotFoundException("MT9999999999"));

            // When / Then
            mockMvc.perform(patch("/api/parcels/MT9999999999/status").contentType(MediaType.APPLICATION_JSON)
                    .content(statusBody("IN_TRANSIT", null)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Colis introuvable : MT9999999999"));
        }

        @ParameterizedTest(name = "trackingNumber = {0}")
        @ValueSource(strings = { "ABC123", "MT123", "MT00000123456", "mt0000012345", "MT000001234A" })
        @DisplayName("US-05 C6 : numéro mal formé (corps valide) -> 400 trackingNumber, service non appelé")
        void patch_invalidTrackingNumber_returns400(String trackingNumber) throws Exception {
            mockMvc.perform(patch("/api/parcels/" + trackingNumber + "/status")
                    .contentType(MediaType.APPLICATION_JSON).content(statusBody("IN_TRANSIT", null)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("trackingNumber")));

            verify(parcelService, never()).changeStatus(anyString(), any(), any());
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("com.meridiatrack.parcel.ParcelControllerStatusTest#invalidBodies")
        @DisplayName("Ordre des contrôles : numéro mal formé ET corps invalide -> 400 (seul le code est vérifié), service non appelé")
        void patch_invalidTrackingNumberAndInvalidBody_returns400(String label, String json, String field)
                throws Exception {
            mockMvc.perform(patch("/api/parcels/ABC123/status").contentType(MediaType.APPLICATION_JSON)
                    .content(json))
                    .andExpect(status().isBadRequest());

            verify(parcelService, never()).changeStatus(anyString(), any(), any());
        }

        @Test
        @DisplayName("Ordre des contrôles : numéro inconnu ET corps invalide -> 400 (corps contrôlé avant l'existence)")
        void patch_unknownTrackingNumberAndInvalidBody_returns400() throws Exception {
            mockMvc.perform(patch("/api/parcels/MT9999999999/status").contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"LOST\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("status")));

            verify(parcelService, never()).changeStatus(anyString(), any(), any());
        }

        @Test
        @DisplayName("US-06 C1 : transition interdite -> 409 « Transition interdite : CREATED -> DELIVERED »")
        void patch_forbiddenTransition_returns409WithExactMessage() throws Exception {
            // Given
            when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.DELIVERED, null))
                    .thenThrow(new ForbiddenStatusTransitionException(ParcelStatus.CREATED, ParcelStatus.DELIVERED));

            // When / Then
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON)
                    .content(statusBody("DELIVERED", null)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.error").value("Conflict"))
                    .andExpect(jsonPath("$.message").value("Transition interdite : CREATED -> DELIVERED"))
                    .andExpect(jsonPath("$.path").value(STATUS_URL))
                    .andExpect(jsonPath("$.fieldErrors").isEmpty());
        }

        @Test
        @DisplayName("US-06 C3 : même statut -> 409 « Transition interdite : IN_TRANSIT -> IN_TRANSIT »")
        void patch_sameStatus_returns409() throws Exception {
            // Given
            when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.IN_TRANSIT, null)).thenThrow(
                    new ForbiddenStatusTransitionException(ParcelStatus.IN_TRANSIT, ParcelStatus.IN_TRANSIT));

            // When / Then
            mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON)
                    .content(statusBody("IN_TRANSIT", null)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Transition interdite : IN_TRANSIT -> IN_TRANSIT"));
        }
    }

    @Nested
    @DisplayName("GET /api/parcels/{trackingNumber}/history (US-04)")
    class History {

        @Test
        @DisplayName("US-04 C1 / C2 : 200, liste [{status, occurredAt, comment}] dans l'ordre du service, comment null présent")
        void history_existing_returns200WithEvents() throws Exception {
            // Given
            when(parcelService.getHistory(TRACKING_NUMBER)).thenReturn(List.of(
                    new TrackingEventResponse(ParcelStatus.CREATED, NOW, "Colis créé"),
                    new TrackingEventResponse(ParcelStatus.IN_TRANSIT, NOW, null)));

            // When / Then
            mockMvc.perform(get(HISTORY_URL))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].status").value("CREATED"))
                    .andExpect(jsonPath("$[0].occurredAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$[0].comment").value("Colis créé"))
                    .andExpect(jsonPath("$[0].keys()", containsInAnyOrder("status", "occurredAt", "comment")))
                    .andExpect(jsonPath("$[1].status").value("IN_TRANSIT"))
                    .andExpect(jsonPath("$[1]", hasKey("comment")))
                    .andExpect(jsonPath("$[1].comment").value(nullValue()));
        }

        @Test
        @DisplayName("US-04 C4 : numéro inconnu -> 404 « Colis introuvable : MT9999999999 »")
        void history_unknown_returns404() throws Exception {
            // Given
            when(parcelService.getHistory("MT9999999999")).thenThrow(new ParcelNotFoundException("MT9999999999"));

            // When / Then
            mockMvc.perform(get("/api/parcels/MT9999999999/history"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Colis introuvable : MT9999999999"));
        }

        @ParameterizedTest(name = "trackingNumber = {0}")
        @ValueSource(strings = { "ABC123", "MT123", "MT00000123456", "mt0000012345", "MT000001234A" })
        @DisplayName("US-04 C5 : numéro mal formé -> 400 trackingNumber, service non appelé")
        void history_invalidTrackingNumber_returns400(String trackingNumber) throws Exception {
            mockMvc.perform(get("/api/parcels/" + trackingNumber + "/history"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("trackingNumber")));

            verify(parcelService, never()).getHistory(anyString());
        }
    }
}
