package com.meridiatrack.courier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.meridiatrack.courier.dto.CourierResponse;
import com.meridiatrack.courier.dto.CreateCourierRequest;

/**
 * Règles métier des livreurs.
 */
@Service
public class CourierService {

    private final CourierRepository courierRepository;

    public CourierService(CourierRepository courierRepository) {
        this.courierRepository = courierRepository;
    }

    /**
     * Enregistre un nouveau livreur. Les homonymes sont autorisés ; l'identifiant est généré par la base.
     */
    @Transactional
    public CourierResponse create(CreateCourierRequest request) {
        Courier courier = new Courier(request.firstName(), request.lastName(), request.maxCapacityKg());
        return CourierResponse.from(courierRepository.save(courier));
    }

    /**
     * Renvoie le livreur correspondant à l'identifiant.
     *
     * @throws CourierNotFoundException si aucun livreur ne correspond (404)
     */
    @Transactional(readOnly = true)
    public CourierResponse getById(Long id) {
        return courierRepository.findById(id)
                .map(CourierResponse::from)
                .orElseThrow(() -> new CourierNotFoundException(id));
    }
}
