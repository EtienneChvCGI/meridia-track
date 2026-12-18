package com.meridiatrack.backlogmcp.backlog.model;

/**
 * Preuve de vérification des critères d'acceptation, exigée pour passer une User Story en DONE.
 *
 * @param verifiedCriteria nombre de critères d'acceptation vérifiés
 * @param evidence         référence aux résultats (rapport de tests, tests couvrant les critères)
 * @param verifiedAt       horodatage ISO-8601
 */
public record Verification(int verifiedCriteria, String evidence, String verifiedAt) {
}
