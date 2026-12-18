package com.meridiatrack.route;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.meridiatrack.courier.Courier;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

/**
 * Tournée de livraison d'un livreur à une date donnée. Entité JPA, jamais exposée directement par l'API.
 * Un livreur a au plus une tournée par date (contrainte {@code uk_delivery_route_courier_date}).
 * Les colis affectés sont portés par {@link RouteParcel} : aucune collection n'est chargée depuis la tournée.
 */
@Entity
@Table(name = "delivery_route", uniqueConstraints = @UniqueConstraint(name = "uk_delivery_route_courier_date",
        columnNames = { "courier_id", "route_date" }))
public class DeliveryRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "courier_id", nullable = false, updatable = false)
    private Courier courier;

    @Column(name = "route_date", nullable = false, updatable = false)
    private LocalDate routeDate;

    /** Poids total des colis affectés, stocké : 0.00 à la création. */
    @Column(name = "total_weight_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal totalWeightKg;

    /**
     * Version de verrouillage optimiste, gérée par JPA.
     * Usage interne uniquement : ni getter public ni exposition par l'API.
     */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /** Constructeur réservé à JPA. */
    protected DeliveryRoute() {
    }

    /** Crée une tournée vide : aucun colis affecté, poids total 0.00. */
    public DeliveryRoute(Courier courier, LocalDate routeDate) {
        this.courier = courier;
        this.routeDate = routeDate;
        this.totalWeightKg = new BigDecimal("0.00");
    }

    public Long getId() {
        return id;
    }

    public Courier getCourier() {
        return courier;
    }

    public LocalDate getRouteDate() {
        return routeDate;
    }

    public BigDecimal getTotalWeightKg() {
        return totalWeightKg;
    }
}
