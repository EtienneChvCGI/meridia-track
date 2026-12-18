package com.meridiatrack.parcel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Colis suivi par MéridiaTrack. Entité JPA, jamais exposée directement par l'API.
 */
@Entity
@Table(name = "parcel")
public class Parcel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Numéro de suivi : unique en base et non modifiable après création. */
    @Column(name = "tracking_number", nullable = false, unique = true, updatable = false, length = 12)
    private String trackingNumber;

    @Column(name = "sender_name", nullable = false, length = 100)
    private String senderName;

    @Column(name = "recipient_name", nullable = false, length = 100)
    private String recipientName;

    @Column(name = "delivery_address", nullable = false, length = 255)
    private String deliveryAddress;

    @Column(name = "weight_kg", nullable = false, precision = 4, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "expected_delivery_date", nullable = false)
    private LocalDate expectedDeliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ParcelStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * Version de verrouillage optimiste, gérée par JPA et incrémentée à chaque modification écrite en base.
     * Usage interne uniquement : ni getter public ni exposition par l'API.
     */
    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    /** Constructeur réservé à JPA. */
    protected Parcel() {
    }

    /**
     * Crée un nouveau colis au statut {@link ParcelStatus#CREATED}, avec {@code updatedAt} égal à {@code createdAt}.
     */
    public Parcel(String trackingNumber, String senderName, String recipientName, String deliveryAddress,
            BigDecimal weightKg, LocalDate expectedDeliveryDate, Instant createdAt) {
        this.trackingNumber = trackingNumber;
        this.senderName = senderName;
        this.recipientName = recipientName;
        this.deliveryAddress = deliveryAddress;
        // Échelle alignée sur la colonne (2 décimales) : même valeur à la création et à la consultation.
        this.weightKg = weightKg.setScale(2, RoundingMode.UNNECESSARY);
        this.expectedDeliveryDate = expectedDeliveryDate;
        this.status = ParcelStatus.CREATED;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    /**
     * Applique un nouveau statut et met à jour {@code updatedAt}. Aucun contrôle ici : la transition
     * doit avoir été validée au préalable par {@link ParcelService} (table de {@link ParcelStatus}).
     */
    void applyStatus(ParcelStatus newStatus, Instant changedAt) {
        this.status = newStatus;
        this.updatedAt = changedAt;
    }

    public Long getId() {
        return id;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public String getSenderName() {
        return senderName;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public LocalDate getExpectedDeliveryDate() {
        return expectedDeliveryDate;
    }

    public ParcelStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
