package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.meridiatrack.FixedClockTestConfig;
import com.meridiatrack.parcel.dto.CreateParcelRequest;

/**
 * Tests de bout en bout (contrôleur + service + H2) avec l'horloge fixe du 18/12/2026 10:00 UTC
 * et le générateur de numéros de suivi réel.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockTestConfig.class)
class ParcelApiIntegrationTest {

    private static final String VALID_JSON = "{\"senderName\":\"Atelier Fictif SARL\","
            + "\"recipientName\":\"Jeanne Exemple\","
            + "\"deliveryAddress\":\"12 rue des Tests, 75000 Ville-Fictive\","
            + "\"weightKg\":2.5,\"expectedDeliveryDate\":\"%s\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ParcelService parcelService;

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

    private static String validJson(String expectedDeliveryDate) {
        return VALID_JSON.formatted(expectedDeliveryDate);
    }

    @Test
    @DisplayName("US-01 C1 / US-02 C1 : création -> 201, CREATED, createdAt de l'horloge, numéro au format, colis et événement en base")
    void create_valid_persistsParcelAndEvent() throws Exception {
        // When
        MvcResult result = mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(validJson("2026-12-20")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.createdAt").value("2026-12-18T10:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-12-18T10:00:00Z"))
                .andExpect(jsonPath("$.weightKg").value(2.5))
                .andExpect(jsonPath("$.expectedDeliveryDate").value("2026-12-20"))
                .andReturn();

        // Then
        String trackingNumber = JsonPath.read(result.getResponse().getContentAsString(), "$.trackingNumber");
        assertThat(trackingNumber).matches("^MT[0-9]{10}$");
        assertThat(result.getResponse().getHeader("Location")).isEqualTo("/api/parcels/" + trackingNumber);
        assertThat(parcelRepository.count()).isEqualTo(1);
        assertThat(parcelRepository.findByTrackingNumber(trackingNumber))
                .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(ParcelStatus.CREATED));
        assertThat(trackingEventRepository.findAll()).singleElement().satisfies(event -> {
            assertThat(event.getStatus()).isEqualTo(ParcelStatus.CREATED);
            assertThat(event.getOccurredAt()).isEqualTo(FixedClockTestConfig.FIXED_INSTANT);
            assertThat(event.getComment()).isEqualTo("Colis créé");
        });
    }

    @Test
    @DisplayName("US-01 C2 : poids invalide -> 400 weightKg, aucun colis en base")
    void create_invalidWeight_nothingPersisted() throws Exception {
        String json = validJson("2026-12-20").replace("\"weightKg\":2.5", "\"weightKg\":-1");

        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("weightKg"));

        assertThat(parcelRepository.count()).isZero();
        assertThat(trackingEventRepository.count()).isZero();
    }

    @Test
    @DisplayName("US-01 C3 : champ texte composé d'espaces -> 400 senderName, aucun colis en base")
    void create_blankSender_nothingPersisted() throws Exception {
        String json = validJson("2026-12-20").replace("Atelier Fictif SARL", "   ");

        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("senderName"));

        assertThat(parcelRepository.count()).isZero();
    }

    @Test
    @DisplayName("US-01 C4 : date de la veille (horloge fixe) -> 400 expectedDeliveryDate, aucun colis en base")
    void create_yesterday_returns400AndNothingPersisted() throws Exception {
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(validJson("2026-12-17")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("expectedDeliveryDate"));

        assertThat(parcelRepository.count()).isZero();
        assertThat(trackingEventRepository.count()).isZero();
    }

    @Test
    @DisplayName("US-01 C4 : date égale à la date du jour (horloge fixe) -> 201")
    void create_today_returns201() throws Exception {
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(validJson("2026-12-18")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expectedDeliveryDate").value("2026-12-18"));

        assertThat(parcelRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("US-01 C4 : date mal formée -> 400 expectedDeliveryDate, aucun colis en base")
    void create_malformedDate_returns400() throws Exception {
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(validJson("18/12/2026")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("expectedDeliveryDate"));

        assertThat(parcelRepository.count()).isZero();
    }

    @Test
    @DisplayName("US-01 C5 : status et trackingNumber envoyés sont ignorés (CREATED, numéro généré par le serveur)")
    void create_withStatusAndTrackingNumber_ignored() throws Exception {
        String json = validJson("2026-12-20").replace("{",
                "{\"status\":\"DELIVERED\",\"trackingNumber\":\"MT0000099999\",");

        MvcResult result = mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andReturn();

        String trackingNumber = JsonPath.read(result.getResponse().getContentAsString(), "$.trackingNumber");
        assertThat(trackingNumber).matches("^MT[0-9]{10}$");
        assertThat(parcelRepository.findByTrackingNumber(trackingNumber))
                .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(ParcelStatus.CREATED));
    }

    @Test
    @DisplayName("US-02 C2 : 1 000 colis créés successivement ont des numéros de suivi tous différents")
    void create_thousandParcels_allTrackingNumbersDistinct() {
        // Given
        CreateParcelRequest request = new CreateParcelRequest("Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20));

        // When
        Set<String> numbers = new HashSet<>();
        for (int i = 0; i < 1_000; i++) {
            numbers.add(parcelService.create(request).trackingNumber());
        }

        // Then
        assertThat(numbers).hasSize(1_000).allMatch(n -> n.matches("^MT[0-9]{10}$"));
        assertThat(parcelRepository.count()).isEqualTo(1_000);
    }

    @Test
    @DisplayName("US-03 C1 et C4 : consultation d'un colis créé -> 200, 9 champs exactement, sans id, updatedAt = createdAt")
    void get_createdParcel_returnsNineFields() throws Exception {
        // Given
        MvcResult created = mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(validJson("2026-12-20")))
                .andExpect(status().isCreated())
                .andReturn();
        String trackingNumber = JsonPath.read(created.getResponse().getContentAsString(), "$.trackingNumber");

        // When / Then
        mockMvc.perform(get("/api/parcels/" + trackingNumber))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value(trackingNumber))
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
    @DisplayName("US-03 C2 : numéro au bon format mais inconnu -> 404 « Colis introuvable : MT9999999999 »")
    void get_unknown_returns404() throws Exception {
        mockMvc.perform(get("/api/parcels/MT9999999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Colis introuvable : MT9999999999"));
    }

    @Test
    @DisplayName("US-03 C3 : numéro au format invalide ABC123 -> 400")
    void get_invalidFormat_returns400() throws Exception {
        mockMvc.perform(get("/api/parcels/ABC123"))
                .andExpect(status().isBadRequest())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("trackingNumber"));
    }
}
