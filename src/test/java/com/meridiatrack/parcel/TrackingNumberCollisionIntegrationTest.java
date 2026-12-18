package com.meridiatrack.parcel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.meridiatrack.FixedClockTestConfig;

/**
 * US-01 C5 et US-02 C3 / C5 de bout en bout : générateur de numéros mocké pour provoquer des collisions
 * avec un colis réellement présent en base H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockTestConfig.class)
class TrackingNumberCollisionIntegrationTest {

    private static final String EXISTING_NUMBER = "MT0000000001";

    private static final String VALID_JSON = "{\"senderName\":\"Atelier Fictif SARL\","
            + "\"recipientName\":\"Jeanne Exemple\","
            + "\"deliveryAddress\":\"12 rue des Tests, 75000 Ville-Fictive\","
            + "\"weightKg\":2.5,\"expectedDeliveryDate\":\"2026-12-20\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private TrackingEventRepository trackingEventRepository;

    @MockitoBean
    private TrackingNumberGenerator trackingNumberGenerator;

    @BeforeEach
    void insertExistingParcel() {
        cleanDatabase();
        parcelRepository.save(new Parcel(EXISTING_NUMBER, "Expéditeur Fictif", "Paul Fictif",
                "1 avenue de l'Exemple, 69000 Ville-Test", new BigDecimal("1.20"), LocalDate.of(2026, 12, 22),
                FixedClockTestConfig.FIXED_INSTANT));
    }

    @AfterEach
    void cleanDatabase() {
        trackingEventRepository.deleteAll();
        parcelRepository.deleteAll();
    }

    @Test
    @DisplayName("US-01 C5 : status et trackingNumber du corps ignorés, numéro fourni par le générateur du serveur")
    void create_clientTrackingNumberAndStatus_ignored() throws Exception {
        // Given
        when(trackingNumberGenerator.generate()).thenReturn("MT0000012345");
        String json = VALID_JSON.replace("{", "{\"status\":\"DELIVERED\",\"trackingNumber\":\"MT0000099999\",");

        // When / Then
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber").value("MT0000012345"))
                .andExpect(jsonPath("$.status").value("CREATED"));

        assertThat(parcelRepository.existsByTrackingNumber("MT0000099999")).isFalse();
        assertThat(parcelRepository.findByTrackingNumber("MT0000012345"))
                .hasValueSatisfying(p -> assertThat(p.getStatus()).isEqualTo(ParcelStatus.CREATED));
    }

    @Test
    @DisplayName("US-02 C3 : collision avec un numéro existant en base, le numéro libre suivant est retenu")
    void create_collisionWithExistingParcel_usesNextFreeNumber() throws Exception {
        // Given
        when(trackingNumberGenerator.generate()).thenReturn(EXISTING_NUMBER, "MT0000000002");

        // When / Then
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber").value("MT0000000002"));

        verify(trackingNumberGenerator, times(2)).generate();
        assertThat(parcelRepository.count()).isEqualTo(2);
        assertThat(parcelRepository.findByTrackingNumber(EXISTING_NUMBER))
                .hasValueSatisfying(p -> assertThat(p.getRecipientName()).isEqualTo("Paul Fictif"));
    }

    @Test
    @DisplayName("US-02 C5 : 5 collisions successives -> 500 avec message explicite, aucun colis enregistré")
    void create_fiveCollisions_returns500AndNothingPersisted() throws Exception {
        // Given
        when(trackingNumberGenerator.generate()).thenReturn(EXISTING_NUMBER);

        // When / Then
        mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message")
                        .value("Impossible de générer un numéro de suivi unique après 5 tentatives"));

        verify(trackingNumberGenerator, times(5)).generate();
        assertThat(parcelRepository.count()).isEqualTo(1);
        assertThat(trackingEventRepository.count()).isZero();
    }
}
