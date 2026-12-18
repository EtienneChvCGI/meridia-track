package com.meridiatrack.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.server.ResponseStatusException;

import com.meridiatrack.parcel.ParcelController;
import com.meridiatrack.parcel.ParcelService;
import com.meridiatrack.parcel.ParcelStatus;
import com.meridiatrack.parcel.TrackingNumberGenerationException;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;

/**
 * Décision du 2026-12-18 (d) : le gestionnaire générique garde le format {@link ApiError}
 * (fieldErrors vide) pour les erreurs du framework et les 500 imprévues.
 */
@WebMvcTest(ParcelController.class)
class GlobalExceptionHandlerGenericTest {

    // Messages choisis par dev-api, à valider par l'utilisateur en Sprint Review.
    // Regroupés ici pour être modifiés facilement si l'utilisateur les change.
    private static final String UNKNOWN_ROUTE_MESSAGE = "Ressource introuvable";
    private static final String METHOD_NOT_ALLOWED_MESSAGE = "Méthode HTTP non autorisée pour cette ressource";
    private static final String UNSUPPORTED_MEDIA_TYPE_MESSAGE =
            "Type de contenu non supporté (application/json attendu)";
    private static final String DATA_CONFLICT_MESSAGE = "Conflit de données";
    private static final String INTERNAL_ERROR_MESSAGE = "Erreur interne du serveur";
    private static final String INVALID_REQUEST_MESSAGE = "Requête invalide";
    private static final String REJECTED_REQUEST_MESSAGE = "Requête refusée";

    private static final String TRACKING_NUMBER = "MT0000012345";
    private static final String PARCEL_PATH = "/api/parcels/" + TRACKING_NUMBER;

    private static final String VALID_JSON = "{\"senderName\":\"Atelier Fictif SARL\","
            + "\"recipientName\":\"Jeanne Exemple\","
            + "\"deliveryAddress\":\"12 rue des Tests, 75000 Ville-Fictive\","
            + "\"weightKg\":2.5,\"expectedDeliveryDate\":\"2026-12-20\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParcelService parcelService;

    /** Vérifie le format ApiError commun : status, error, message, path et fieldErrors vide. */
    private static void assertApiError(ResultActions actions, int status, String error, String message,
            String path) throws Exception {
        actions.andExpect(status().is(status))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.error").value(error))
                .andExpect(jsonPath("$.message").value(message))
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    private ResultActions postValidParcel() throws Exception {
        return mockMvc.perform(post("/api/parcels").contentType(MediaType.APPLICATION_JSON).content(VALID_JSON));
    }

    @Test
    @DisplayName("Décision (d) : GET /api/inconnu -> 404 « Ressource introuvable », format ApiError")
    void unknownRoute_returns404ApiError() throws Exception {
        ResultActions actions = mockMvc.perform(get("/api/inconnu").accept(MediaType.APPLICATION_JSON));

        assertApiError(actions, 404, "Not Found", UNKNOWN_ROUTE_MESSAGE, "/api/inconnu");
    }

    @Test
    @DisplayName("Décision (d) : DELETE /api/parcels -> 405, en-tête Allow présent, format ApiError")
    void unsupportedMethod_returns405WithAllowHeader() throws Exception {
        ResultActions actions = mockMvc.perform(delete("/api/parcels").accept(MediaType.APPLICATION_JSON));

        assertApiError(actions, 405, "Method Not Allowed", METHOD_NOT_ALLOWED_MESSAGE, "/api/parcels");
        actions.andExpect(header().exists("Allow"))
                .andExpect(header().string("Allow", containsString("POST")));
        verifyNoInteractions(parcelService);
    }

    @Test
    @DisplayName("Décision (d) : POST /api/parcels en text/plain -> 415, format ApiError")
    void unsupportedMediaType_returns415ApiError() throws Exception {
        ResultActions actions = mockMvc.perform(post("/api/parcels").contentType(MediaType.TEXT_PLAIN)
                .accept(MediaType.APPLICATION_JSON).content(VALID_JSON));

        assertApiError(actions, 415, "Unsupported Media Type", UNSUPPORTED_MEDIA_TYPE_MESSAGE, "/api/parcels");
        verifyNoInteractions(parcelService);
    }

    @Test
    @DisplayName("Décision (d) : DataIntegrityViolationException -> 409 « Conflit de données », format ApiError")
    void dataIntegrityViolation_returns409ApiError() throws Exception {
        // Given
        when(parcelService.create(any(CreateParcelRequest.class)))
                .thenThrow(new DataIntegrityViolationException("contrainte uk_tracking_number violée"));

        // When / Then
        ResultActions actions = postValidParcel();
        assertApiError(actions, 409, "Conflict", DATA_CONFLICT_MESSAGE, "/api/parcels");
        assertThat(actions.andReturn().getResponse().getContentAsString()).doesNotContain("uk_tracking_number");
    }

    @Test
    @DisplayName("Décision (d) : RuntimeException imprévue -> 500 « Erreur interne du serveur », sans détail technique")
    void unexpectedException_returns500WithNeutralMessage() throws Exception {
        // Given
        when(parcelService.create(any(CreateParcelRequest.class)))
                .thenThrow(new RuntimeException("secret technique"));

        // When
        ResultActions actions = postValidParcel();

        // Then
        assertApiError(actions, 500, "Internal Server Error", INTERNAL_ERROR_MESSAGE, "/api/parcels");
        MvcResult result = actions.andReturn();
        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("secret technique")
                .doesNotContain("RuntimeException")
                .doesNotContain("trace");
    }

    @Test
    @DisplayName("Non-régression : TrackingNumberGenerationException -> 500 avec son message spécifique")
    void trackingNumberGenerationException_keepsSpecificMessage() throws Exception {
        // Given
        when(parcelService.create(any(CreateParcelRequest.class)))
                .thenThrow(new TrackingNumberGenerationException(5));

        // When / Then
        ResultActions actions = postValidParcel();
        assertApiError(actions, 500, "Internal Server Error",
                "Impossible de générer un numéro de suivi unique après 5 tentatives", "/api/parcels");
    }

    private static ParcelResponse existingParcel() {
        Instant createdAt = Instant.parse("2026-12-18T10:00:00Z");
        return new ParcelResponse(TRACKING_NUMBER, "Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.50"), LocalDate.of(2026, 12, 20),
                ParcelStatus.CREATED, createdAt, createdAt);
    }

