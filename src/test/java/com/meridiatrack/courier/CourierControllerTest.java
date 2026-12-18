package com.meridiatrack.courier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.aMapWithSize;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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

import com.meridiatrack.courier.dto.CourierResponse;
import com.meridiatrack.courier.dto.CreateCourierRequest;

/**
 * Tests du contrôleur des livreurs (US-07) : codes HTTP, JSON, en-tête Location et erreurs de validation.
 */
@WebMvcTest(CourierController.class)
class CourierControllerTest {

    /** Marqueur : le champ est absent du JSON. */
    private static final Object ABSENT = new Object();

    private static final String FIRST_NAME_REQUIRED = "Le prénom du livreur est obligatoire";
    private static final String FIRST_NAME_TOO_LONG = "Le prénom du livreur ne doit pas dépasser 50 caractères";
    private static final String LAST_NAME_REQUIRED = "Le nom du livreur est obligatoire";
    private static final String LAST_NAME_TOO_LONG = "Le nom du livreur ne doit pas dépasser 50 caractères";
    private static final String CAPACITY_REQUIRED = "La capacité maximale est obligatoire";
    private static final String CAPACITY_NOT_POSITIVE = "La capacité maximale doit être strictement supérieure à 0";
    private static final String CAPACITY_TOO_HIGH = "La capacité maximale ne doit pas dépasser 1000 kg";
    private static final String CAPACITY_TOO_MANY_DECIMALS = "La capacité maximale doit comporter au plus 2 décimales";
    private static final String INVALID_VALUE = "Valeur invalide ou mal formée";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CourierService courierService;

    /** Champs valides d'une requête de création (données fictives). */
    private static Map<String, Object> validFields() {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("firstName", quoted("Lucie"));
        fields.put("lastName", quoted("Fictive"));
        fields.put("maxCapacityKg", "150.5");
        return fields;
    }

    /** JSON valide dont un champ est remplacé par une valeur JSON brute (ou retiré si ABSENT). */
    private static String jsonWith(String field, Object rawJsonValue) {
        Map<String, Object> fields = validFields();
        if (rawJsonValue == ABSENT) {
            fields.remove(field);
        } else {
            fields.put(field, rawJsonValue);
        }
        return toJson(fields);
    }

    private static String toJson(Map<String, Object> fields) {
        return fields.entrySet().stream()
                .map(e -> "\"" + e.getKey() + "\":" + e.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    private static String quoted(String value) {
        return "\"" + value + "\"";
    }

    @Nested
    @DisplayName("POST /api/couriers (US-07 C1 à C4)")
    class Create {

        @Test
        @DisplayName("US-07 C1 : requête valide -> 201, Location /api/couriers/{id} et JSON à exactement 4 champs")
        void create_validRequest_returns201WithLocationAndFourFields() throws Exception {
            // Given
            when(courierService.create(any(CreateCourierRequest.class)))
                    .thenReturn(new CourierResponse(12L, "Lucie", "Fictive", new BigDecimal("150.50")));

            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                    .content(toJson(validFields())))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", "/api/couriers/12"))
                    .andExpect(jsonPath("$", aMapWithSize(4)))
                    .andExpect(jsonPath("$.id").value(12))
                    .andExpect(jsonPath("$.firstName").value("Lucie"))
                    .andExpect(jsonPath("$.lastName").value("Fictive"))
                    .andExpect(jsonPath("$.maxCapacityKg").value(150.5));

            ArgumentCaptor<CreateCourierRequest> captor = ArgumentCaptor.forClass(CreateCourierRequest.class);
            verify(courierService).create(captor.capture());
            assertThat(captor.getValue().firstName()).isEqualTo("Lucie");
            assertThat(captor.getValue().lastName()).isEqualTo("Fictive");
            assertThat(captor.getValue().maxCapacityKg()).isEqualByComparingTo("150.5");
        }

        @ParameterizedTest(name = "[{index}] capacité {0}")
        @ValueSource(strings = { "0.01", "1000", "1000.00", "1000.0" })
        @DisplayName("US-07 C1 : bornes 0.01 et 1000 acceptées -> 201")
        void create_capacityBounds_returns201(String capacity) throws Exception {
            // Given
            when(courierService.create(any(CreateCourierRequest.class)))
                    .thenReturn(new CourierResponse(1L, "Lucie", "Fictive", new BigDecimal(capacity)));

            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("maxCapacityKg", capacity)))
                    .andExpect(status().isCreated());

            verify(courierService).create(any(CreateCourierRequest.class));
        }

