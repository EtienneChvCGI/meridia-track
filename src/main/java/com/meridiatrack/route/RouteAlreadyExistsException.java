package com.meridiatrack.route;

import java.time.LocalDate;

import com.meridiatrack.common.BusinessRuleViolationException;

/**
 * Le livreur a déjà une tournée à la date demandée (409).
 */
public class RouteAlreadyExistsException extends BusinessRuleViolationException {

    public RouteAlreadyExistsException(Long courierId, LocalDate routeDate) {
        super("Une tournée existe déjà pour le livreur " + courierId + " à la date " + routeDate);
    }
}
