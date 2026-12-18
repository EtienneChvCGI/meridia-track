package com.meridiatrack.parcel;

import static com.meridiatrack.parcel.ParcelStatus.CANCELLED;
import static com.meridiatrack.parcel.ParcelStatus.CREATED;
import static com.meridiatrack.parcel.ParcelStatus.DELIVERED;
import static com.meridiatrack.parcel.ParcelStatus.DELIVERY_FAILED;
import static com.meridiatrack.parcel.ParcelStatus.IN_TRANSIT;
import static com.meridiatrack.parcel.ParcelStatus.OUT_FOR_DELIVERY;
import static com.meridiatrack.parcel.ParcelStatus.RETURNED;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * US-05 C1 et C2 : liste des statuts, statuts terminaux et table des transitions de {@link ParcelStatus}.
 * Les valeurs attendues sont écrites en dur (recopiées des critères), indépendamment de la table testée.
 */
class ParcelStatusTest {

    /** Les 7 transitions autorisées par US-05 C2, au format « DEPART->ARRIVEE ». */
    static final Set<String> EXPECTED_ALLOWED_TRANSITIONS = Set.of(
            "CREATED->IN_TRANSIT",
            "CREATED->CANCELLED",
            "IN_TRANSIT->OUT_FOR_DELIVERY",
            "OUT_FOR_DELIVERY->DELIVERED",
            "OUT_FOR_DELIVERY->DELIVERY_FAILED",
            "DELIVERY_FAILED->OUT_FOR_DELIVERY",
            "DELIVERY_FAILED->RETURNED");

    static boolean isExpectedAllowed(ParcelStatus from, ParcelStatus to) {
        return EXPECTED_ALLOWED_TRANSITIONS.contains(from + "->" + to);
    }

    @Test
    @DisplayName("US-05 C1 : les statuts sont exactement les 7 statuts du critère, dans cet ordre")
    void values_areExactlyTheSevenStatuses() {
        // When
        List<String> names = Arrays.stream(ParcelStatus.values()).map(Enum::name).toList();

        // Then
        assertThat(names).containsExactly("CREATED", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED",
                "DELIVERY_FAILED", "RETURNED", "CANCELLED");
    }

    @Test
    @DisplayName("US-05 C1 : les statuts terminaux sont exactement DELIVERED, RETURNED et CANCELLED")
    void isTerminal_onlyDeliveredReturnedCancelled() {
        // When
        Set<ParcelStatus> terminals = Arrays.stream(ParcelStatus.values())
                .filter(ParcelStatus::isTerminal)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(ParcelStatus.class)));

        // Then
        assertThat(terminals).containsExactlyInAnyOrder(DELIVERED, RETURNED, CANCELLED);
        assertThat(DELIVERED.allowedTransitions()).isEmpty();
        assertThat(RETURNED.allowedTransitions()).isEmpty();
        assertThat(CANCELLED.allowedTransitions()).isEmpty();
    }

    @Test
    @DisplayName("US-05 C2 : canTransitionTo accepte exactement les 7 transitions du critère (sur les 49 couples)")
    void canTransitionTo_acceptsExactlyTheSevenTransitions() {
        // When
        Set<String> accepted = new HashSet<>();
        for (ParcelStatus from : ParcelStatus.values()) {
            for (ParcelStatus to : ParcelStatus.values()) {
                if (from.canTransitionTo(to)) {
                    accepted.add(from + "->" + to);
                }
            }
        }

        // Then
        assertThat(accepted).hasSize(7).isEqualTo(EXPECTED_ALLOWED_TRANSITIONS);
    }

    @Test
    @DisplayName("US-05 C2 : allowedTransitions renvoie, pour chaque statut, les arrivées autorisées du critère")
    void allowedTransitions_matchCriterionForEachStatus() {
        assertThat(CREATED.allowedTransitions()).containsExactlyInAnyOrder(IN_TRANSIT, CANCELLED);
        assertThat(IN_TRANSIT.allowedTransitions()).containsExactly(OUT_FOR_DELIVERY);
        assertThat(OUT_FOR_DELIVERY.allowedTransitions()).containsExactlyInAnyOrder(DELIVERED, DELIVERY_FAILED);
        assertThat(DELIVERY_FAILED.allowedTransitions()).containsExactlyInAnyOrder(OUT_FOR_DELIVERY, RETURNED);
    }

    @Test
    @DisplayName("US-06 C3 : aucune transition d'un statut vers lui-même n'est autorisée")
    void canTransitionTo_sameStatus_neverAllowed() {
        for (ParcelStatus status : ParcelStatus.values()) {
            assertThat(status.canTransitionTo(status)).as("%s -> %s", status, status).isFalse();
        }
    }
}
