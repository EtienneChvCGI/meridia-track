package com.meridiatrack.route;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRouteRepository extends JpaRepository<DeliveryRoute, Long> {

    boolean existsByCourierIdAndRouteDate(Long courierId, LocalDate routeDate);
}
