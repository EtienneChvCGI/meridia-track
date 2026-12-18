package com.meridiatrack.parcel;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Statuts possibles d'un colis.
 * <p>
 * La table {@link #ALLOWED_TRANSITIONS} est l'<strong>unique</strong> définition des transitions autorisées :
 * toute autre transition (y compris vers le même statut) est interdite. Un statut terminal est un statut
 * sans transition sortante (DELIVERED, RETURNED, CANCELLED).
 */
public enum ParcelStatus {
    CREATED,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    DELIVERY_FAILED,
    RETURNED,
    CANCELLED;

    /** Les 7 transitions autorisées, indexées par statut de départ. */
    private static final Map<ParcelStatus, Set<ParcelStatus>> ALLOWED_TRANSITIONS = buildAllowedTransitions();

    private static Map<ParcelStatus, Set<ParcelStatus>> buildAllowedTransitions() {
        Map<ParcelStatus, Set<ParcelStatus>> transitions = new EnumMap<>(ParcelStatus.class);
        for (ParcelStatus status : values()) {
            transitions.put(status, EnumSet.noneOf(ParcelStatus.class));
        }
        transitions.get(CREATED).add(IN_TRANSIT);
        transitions.get(CREATED).add(CANCELLED);
        transitions.get(IN_TRANSIT).add(OUT_FOR_DELIVERY);
        transitions.get(OUT_FOR_DELIVERY).add(DELIVERED);
        transitions.get(OUT_FOR_DELIVERY).add(DELIVERY_FAILED);
        transitions.get(DELIVERY_FAILED).add(OUT_FOR_DELIVERY);
        transitions.get(DELIVERY_FAILED).add(RETURNED);
        transitions.replaceAll((status, targets) -> Collections.unmodifiableSet(targets));
        return Collections.unmodifiableMap(transitions);
    }

    /** Statuts accessibles depuis ce statut (ensemble vide pour un statut terminal). */
    public Set<ParcelStatus> allowedTransitions() {
        return ALLOWED_TRANSITIONS.get(this);
    }

    /** Indique si la transition de ce statut vers {@code target} est autorisée. */
    public boolean canTransitionTo(ParcelStatus target) {
        return allowedTransitions().contains(target);
    }

    /** Un statut est terminal s'il n'admet aucune transition sortante. */
    public boolean isTerminal() {
        return allowedTransitions().isEmpty();
    }
}
