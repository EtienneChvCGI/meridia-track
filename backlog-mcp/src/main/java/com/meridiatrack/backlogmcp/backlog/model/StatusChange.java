package com.meridiatrack.backlogmcp.backlog.model;

/**
 * Trace d'un changement de statut d'une User Story.
 *
 * @param at horodatage ISO-8601
 */
public record StatusChange(StoryStatus from, StoryStatus to, String at, String comment) {
}
