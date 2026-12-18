package com.meridiatrack.route;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.meridiatrack.courier.Courier;
import com.meridiatrack.courier.CourierNotFoundException;
import com.meridiatrack.courier.CourierRepository;
import com.meridiatrack.route.dto.CreateRouteRequest;
import com.meridiatrack.route.dto.RouteResponse;

/**
 * Règles métier des tournées.
 */
@Service
public class RouteService {

    private final DeliveryRouteRepository routeRepository;
    private final RouteParcelRepository routeParcelRepository;
    private final CourierRepository courierRepository;

    public RouteService(DeliveryRouteRepository routeRepository, RouteParcelRepository routeParcelRepository,
            CourierRepository courierRepository) {
        this.routeRepository = routeRepository;
        this.routeParcelRepository = routeParcelRepository;
        this.courierRepository = courierRepository;
    }

    /**
     * Crée une tournée vide pour un livreur existant. Le contrôle « date non antérieure à la date du jour »
     * est fait en amont par Bean Validation ({@code @NotBeforeToday}).
     * En cas de création simultanée, la contrainte d'unicité en base lève une
     * {@link org.springframework.dao.DataIntegrityViolationException}, traduite en 409 « Conflit de données ».
     *
     * @throws CourierNotFoundException     si le livreur est inconnu (404)
     * @throws RouteAlreadyExistsException si le livreur a déjà une tournée à cette date (409)
     */
    @Transactional
    public RouteResponse create(CreateRouteRequest request) {
        Courier courier = courierRepository.findById(request.courierId())
                .orElseThrow(() -> new CourierNotFoundException(request.courierId()));
        if (routeRepository.existsByCourierIdAndRouteDate(request.courierId(), request.routeDate())) {
            throw new RouteAlreadyExistsException(request.courierId(), request.routeDate());
        }
        DeliveryRoute saved = routeRepository.save(new DeliveryRoute(courier, request.routeDate()));
        return RouteResponse.from(saved, List.of());
    }

    /**
     * Renvoie la tournée et les numéros de suivi de ses colis, triés par ordre croissant.
     *
     * @throws RouteNotFoundException si aucune tournée ne correspond (404)
     */
    @Transactional(readOnly = true)
    public RouteResponse getById(Long id) {
        DeliveryRoute route = routeRepository.findById(id)
                .orElseThrow(() -> new RouteNotFoundException(id));
        return RouteResponse.from(route, routeParcelRepository.findTrackingNumbersByRouteId(id));
    }
}
