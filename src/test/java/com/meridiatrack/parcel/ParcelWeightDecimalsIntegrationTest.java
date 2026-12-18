package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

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

/**
 * Décision du 2026-12-18 (a) : la borne maximale du poids et son nombre de décimales produisent des messages distincts.
 * Test de bout en bout (contrôleur + service + H2) pour vérifier aussi la valeur renvoyée.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockTestConfig.class)
class ParcelWeightDecimalsIntegrationTest {

    private static final String MAX_WEIGHT_MESSAGE = "Le poids ne doit pas dépasser 30 kg";
    private static final String MAX_DECIMALS_MESSAGE = "Le poids doit comporter au plus 2 décimales";

    private static final String JSON_TEMPLATE = "{\"senderName\":\"Atelier Fictif SARL\","
            + "\"recipientName\":\"Jeanne Exemple\","
            + "\"deliveryAddress\":\"12 rue des Tests, 75000 Ville-Fictive\","
            + "\"weightKg\":%s,\"expectedDeliveryDate\":\"2026-12-20\"}";

    private static final String WEIGHT_ERRORS = "$.fieldErrors[?(@.field == 'weightKg')].message";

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

    private MvcResult postWeight(String rawWeight, int expectedStatus) throws Exception {
        return mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(JSON_TEMPLATE.formatted(rawWeight)))
                .andExpect(status().is(expectedStatus))
                .andReturn();
    }

    @Test
    @DisplayName("Décision (a) : 120 -> 400, une seule erreur weightKg « Le poids ne doit pas dépasser 30 kg »")
    void create_weight120_onlyMaxWeightError() throws Exception {
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(JSON_TEMPLATE.formatted("120")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(WEIGHT_ERRORS, containsInAnyOrder(MAX_WEIGHT_MESSAGE)))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1));
        assertThat(parcelRepository.count()).isZero();
    }

    @Test
    @DisplayName("Décision (a) : 2.555 -> 400, une seule erreur weightKg « Le poids doit comporter au plus 2 décimales »")
    void create_weightThreeDecimals_onlyMaxDecimalsError() throws Exception {
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(JSON_TEMPLATE.formatted("2.555")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(WEIGHT_ERRORS, containsInAnyOrder(MAX_DECIMALS_MESSAGE)))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1));
        assertThat(parcelRepository.count()).isZero();
    }

    @Test
    @DisplayName("Décision (a) : 30.001 -> 400, deux erreurs weightKg (borne maximale et décimales)")
    void create_weightAboveMaxWithThreeDecimals_twoErrors() throws Exception {
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON)
                .content(JSON_TEMPLATE.formatted("30.001")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(WEIGHT_ERRORS, containsInAnyOrder(MAX_WEIGHT_MESSAGE, MAX_DECIMALS_MESSAGE)))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
        assertThat(parcelRepository.count()).isZero();
    }

    @Test
    @DisplayName("Décision (a) : 2.500 -> 201, aucune erreur, weightKg renvoyé à 2.50")
    void create_weightWithTrailingZeros_acceptedAndNormalizedToTwoDecimals() throws Exception {
        // When
        MvcResult result = postWeight("2.500", 201);

        // Then
        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("\"weightKg\":2.50").doesNotContain("fieldErrors");
        String trackingNumber = JsonPath.read(body, "$.trackingNumber");
        assertThat(parcelRepository.findByTrackingNumber(trackingNumber))
                .hasValueSatisfying(p -> assertThat(p.getWeightKg()).isEqualTo(new BigDecimal("2.50")));
    }

    @Test
    @DisplayName("Décision (a) : 30.00 -> 201, aucune erreur")
    void create_weight30WithTwoDecimals_accepted() throws Exception {
        MvcResult result = postWeight("30.00", 201);

        String body = result.getResponse().getContentAsString();
        assertThat(body).contains("\"weightKg\":30.00").doesNotContain("fieldErrors");
        assertThat(parcelRepository.count()).isEqualTo(1);
    }
}
