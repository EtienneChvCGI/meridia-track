package com.meridiatrack.route;

import com.meridiatrack.parcel.Parcel;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Affectation d'un colis à une tournée. Entité JPA de jointure, jamais exposée par l'API.
 * Un colis appartient à au plus une tournée (contrainte {@code uk_route_parcel_parcel}) ;
 * aucune clé étrangère n'est portée par {@link Parcel}.
 */
@Entity
@Table(name = "route_parcel", uniqueConstraints = @UniqueConstraint(name = "uk_route_parcel_parcel",
        columnNames = "parcel_id"))
public class RouteParcel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false, updatable = false)
    private DeliveryRoute route;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parcel_id", nullable = false, updatable = false)
    private Parcel parcel;

    /** Constructeur réservé à JPA. */
    protected RouteParcel() {
    }

    public RouteParcel(DeliveryRoute route, Parcel parcel) {
        this.route = route;
        this.parcel = parcel;
    }

    public Long getId() {
        return id;
    }

    public DeliveryRoute getRoute() {
        return route;
    }

    public Parcel getParcel() {
        return parcel;
    }
}
