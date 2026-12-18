package com.meridiatrack.courier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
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
 * Tests de bout en bout des livreurs (US-07) : contrôleur + service + H2.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(FixedClockTestConfig.class)
class CourierApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CourierRepository courierRepository;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        courierRepository.deleteAll();
    }

    private static String courierJson(String firstName, String lastName, String rawCapacity) {
        return "{\"firstName\":\"" + firstName + "\",\"lastName\":\"" + lastName + "\",\"maxCapacityKg\":"
                + rawCapacity + "}";
    }

    private long createCourier(String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
    }

    @Test
    @DisplayName("US-07 C1 / C5 : POST puis GET -> 201 + Location, livreur en base, GET 200 avec les mêmes 4 champs")
    void createThenGet_returnsSameCourier() throws Exception {
        // When
        MvcResult created = mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                .content(courierJson("Lucie", "Fictive", "150.5")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.firstName").value("Lucie"))
                .andExpect(jsonPath("$.lastName").value("Fictive"))
                .andExpect(jsonPath("$.maxCapacityKg").value(150.5))
                .andReturn();
        String createdBody = created.getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(createdBody, "$.id")).longValue();

        // Then
        assertThat(created.getResponse().getHeader("Location")).isEqualTo("/api/couriers/" + id);
        assertThat(courierRepository.count()).isEqualTo(1);
        Courier stored = courierRepository.findById(id).orElseThrow();
        assertThat(stored.getFirstName()).isEqualTo("Lucie");
        assertThat(stored.getLastName()).isEqualTo("Fictive");
        assertThat(stored.getMaxCapacityKg()).isEqualByComparingTo("150.5");

        MvcResult fetched = mockMvc.perform(get("/api/couriers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(4)))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.firstName").value("Lucie"))
                .andExpect(jsonPath("$.lastName").value("Fictive"))
                .andExpect(jsonPath("$.maxCapacityKg").value(150.5))
                .andReturn();
        assertThat(fetched.getResponse().getContentAsString()).isEqualTo(createdBody);
    }

    @Test
    @DisplayName("US-07 C1 : bornes 0.01 et 1000 acceptées et relues à l'identique")
    void create_capacityBounds_acceptedAndReadBack() throws Exception {
        // When
        long minId = createCourier(courierJson("Marc", "Exemple", "0.01"));
        long maxId = createCourier(courierJson("Sophie", "Modele", "1000"));

        // Then
        mockMvc.perform(get("/api/couriers/" + minId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxCapacityKg").value(0.01));
        mockMvc.perform(get("/api/couriers/" + maxId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.maxCapacityKg").value(1000.0));
        assertThat(courierRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("US-07 C1 : prénom et nom de 50 caractères enregistrés")
    void create_fiftyCharacterNames_persisted() throws Exception {
        // Given
        String fifty = "A".repeat(50);

        // When
        long id = createCourier(courierJson(fifty, fifty, "20"));

        // Then
        Courier stored = courierRepository.findById(id).orElseThrow();
        assertThat(stored.getFirstName()).hasSize(50);
        assertThat(stored.getLastName()).hasSize(50);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("C2 prénom absent", "{\"lastName\":\"Fictive\",\"maxCapacityKg\":150.5}",
                        "firstName", "Le prénom du livreur est obligatoire"),
                Arguments.of("C2 prénom espaces", courierJson("   ", "Fictive", "150.5"),
                        "firstName", "Le prénom du livreur est obligatoire"),
                Arguments.of("C2 prénom 51 caractères", courierJson("P".repeat(51), "Fictive", "150.5"),
                        "firstName", "Le prénom du livreur ne doit pas dépasser 50 caractères"),
                Arguments.of("C2 nom vide", courierJson("Lucie", "", "150.5"),
                        "lastName", "Le nom du livreur est obligatoire"),
                Arguments.of("C2 nom 51 caractères", courierJson("Lucie", "N".repeat(51), "150.5"),
                        "lastName", "Le nom du livreur ne doit pas dépasser 50 caractères"),
                Arguments.of("C3 capacité absente", "{\"firstName\":\"Lucie\",\"lastName\":\"Fictive\"}",
                        "maxCapacityKg", "La capacité maximale est obligatoire"),
                Arguments.of("C3 capacité 0", courierJson("Lucie", "Fictive", "0"),
                        "maxCapacityKg", "La capacité maximale doit être strictement supérieure à 0"),
                Arguments.of("C3 capacité négative", courierJson("Lucie", "Fictive", "-1"),
                        "maxCapacityKg", "La capacité maximale doit être strictement supérieure à 0"),
                Arguments.of("C3 capacité 1000.01", courierJson("Lucie", "Fictive", "1000.01"),
                        "maxCapacityKg", "La capacité maximale ne doit pas dépasser 1000 kg"),
                Arguments.of("C3 capacité 3 décimales", courierJson("Lucie", "Fictive", "12.345"),
                        "maxCapacityKg", "La capacité maximale doit comporter au plus 2 décimales"),
                Arguments.of("C3 capacité non numérique", courierJson("Lucie", "Fictive", "\"lourd\""),
                        "maxCapacityKg", "Valeur invalide ou mal formée"));
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("invalidRequests")
    @DisplayName("US-07 C2 / C3 : requête invalide -> 400, message exact et aucun livreur enregistré")
    void create_invalidRequest_returns400AndPersistsNothing(String label, String json, String field,
            String expectedMessage) throws Exception {
        // When / Then
        mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Requête invalide"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field))
                .andExpect(jsonPath("$.fieldErrors[0].message").value(expectedMessage));

        assertThat(courierRepository.count()).isZero();
    }

    @Test
    @DisplayName("US-07 C4 : plusieurs champs invalides -> une entrée par champ et aucun livreur enregistré")
    void create_severalInvalidFields_persistsNothing() throws Exception {
        // When / Then
        mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                .content(courierJson("", "N".repeat(51), "12.345")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(3)))
                .andExpect(jsonPath("$.fieldErrors[*].field",
                        containsInAnyOrder("firstName", "lastName", "maxCapacityKg")));

        assertThat(courierRepository.count()).isZero();
    }

    @Test
    @DisplayName("US-07 C5 : id inconnu 999 -> 404 « Livreur introuvable : 999 »")
    void get_unknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/couriers/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Livreur introuvable : 999"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(0)));
    }

    @Test
    @DisplayName("US-07 C5 : id non numérique -> 400 « Requête invalide »")
    void get_nonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/couriers/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Requête invalide"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(0)));
    }

    @Test
    @DisplayName("Choix PO n°1 : deux livreurs homonymes -> deux créations, deux identifiants distincts")
    void create_homonyms_bothCreated() throws Exception {
        // When
        long first = createCourier(courierJson("Paul", "Homonyme", "50"));
        long second = createCourier(courierJson("Paul", "Homonyme", "50"));

        // Then
        assertThat(first).isNotEqualTo(second);
        assertThat(courierRepository.count()).isEqualTo(2);
    }

    @Test
    @DisplayName("Choix PO n°2 : un id fourni dans le corps est ignoré, l'identifiant est généré par la base")
    void create_idInBody_ignored() throws Exception {
        // Given
        String json = "{\"id\":424242,\"firstName\":\"Lucie\",\"lastName\":\"Fictive\",\"maxCapacityKg\":10}";

        // When
        long id = createCourier(json);

        // Then
        List<Courier> all = courierRepository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.get(0).getId()).isEqualTo(id);
        assertThat(courierRepository.findById(424242L)).isEmpty();
    }
}
