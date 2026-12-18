package com.meridiatrack.parcel;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackingEventRepository extends JpaRepository<TrackingEvent, Long> {

    /** Historique d'un colis, trié par instant croissant puis par ordre d'enregistrement (id croissant). */
    List<TrackingEvent> findByParcelOrderByOccurredAtAscIdAsc(Parcel parcel);
}
