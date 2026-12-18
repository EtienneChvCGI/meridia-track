package com.meridiatrack.route;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.meridiatrack.route.dto.CreateRouteRequest;
import com.meridiatrack.route.dto.RouteResponse;

import jakarta.validation.Valid;

/**
 * Points d'entrée HTTP des tournées : mapping, validation des entrées et conversion DTO uniquement.
 * Les règles métier sont dans {@link RouteService} ; les erreurs sont traduites par
 * {@link com.meridiatrack.common.GlobalExceptionHandler} (un id non numérique donne un 400).
 */
@RestController
@RequestMapping("/api/routes")
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @PostMapping
    public ResponseEntity<RouteResponse> create(@Valid @RequestBody CreateRouteRequest request) {
        RouteResponse created = routeService.create(request);
        return ResponseEntity.created(URI.create("/api/routes/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    public RouteResponse getById(@PathVariable Long id) {
        return routeService.getById(id);
    }
}