        @Test
        @DisplayName("US-07 C1 : prénom et nom de 50 caractères acceptés -> 201")
        void create_namesOfFiftyCharacters_returns201() throws Exception {
            // Given
            String fifty = "L".repeat(50);
            when(courierService.create(any(CreateCourierRequest.class)))
                    .thenReturn(new CourierResponse(1L, fifty, fifty, new BigDecimal("10.00")));
            Map<String, Object> fields = validFields();
            fields.put("firstName", quoted(fifty));
            fields.put("lastName", quoted(fifty));

            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON).content(toJson(fields)))
                    .andExpect(status().isCreated());

            verify(courierService).create(any(CreateCourierRequest.class));
        }

        static Stream<Arguments> invalidNames() {
            return Stream.of(
                    Arguments.of("firstName", "absent", ABSENT, FIRST_NAME_REQUIRED),
                    Arguments.of("firstName", "null", "null", FIRST_NAME_REQUIRED),
                    Arguments.of("firstName", "vide", quoted(""), FIRST_NAME_REQUIRED),
                    Arguments.of("firstName", "espaces uniquement", quoted("   "), FIRST_NAME_REQUIRED),
                    Arguments.of("firstName", "51 caractères", quoted("P".repeat(51)), FIRST_NAME_TOO_LONG),
                    Arguments.of("lastName", "absent", ABSENT, LAST_NAME_REQUIRED),
                    Arguments.of("lastName", "null", "null", LAST_NAME_REQUIRED),
                    Arguments.of("lastName", "vide", quoted(""), LAST_NAME_REQUIRED),
                    Arguments.of("lastName", "espaces uniquement", quoted("   "), LAST_NAME_REQUIRED),
                    Arguments.of("lastName", "51 caractères", quoted("N".repeat(51)), LAST_NAME_TOO_LONG));
        }

        @ParameterizedTest(name = "[{index}] {0} {1}")
        @MethodSource("invalidNames")
        @DisplayName("US-07 C2 : prénom ou nom invalide -> 400 « Requête invalide », message exact, service non appelé")
        void create_invalidName_returns400(String field, String label, Object rawValue, String expectedMessage)
                throws Exception {
            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith(field, rawValue)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("Requête invalide"))
                    .andExpect(jsonPath("$.path").value("/api/couriers"))
                    .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value(field))
                    .andExpect(jsonPath("$.fieldErrors[0].message").value(expectedMessage));

            verify(courierService, never()).create(any());
        }

        static Stream<Arguments> invalidCapacities() {
            return Stream.of(
                    Arguments.of("absente", ABSENT, CAPACITY_REQUIRED),
                    Arguments.of("null", "null", CAPACITY_REQUIRED),
                    Arguments.of("0", "0", CAPACITY_NOT_POSITIVE),
                    Arguments.of("0.00", "0.00", CAPACITY_NOT_POSITIVE),
                    Arguments.of("négative", "-5", CAPACITY_NOT_POSITIVE),
                    Arguments.of("1000.01", "1000.01", CAPACITY_TOO_HIGH),
                    Arguments.of("1001", "1001", CAPACITY_TOO_HIGH),
                    Arguments.of("3 décimales", "12.345", CAPACITY_TOO_MANY_DECIMALS),
                    Arguments.of("0.001 (3 décimales)", "0.001", CAPACITY_TOO_MANY_DECIMALS),
                    Arguments.of("non numérique (texte)", quoted("lourd"), INVALID_VALUE),
                    Arguments.of("non numérique (booléen)", "true", INVALID_VALUE),
                    Arguments.of("non numérique (objet)", "{}", INVALID_VALUE));
        }

        @ParameterizedTest(name = "[{index}] capacité {0}")
        @MethodSource("invalidCapacities")
        @DisplayName("US-07 C3 : capacité invalide -> 400, fieldErrors maxCapacityKg avec message exact, service non appelé")
        void create_invalidCapacity_returns400(String label, Object rawValue, String expectedMessage)
                throws Exception {
            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON)
                    .content(jsonWith("maxCapacityKg", rawValue)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("Requête invalide"))
                    .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("maxCapacityKg"))
                    .andExpect(jsonPath("$.fieldErrors[0].message").value(expectedMessage));

            verify(courierService, never()).create(any());
        }

        @Test
        @DisplayName("US-07 C4 : trois champs invalides -> 400 avec une entrée fieldErrors par champ (ordre libre)")
        void create_threeInvalidFields_oneEntryPerField() throws Exception {
            // Given
            String json = "{\"firstName\":\"  \",\"lastName\":\"" + "N".repeat(51) + "\",\"maxCapacityKg\":0}";

            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Requête invalide"))
                    .andExpect(jsonPath("$.fieldErrors", hasSize(3)))
                    .andExpect(jsonPath("$.fieldErrors[*].field",
                            containsInAnyOrder("firstName", "lastName", "maxCapacityKg")))
                    .andExpect(jsonPath("$.fieldErrors[*].message",
                            containsInAnyOrder(FIRST_NAME_REQUIRED, LAST_NAME_TOO_LONG, CAPACITY_NOT_POSITIVE)));

            verify(courierService, never()).create(any());
        }

        @Test
        @DisplayName("US-07 C4 : corps vide {} -> 400 avec une entrée par champ obligatoire manquant")
        void create_emptyBody_oneEntryPerMissingField() throws Exception {
            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors", hasSize(3)))
                    .andExpect(jsonPath("$.fieldErrors[*].field",
                            containsInAnyOrder("firstName", "lastName", "maxCapacityKg")))
                    .andExpect(jsonPath("$.fieldErrors[*].message",
                            containsInAnyOrder(FIRST_NAME_REQUIRED, LAST_NAME_REQUIRED, CAPACITY_REQUIRED)));

            verify(courierService, never()).create(any());
        }

        @Test
        @DisplayName("US-07 C4 : deux champs invalides (nom absent, capacité > 1000) -> deux entrées fieldErrors")
        void create_twoInvalidFields_twoEntries() throws Exception {
            // Given
            String json = "{\"firstName\":\"Lucie\",\"maxCapacityKg\":1000.01}";

            // When / Then
            mockMvc.perform(post("/api/couriers").contentType(MediaType.APPLICATION_JSON).content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors", hasSize(2)))
                    .andExpect(jsonPath("$.fieldErrors[*].field", containsInAnyOrder("lastName", "maxCapacityKg")))
                    .andExpect(jsonPath("$.fieldErrors[*].message",
                            containsInAnyOrder(LAST_NAME_REQUIRED, CAPACITY_TOO_HIGH)));

            verify(courierService, never()).create(any());
        }
    }

    @Nested
    @DisplayName("GET /api/couriers/{id} (US-07 C5)")
    class GetById {

        @Test
        @DisplayName("US-07 C5 : livreur existant -> 200 avec exactement les 4 champs de C1")
        void getById_existing_returns200WithFourFields() throws Exception {
            // Given
            when(courierService.getById(5L))
                    .thenReturn(new CourierResponse(5L, "Nadia", "Imaginaire", new BigDecimal("80.25")));

            // When / Then
            mockMvc.perform(get("/api/couriers/5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", aMapWithSize(4)))
                    .andExpect(jsonPath("$.id").value(5))
                    .andExpect(jsonPath("$.firstName").value("Nadia"))
                    .andExpect(jsonPath("$.lastName").value("Imaginaire"))
                    .andExpect(jsonPath("$.maxCapacityKg").value(80.25));
        }

        @Test
        @DisplayName("US-07 C5 : id inconnu 999 -> 404 « Livreur introuvable : 999 », fieldErrors vide")
        void getById_unknown_returns404() throws Exception {
            // Given
            when(courierService.getById(999L)).thenThrow(new CourierNotFoundException(999L));

            // When / Then
            mockMvc.perform(get("/api/couriers/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Livreur introuvable : 999"))
                    .andExpect(jsonPath("$.path").value("/api/couriers/999"))
                    .andExpect(jsonPath("$.fieldErrors", hasSize(0)));
        }

        @ParameterizedTest(name = "[{index}] id {0}")
        @ValueSource(strings = { "abc", "12a", "1.5", "99999999999999999999" })
        @DisplayName("US-07 C5 : id non numérique -> 400 « Requête invalide », service non appelé")
        void getById_nonNumericId_returns400(String id) throws Exception {
            // When / Then
            mockMvc.perform(get("/api/couriers/" + id))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("Requête invalide"));

            verify(courierService, never()).getById(anyLong());
        }
    }
}
