package com.meridiatrack.parcel;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.meridiatrack.parcel.dto.CreateParcelRequest;
import com.meridiatrack.parcel.dto.ParcelResponse;
import com.meridiatrack.parcel.dto.TrackingEventResponse;
import com.meridiatrack.parcel.dto.UpdateStatusRequest;

import jakarta.validation.Valid;

/**
 * Points d'entrée HTTP des colis : mapping, validation des entrées et conversion DTO uniquement.
 * Les règles métier sont dans {@link ParcelService} ; les erreurs sont traduites par
 * {@link com.meridiatrack.common.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/parcels")
public class ParcelController {

    private final ParcelService parcelService;

    public ParcelController(ParcelService parcelService) {
        this.parcelService = parcelService;
    }

    @PostMapping
    public ResponseEntity<ParcelResponse> create(@Valid @RequestBody CreateParcelRequest request) {
        ParcelResponse created = parcelService.create(request);
        return ResponseEntity.created(URI.create("/api/parcels/" + created.trackingNumber())).body(created);
    }

    @GetMapping("/{trackingNumber}")
    public ParcelResponse getByTrackingNumber(@PathVariable @ValidTrackingNumber String trackingNumber) {
        return parcelService.getByTrackingNumber(trackingNumber);
    }

    @PatchMapping("/{trackingNumber}/status")
    public ParcelResponse changeStatus(@PathVariable @ValidTrackingNumber String trackingNumber,
            @Valid @RequestBody UpdateStatusRequest request) {
        return parcelService.changeStatus(trackingNumber, request.status(), request.comment());
    }

    @GetMapping("/{trackingNumber}/history")
    public List<TrackingEventResponse> getHistory(@PathVariable @ValidTrackingNumber String trackingNumber) {
        return parcelService.getHistory(trackingNumber);
    }
}
