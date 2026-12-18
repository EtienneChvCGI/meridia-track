package com.meridiatrack.parcel;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * US-13 (T2) côté HTTP : PATCH /api/parcels/{trackingNumber}/status quand une modification concurrente est
 * détectée, service mocké. Couvre le 409 métier et le repli du gestionnaire global (décision Q1-1).
 */
@WebMvcTest(ParcelController.class)
class ParcelControllerConcurrencyTest {

    private static final String TRACKING_NUMBER = "MT0000054321";
    private static final String STATUS_URL = "/api/parcels/" + TRACKING_NUMBER + "/status";
    private static final String BODY = "{\"status\":\"CANCELLED\",\"comment\":\"Annulation fictive\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParcelService parcelService;

    @Test
    @DisplayName("US-13 C2 : modification concurrente détectée par le service -> 409 « Modification concurrente du colis {tn}, veuillez réessayer »")
    void patch_concurrentUpdate_returns409WithExactMessage() throws Exception {
        // Given
        when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.CANCELLED, "Annulation fictive"))
                .thenThrow(new ParcelConcurrentUpdateException(TRACKING_NUMBER));

        // When / Then
        mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message")
                        .value("Modification concurrente du colis MT0000054321, veuillez réessayer"))
                .andExpect(jsonPath("$.path").value(STATUS_URL))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    @DisplayName("US-13 C2 (repli Q1-1) : conflit de version hors du service -> 409 neutre « Modification concurrente, veuillez réessayer »")
    void patch_optimisticLockingFailureOutsideService_returnsNeutral409() throws Exception {
        // Given : conflit levé tel quel (par exemple au commit), sans traduction par le service
        when(parcelService.changeStatus(TRACKING_NUMBER, ParcelStatus.CANCELLED, "Annulation fictive"))
                .thenThrow(new ObjectOptimisticLockingFailureException(Parcel.class, 4242L));

        // When / Then
        mockMvc.perform(patch(STATUS_URL).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Modification concurrente, veuillez réessayer"))
                .andExpect(jsonPath("$.message", not(containsString("Parcel"))))
                .andExpect(jsonPath("$.message", not(containsString("4242"))))
                .andExpect(jsonPath("$.path").value(STATUS_URL))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }
}
