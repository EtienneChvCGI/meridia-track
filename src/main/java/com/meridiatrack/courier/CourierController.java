package com.meridiatrack.courier;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.meridiatrack.courier.dto.CourierResponse;
import com.meridiatrack.courier.dto.CreateCourierRequest;

import jakarta.validation.Valid;

/**
 * Points d'entrée HTTP des livreurs : mapping, validation des entrées et conversion DTO uniquement.
 * Les règles métier sont dans {@link CourierService} ; les erreurs sont traduites par
 * {@link com.meridiatrack.common.GlobalExceptionHandler} (un id non numérique donne un 400).
 */
@RestController
@RequestMapping("/api/couriers")
public class CourierController {

    private final CourierService courierService;

    public CourierController(CourierService courierService) {
        this.courierService = courierService;
    }

    @PostMapping
    public ResponseEntity<CourierResponse> create(@Valid @RequestBody CreateCourierRequest request) {
        CourierResponse created = courierService.create(request);
        return ResponseEntity.created(URI.create("/api/couriers/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public CourierResponse getById(@PathVariable Long id) {
        return courierService.getById(id);
    }
}
