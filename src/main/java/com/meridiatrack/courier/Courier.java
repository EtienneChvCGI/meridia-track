package com.meridiatrack.courier;

import java.math.BigDecimal;
import java.math.RoundingMode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Livreur. Entité JPA, jamais exposée directement par l'API.
 * Les homonymes sont autorisés : aucune contrainte d'unicité sur le prénom et le nom.
 */
@Entity
@Table(name = "courier")
public class Courier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "max_capacity_kg", nullable = false, precision = 6, scale = 2)
    private BigDecimal maxCapacityKg;

    /** Constructeur réservé à JPA. */
    protected Courier() {
    }

    public Courier(String firstName, String lastName, BigDecimal maxCapacityKg) {
        this.firstName = firstName;
        this.lastName = lastName;
        // Échelle alignée sur la colonne (2 décimales) : même valeur à la création et à la consultation.
        this.maxCapacityKg = maxCapacityKg.setScale(2, RoundingMode.UNNECESSARY);
    }

    public Long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public BigDecimal getMaxCapacityKg() {
        return maxCapacityKg;
    }
}
