package com.meridiatrack;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.meridiatrack.parcel.ParcelRepository;
import com.meridiatrack.parcel.ParcelService;
import com.meridiatrack.parcel.TrackingEventRepository;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;

/**
 * T-00-2 : validation du socle technique.
 */
@SpringBootTest
@Import(FixedClockTestConfig.class)
class MeridiaTrackApplicationTests {

    @Autowired
    private Clock clock;

    @Autowired
    private ParcelService parcelService;

    @Autowired
    private ParcelRepository parcelRepository;

    @Autowired
    private TrackingEventRepository trackingEventRepository;

    @AfterEach
    void cleanDatabase() {
        trackingEventRepository.deleteAll();
        parcelRepository.deleteAll();
    }

    @Test
    @DisplayName("Le contexte de MeridiaTrackApplication se charge")
    void contextLoads() {
        assertThat(parcelService).isNotNull();
    }

    @Test
    @DisplayName("Le bean Clock est remplaçable par une horloge fixe")
    void clockBean_replacedByFixedClock_isInjected() {
        // Given / When : le contexte est chargé avec FixedClockTestConfig
        // Then
        assertThat(clock).isSameAs(FixedClockTestConfig.FIXED_CLOCK);
        assertThat(clock.instant()).isEqualTo(FixedClockTestConfig.FIXED_INSTANT);
    }

    @Test
    @DisplayName("Le service utilise l'horloge injectée (horloge fixe) pour createdAt")
    void parcelService_usesInjectedClock() {
        // Given
        CreateParcelRequest request = new CreateParcelRequest("Atelier Fictif SARL", "Jeanne Exemple",
                "12 rue des Tests, 75000 Ville-Fictive", new BigDecimal("2.5"), LocalDate.of(2026, 12, 20));

        // When
        ParcelResponse response = parcelService.create(request);

        // Then
        assertThat(response.createdAt()).isEqualTo(FixedClockTestConfig.FIXED_INSTANT);
    }

    @Test
    @DisplayName("Aucune classe de l'ancien package com.example.taskmcpapp ni de Spring AI sur le classpath")
    void noLegacyNorSpringAiOnClasspath() {
        ClassLoader classLoader = getClass().getClassLoader();

        assertThatThrownBy(() -> Class.forName("com.example.taskmcpapp.TaskMcpAppApplication"))
                .isInstanceOf(ClassNotFoundException.class);
        assertThat(classLoader.getResource("com/example/taskmcpapp")).isNull();
        assertThat(classLoader.getResource("org/springframework/ai")).isNull();
    }
}