    @Test
    @DisplayName("Revue T-QA-2 : GET /api/parcels/{tn} valide avec Accept: text/plain -> 406, corps vide")
    void notAcceptable_returns406WithEmptyBody() throws Exception {
        // Given : le colis existe, seul le type de réponse demandé est incompatible
        when(parcelService.getByTrackingNumber(TRACKING_NUMBER)).thenReturn(existingParcel());

        // When
        MvcResult result = mockMvc.perform(get(PARCEL_PATH).accept(MediaType.TEXT_PLAIN))
                .andExpect(status().isNotAcceptable())
                .andReturn();

        // Then : aucun corps (le client n'accepte pas JSON)
        assertThat(result.getResponse().getContentAsString()).isEmpty();
    }

    @Test
    @DisplayName("Revue T-QA-2 : TypeMismatchException (levée par le service mocké) -> 400 « Requête invalide », format ApiError")
    void typeMismatch_returns400InvalidRequest() throws Exception {
        // Given : aucun endpoint n'a de paramètre typé, la branche n'est pas atteignable par HTTP ;
        // l'exception est donc levée par le service mocké.
        when(parcelService.getByTrackingNumber(anyString()))
                .thenThrow(new TypeMismatchException("abc", Integer.class));

        // When
        ResultActions actions = mockMvc.perform(get(PARCEL_PATH).accept(MediaType.APPLICATION_JSON));

        // Then
        assertApiError(actions, 400, "Bad Request", INVALID_REQUEST_MESSAGE, PARCEL_PATH);
        assertThat(actions.andReturn().getResponse().getContentAsString())
                .doesNotContain("TypeMismatch")
                .doesNotContain("Integer");
        verify(parcelService).getByTrackingNumber(TRACKING_NUMBER);
    }

    @Test
    @DisplayName("Revue T-QA-2 : ErrorResponse 4xx du framework (ResponseStatusException 409) -> code conservé, « Requête refusée »")
    void frameworkErrorResponse4xx_keepsStatusWithRejectedMessage() throws Exception {
        // Given
        when(parcelService.getByTrackingNumber(anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "détail technique interne"));

        // When
        ResultActions actions = mockMvc.perform(get(PARCEL_PATH).accept(MediaType.APPLICATION_JSON));

        // Then
        assertApiError(actions, 409, "Conflict", REJECTED_REQUEST_MESSAGE, PARCEL_PATH);
        assertThat(actions.andReturn().getResponse().getContentAsString())
                .doesNotContain("détail technique interne");
    }

    @Test
    @DisplayName("Revue T-QA-2 : ErrorResponse 5xx du framework (ResponseStatusException 503) -> 500 neutre « Erreur interne du serveur »")
    void frameworkErrorResponse5xx_returns500Neutral() throws Exception {
        // Given
        when(parcelService.getByTrackingNumber(anyString()))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "détail technique interne"));

        // When
        ResultActions actions = mockMvc.perform(get(PARCEL_PATH).accept(MediaType.APPLICATION_JSON));

        // Then
        assertApiError(actions, 500, "Internal Server Error", INTERNAL_ERROR_MESSAGE, PARCEL_PATH);
        assertThat(actions.andReturn().getResponse().getContentAsString())
                .doesNotContain("détail technique interne");
    }
}
