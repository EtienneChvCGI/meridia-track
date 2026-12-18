package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.meridiatrack.common.InvalidFieldException;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;

@WebMvcTest(ParcelController.class)
class ParcelControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    /** Marqueur : le champ est absent du JSON. */
    private static final Object ABSENT = new Object();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParcelService parcelService;

    private static ParcelResponse sampleResponse() {
        return new ParcelResponse("MT0000012345", "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.50"), LocalDate.of(2026, 12, 20),
                ParcelStatus.CREATED, NOW, NOW);
    }

    /** Champs valides d'une requête de création (exemple fictif du critère US-01 C1). */
    private static Map<String, Object> validFields() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("senderName", "\"Atelier Fictif SARL\"");
        fields.put("recipientName", "\"Jeanne Exemple\"");
        fields.put("deliveryAddress", "\"12 rue des Tests, 75000 Ville-Fictive\"");
        fields.put("weightKg", "2.5");
        fields.put("expectedDeliveryDate", "\"2026-12-20\"");
        return fields;
    }

    /** Construit le JSON en remplaçant un champ par une valeur brute JSON (ou en le retirant si ABSENT). */
    private static String jsonWith(String field, Object rawJsonValue) {
        Map<String, Object> fields = validFields();
        if (rawJsonValue == ABSENT) {
            fields.remove(field);
        } else {
            fields.put(field, rawJsonValue);
        }
        return toJson(fields);
    }

    /** Sérialise des champs dont les valeurs sont déjà des valeurs brutes JSON. */
    private static String toJson(Map<String, Object> fields) {
        return fields.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\":" + e.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    private static String quoted(String value) {
        return "\"" + value + "\"";
    }

    @Nested
    @DisplayName("POST /api/parcels (US-01)")
    class Create {

        @Test
        @DisplayName("US-01 C1 : requête valide -> 201, Location et colis au statut CREATED")
        void create_validRequest_returns201() throws Exception {
            // Given
            when(parcelService.create(any(CreateParcelRequest.class))).thenReturn(sampleResponse());

            // When / Then
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("weightKg", "2.5")))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "/api/parcels/MT0000012345"))
                    .andExpect(jsonPath("$.trackingNumber").value("MT0000012345"))
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.createdAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$.senderName").value("Atelier Fictif SARL"));

            ArgumentCaptor<CreateParcelRequest> captor = ArgumentCaptor.forClass(CreateParcelRequest.class);
            verify(parcelService).create(captor.capture());
            CreateParcelRequest sent = captor.getValue();
            assertThat(sent.senderName()).isEqualTo("Atelier Fictif SARL");
            assertThat(sent.recipientName()).isEqualTo("Jeanne Exemple");
            assertThat(sent.deliveryAddress()).isEqualTo("12 rue des Tests, 75000 Ville-Fictive");
            assertThat(sent.weightKg()).isEqualByComparingTo("2.5");
            assertThat(sent.expectedDeliveryDate()).isEqualTo(LocalDate.of(2026, 12, 20));
        }

        @ParameterizedTest(name = "weightKg = {0}")
        @ValueSource(strings = { "0.01", "30", "30.00", "12.34" })
        @DisplayName("US-01 C1 : poids aux bornes autorisées accepté")
        void create_weightWithinBounds_returns201(String weight) throws Exception {
            when(parcelService.create(any(CreateParcelRequest.class))).thenReturn(sampleResponse());

            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("weightKg", weight)))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("US-01 C1 : noms de 100 caractères et adresse de 255 caractères acceptés")
        void create_textFieldsAtMaxLength_returns201() throws Exception {
            when(parcelService.create(any(CreateParcelRequest.class))).thenReturn(sampleResponse());
            Map<String, Object> fields = validFields();
            fields.put("senderName", quoted("A".repeat(100)));
            fields.put("recipientName", quoted("B".repeat(100)));
            fields.put("deliveryAddress", quoted("C".repeat(255)));
            String json = toJson(fields);

            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isCreated());
        }

        static Stream<Arguments> invalidWeights() {
            return Stream.of(
                    Arguments.of("absent", ABSENT),
                    Arguments.of("null", "null"),
                    Arguments.of("nul (0)", "0"),
                    Arguments.of("négatif", "-1.5"),
                    Arguments.of("supérieur à 30", "30.01"),
                    Arguments.of("très supérieur à 30", "120"),
                    Arguments.of("3 décimales", "2.555"),
                    Arguments.of("non numérique", "\"lourd\""));
        }

        @ParameterizedTest(name = "weightKg {0}")
        @MethodSource("invalidWeights")
        @DisplayName("US-01 C2 : poids invalide -> 400 avec weightKg en erreur, service non appelé")
        void create_invalidWeight_returns400(String label, Object rawValue) throws Exception {
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("weightKg", rawValue)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.path").value("/api/parcels"))
                    .andExpect(jsonPath("$.fieldErrors[*].field", everyItem(equalTo("weightKg"))))
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("weightKg")));

            verify(parcelService, never()).create(any());
        }

        static Stream<Arguments> invalidTextFields() {
            return Stream.of(
                    Arguments.of("senderName", ABSENT),
                    Arguments.of("senderName", "null"),
                    Arguments.of("senderName", quoted("")),
                    Arguments.of("senderName", quoted("   ")),
                    Arguments.of("senderName", quoted("A".repeat(101))),
                    Arguments.of("recipientName", ABSENT),
                    Arguments.of("recipientName", "null"),
                    Arguments.of("recipientName", quoted("")),
                    Arguments.of("recipientName", quoted("   ")),
                    Arguments.of("recipientName", quoted("B".repeat(101))),
                    Arguments.of("deliveryAddress", ABSENT),
                    Arguments.of("deliveryAddress", "null"),
                    Arguments.of("deliveryAddress", quoted("")),
                    Arguments.of("deliveryAddress", quoted("   ")),
                    Arguments.of("deliveryAddress", quoted("C".repeat(256))));
        }

        @ParameterizedTest(name = "[{index}] {0}")
        @MethodSource("invalidTextFields")
        @DisplayName("US-01 C3 : champ texte invalide -> 400 avec le nom du champ en erreur, service non appelé")
        void create_invalidTextField_returns400(String field, Object rawValue) throws Exception {
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith(field, rawValue)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field", contains(field)));

            verify(parcelService, never()).create(any());
        }

        @Test
        @DisplayName("US-01 C3 : plusieurs champs invalides -> tous signalés")
        void create_severalInvalidFields_allReported() throws Exception {
            String json = "{\"senderName\":\"\",\"recipientName\":\"Jeanne Exemple\",\"deliveryAddress\":\"  \","
                    + "\"weightKg\":2.5,\"expectedDeliveryDate\":\"2026-12-20\"}";

            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field",
                            containsInAnyOrder("senderName", "deliveryAddress")));

            verify(parcelService, never()).create(any());
        }

        static Stream<Arguments> invalidDates() {
            return Stream.of(
                    Arguments.of("absente", ABSENT),
                    Arguments.of("null", "null"),
                    Arguments.of("format JJ/MM/AAAA", quoted("20/12/2026")),
                    Arguments.of("format AAAA/MM/JJ", quoted("2026/12/20")),
                    Arguments.of("mois invalide", quoted("2026-13-01")),
                    Arguments.of("texte", quoted("demain")));
        }

        @ParameterizedTest(name = "expectedDeliveryDate {0}")
        @MethodSource("invalidDates")
        @DisplayName("US-01 C4 : date absente ou mal formée -> 400 avec expectedDeliveryDate en erreur")
        void create_invalidDate_returns400(String label, Object rawValue) throws Exception {
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("expectedDeliveryDate", rawValue)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[*].field", contains("expectedDeliveryDate")));

            verify(parcelService, never()).create(any());
        }

        @Test
        @DisplayName("US-01 C4 : date passée refusée par le service -> 400 avec expectedDeliveryDate en erreur")
        void create_pastDateRejectedByService_returns400() throws Exception {
            // Given
            when(parcelService.create(any(CreateParcelRequest.class))).thenThrow(new InvalidFieldException(
                    "expectedDeliveryDate", "La date de livraison prévue ne peut pas être antérieure à la date du jour"));

            // When / Then
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("expectedDeliveryDate", quoted("2026-12-17"))))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("expectedDeliveryDate"))
                    .andExpect(jsonPath("$.fieldErrors[0].message")
                            .value("La date de livraison prévue ne peut pas être antérieure à la date du jour"));
        }

        @Test
        @DisplayName("US-01 C5 : champs status et trackingNumber envoyés -> ignorés, création acceptée")
        void create_withStatusAndTrackingNumber_fieldsIgnored() throws Exception {
            // Given
            when(parcelService.create(any(CreateParcelRequest.class))).thenReturn(sampleResponse());
            Map<String, Object> fields = validFields();
            fields.put("status", quoted("DELIVERED"));
            fields.put("trackingNumber", quoted("MT0000099999"));
            String json = toJson(fields);

            // When / Then
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.trackingNumber").value("MT0000012345"));
            verify(parcelService).create(any(CreateParcelRequest.class));
        }

        @Test
        @DisplayName("US-02 C5 : échec de génération du numéro -> 500 avec un message explicite")
        void create_trackingNumberGenerationFails_returns500() throws Exception {
            // Given
            when(parcelService.create(any(CreateParcelRequest.class)))
                    .thenThrow(new TrackingNumberGenerationException(5));

            // When / Then
            mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("weightKg", "2.5")))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.status").value(500))
                    .andExpect(jsonPath("$.message")
                            .value("Impossible de générer un numéro de suivi unique après 5 tentatives"));
        }
    }

    @Nested
    @DisplayName("GET /api/parcels/{trackingNumber} (US-03)")
    class GetByTrackingNumber {

        @Test
        @DisplayName("US-03 C1 et C4 : colis existant -> 200 avec exactement les 9 champs, sans id, updatedAt = createdAt")
        void get_existing_returns200WithExactlyNineFields() throws Exception {
            // Given
            when(parcelService.getByTrackingNumber("MT0000012345")).thenReturn(sampleResponse());

            // When / Then
            mockMvc.perform(get("/api/parcels/MT0000012345"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.trackingNumber").value("MT0000012345"))
                    .andExpect(jsonPath("$.senderName").value("Atelier Fictif SARL"))
                    .andExpect(jsonPath("$.recipientName").value("Jeanne Exemple"))
                    .andExpect(jsonPath("$.deliveryAddress").value("12 rue des Tests, 75000 Ville-Fictive"))
                    .andExpect(jsonPath("$.weightKg").value(2.5))
                    .andExpect(jsonPath("$.expectedDeliveryDate").value("2026-12-20"))
                    .andExpect(jsonPath("$.status").value("CREATED"))
                    .andExpect(jsonPath("$.createdAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$.updatedAt").value("2026-12-18T10:00:00Z"))
                    .andExpect(jsonPath("$.id").doesNotExist())
                    .andExpect(jsonPath("$.keys()", containsInAnyOrder("trackingNumber", "senderName",
                            "recipientName", "deliveryAddress", "weightKg", "expectedDeliveryDate", "status",
                            "createdAt", "updatedAt")));
        }

        @Test
        @DisplayName("US-03 C2 : numéro inconnu -> 404 « Colis introuvable : MT9999999999 »")
        void get_unknown_returns404WithExactMessage() throws Exception {
            // Given
            when(parcelService.getByTrackingNumber("MT9999999999"))
                    .thenThrow(new ParcelNotFoundException("MT9999999999"));

            // When / Then
            mockMvc.perform(get("/api/parcels/MT9999999999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Colis introuvable : MT9999999999"))
                    .andExpect(jsonPath("$.path").value("/api/parcels/MT9999999999"));
        }

        @ParameterizedTest(name = "trackingNumber = {0}")
        @ValueSource(strings = { "ABC123", "MT123", "MT00000123456", "mt0000012345", "MTABCDEFGHIJ",
                "XX0000012345", "MT000001234A" })
        @DisplayName("US-03 C3 : format invalide -> 400 avec trackingNumber en erreur, service non appelé")
        void get_invalidFormat_returns400(String trackingNumber) throws Exception {
            mockMvc.perform(get("/api/parcels/" + trackingNumber))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.fieldErrors[*].field", hasItem("trackingNumber")));

            verify(parcelService, never()).getByTrackingNumber(anyString());
        }
    }
}
