package com.meridiatrack.courier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.meridiatrack.common.ResourceNotFoundException;
import com.meridiatrack.courier.dto.CourierResponse;
import com.meridiatrack.courier.dto.CreateCourierRequest;

/**
 * Tests unitaires de {@link CourierService} (US-07), repository mocké.
 */
@ExtendWith(MockitoExtension.class)
class CourierServiceTest {

    @Mock
    private CourierRepository courierRepository;

    private CourierService courierService;

    @BeforeEach
    void setUp() {
        courierService = new CourierService(courierRepository);
    }

    /** Livreur fictif muni d'un identifiant, comme s'il avait été enregistré par la base. */
    private static Courier persistedCourier(Long id, String firstName, String lastName, String capacity) {
        Courier courier = new Courier(firstName, lastName, new BigDecimal(capacity));
        ReflectionTestUtils.setField(courier, "id", id);
        return courier;
    }

    @Nested
    @DisplayName("create (US-07 C1)")
    class Create {

        @Test
        @DisplayName("US-07 C1 : requête valide -> livreur enregistré et réponse construite depuis l'entité sauvegardée")
        void create_validRequest_savesCourierAndReturnsResponse() {
            // Given
            CreateCourierRequest request = new CreateCourierRequest("Lucie", "Fictive", new BigDecimal("150.5"));
            when(courierRepository.save(any(Courier.class)))
                    .thenAnswer(invocation -> {
                        Courier saved = invocation.getArgument(0);
                        ReflectionTestUtils.setField(saved, "id", 7L);
                        return saved;
                    });

            // When
            CourierResponse response = courierService.create(request);

            // Then
            ArgumentCaptor<Courier> captor = ArgumentCaptor.forClass(Courier.class);
            verify(courierRepository).save(captor.capture());
            Courier saved = captor.getValue();
            assertThat(saved.getFirstName()).isEqualTo("Lucie");
            assertThat(saved.getLastName()).isEqualTo("Fictive");
            assertThat(saved.getMaxCapacityKg()).isEqualByComparingTo("150.5");

            assertThat(response.id()).isEqualTo(7L);
            assertThat(response.firstName()).isEqualTo("Lucie");
            assertThat(response.lastName()).isEqualTo("Fictive");
            assertThat(response.maxCapacityKg()).isEqualByComparingTo("150.5");
        }

        @ParameterizedTest(name = "[{index}] capacité {0}")
        @ValueSource(strings = { "0.01", "1000", "1000.00", "999.99" })
        @DisplayName("US-07 C1 : bornes de capacité acceptées (0.01 et 1000) -> livreur enregistré")
        void create_capacityBounds_saved(String capacity) {
            // Given
            CreateCourierRequest request = new CreateCourierRequest("Marc", "Exemple", new BigDecimal(capacity));
            when(courierRepository.save(any(Courier.class))).thenAnswer(invocation -> invocation.getArgument(0));

            // When
            CourierResponse response = courierService.create(request);

            // Then
            assertThat(response.maxCapacityKg()).isEqualByComparingTo(capacity);
            verify(courierRepository).save(any(Courier.class));
        }

        @Test
        @DisplayName("US-07 C1 : la capacité est ramenée à 2 décimales (même valeur à la création et à la consultation)")
        void create_capacityScaledToTwoDecimals() {
            // Given
            CreateCourierRequest request = new CreateCourierRequest("Marc", "Exemple", new BigDecimal("1000"));
            when(courierRepository.save(any(Courier.class))).thenAnswer(invocation -> invocation.getArgument(0));

            // When
            CourierResponse response = courierService.create(request);

            // Then
            assertThat(response.maxCapacityKg()).isEqualTo(new BigDecimal("1000.00"));
        }
    }

    @Nested
    @DisplayName("getById (US-07 C5)")
    class GetById {

        @Test
        @DisplayName("US-07 C5 : livreur existant -> réponse avec ses 4 champs")
        void getById_existing_returnsCourier() {
            // Given
            when(courierRepository.findById(3L))
                    .thenReturn(Optional.of(persistedCourier(3L, "Nadia", "Imaginaire", "80.25")));

            // When
            CourierResponse response = courierService.getById(3L);

            // Then
            assertThat(response).isEqualTo(
                    new CourierResponse(3L, "Nadia", "Imaginaire", new BigDecimal("80.25")));
        }

        @Test
        @DisplayName("US-07 C5 : id inconnu 999 -> CourierNotFoundException « Livreur introuvable : 999 »")
        void getById_unknown_throwsNotFound() {
            // Given
            when(courierRepository.findById(999L)).thenReturn(Optional.empty());

            // When / Then
            assertThatThrownBy(() -> courierService.getById(999L))
                    .isInstanceOf(CourierNotFoundException.class)
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessage("Livreur introuvable : 999");
            verify(courierRepository, never()).save(any());
        }
    }
}
