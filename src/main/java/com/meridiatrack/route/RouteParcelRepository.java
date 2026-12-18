package com.meridiatrack.route;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RouteParcelRepository extends JpaRepository<RouteParcel, Long> {

    /** Numéros de suivi des colis affectés à la tournée, triés par ordre croissant en base. */
    @Query("select rp.parcel.trackingNumber from RouteParcel rp where rp.route.id = :routeId"
            + " order by rp.parcel.trackingNumber asc")
    List<String> findTrackingNumbersByRouteId(@Param("routeId") Long routeId);
}
