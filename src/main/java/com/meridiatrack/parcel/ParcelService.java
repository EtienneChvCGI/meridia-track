package com.meridiatrack.parcel;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.meridiatrack.common.InvalidFieldException;
import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;
import com.meridiatrack.parcel.dto.TrackingEventResponse;

/**
 * Règles métier des colis.
 */
@Service
public class ParcelService {

    /** Nombre maximal de tentatives de génération d'un numéro de suivi libre. */
    static final int MAX_TRACKING_NUMBER_ATTEMPTS = 5;

    static final String CREATION_EVENT_COMMENT = "Colis créé";

    private final ParcelRepository parcelRepository;
    private final TrackingEventRepository trackingEventRepository;
    private final TrackingNumberGenerator trackingNumberGenerator;
    private final Clock clock;

    public ParcelService(ParcelRepository parcelRepository, TrackingEventRepository trackingEventRepository,
            TrackingNumberGenerator trackingNumberGenerator, Clock clock) {
        this.parcelRepository = parcelRepository;
        this.trackingEventRepository = trackingEventRepository;
        this.trackingNumberGenerator = trackingNumberGenerator;
        this.clock = clock;
    }

    /**
     * Crée un colis au statut CREATED, lui attribue un numéro de suivi unique
     * et enregistre l'événement de suivi initial « Colis créé ».
     */
    @Transactional
    public ParcelResponse create(CreateParcelRequest request) {
        LocalDate today = LocalDate.now(clock);
        if (request.expectedDeliveryDate().isBefore(today)) {
            throw new InvalidFieldException("expectedDeliveryDate",
                    "La date de livraison prévue ne peut pas être antérieure à la date du jour");
        }

        String trackingNumber = allocateTrackingNumber();
        Instant createdAt = now();

        Parcel parcel = new Parcel(trackingNumber, request.senderName(), request.recipientName(),
                request.deliveryAddress(), request.weightKg(), request.expectedDeliveryDate(), createdAt);
        parcelRepository.save(parcel);
        trackingEventRepository.save(
                new TrackingEvent(parcel, ParcelStatus.CREATED, createdAt, CREATION_EVENT_COMMENT));

        return ParcelResponse.from(parcel);
    }

    /**
     * Renvoie le colis correspondant au numéro de suivi.
     *
     * @throws ParcelNotFoundException si aucun colis ne correspond
     */
    @Transactional(readOnly = true)
    public ParcelResponse getByTrackingNumber(String trackingNumber) {
        return ParcelResponse.from(findParcel(trackingNumber));
    }

    /**
     * Fait passer le colis au statut demandé, met à jour {@code updatedAt} et ajoute un événement de suivi.
     * Tous les contrôles (existence, transition) sont faits avant la moindre modification.
     *
     * @throws ParcelNotFoundException             si aucun colis ne correspond (404)
     * @throws ForbiddenStatusTransitionException si la transition n'est pas autorisée (409)
     * @throws ParcelConcurrentUpdateException     si le colis a été modifié entre-temps (version périmée, 409)
     */
    @Transactional
    public ParcelResponse changeStatus(String trackingNumber, ParcelStatus targetStatus, String comment) {
        Parcel parcel = findParcel(trackingNumber);
        ParcelStatus currentStatus = parcel.getStatus();
        if (!currentStatus.canTransitionTo(targetStatus)) {
            throw new ForbiddenStatusTransitionException(currentStatus, targetStatus);
        }

        Instant changedAt = now();
        parcel.applyStatus(targetStatus, changedAt);
        parcelRepository.save(parcel);
        try {
            // Écriture forcée : le contrôle de version a lieu ici, avant l'ajout de l'événement de suivi.
            parcelRepository.flush();
        } catch (OptimisticLockingFailureException ex) {
            // Transaction déjà marquée rollback-only : l'exception métier est toujours relancée.
            throw new ParcelConcurrentUpdateException(trackingNumber);
        }
        trackingEventRepository.save(new TrackingEvent(parcel, targetStatus, changedAt, comment));

        return ParcelResponse.from(parcel);
    }

    /**
     * Renvoie l'historique de suivi du colis, trié par {@code occurredAt} croissant puis par ordre d'enregistrement.
     *
     * @throws ParcelNotFoundException si aucun colis ne correspond (404)
     */
    @Transactional(readOnly = true)
    public List<TrackingEventResponse> getHistory(String trackingNumber) {
        Parcel parcel = findParcel(trackingNumber);
        return trackingEventRepository.findByParcelOrderByOccurredAtAscIdAsc(parcel).stream()
                .map(TrackingEventResponse::from)
                .toList();
    }

    private Parcel findParcel(String trackingNumber) {
        return parcelRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new ParcelNotFoundException(trackingNumber));
    }

    /**
     * Génère un numéro de suivi absent de la base, en au plus {@value #MAX_TRACKING_NUMBER_ATTEMPTS} tentatives.
     */
    private String allocateTrackingNumber() {
        for (int attempt = 1; attempt <= MAX_TRACKING_NUMBER_ATTEMPTS; attempt++) {
            String candidate = trackingNumberGenerator.generate();
            if (!parcelRepository.existsByTrackingNumber(candidate)) {
                return candidate;
            }
        }
        throw new TrackingNumberGenerationException(MAX_TRACKING_NUMBER_ATTEMPTS);
    }

    /** Instant courant de l'horloge injectée, tronqué à la microseconde (précision de la base). */
    private Instant now() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
