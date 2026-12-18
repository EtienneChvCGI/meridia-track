package com.meridiatrack.backlogmcp.backlog;

import java.util.List;
import java.util.Map;

/**
 * Résumé de l'avancement d'un sprint.
 */
public record SprintSummary(
        String sprint,
        int totalStories,
        Map<String, Long> storiesByStatus,
        int totalPoints,
        int donePoints,
        int completionPercent,
        List<String> blockedStories,
        List<StoryLine> stories) {

    public record StoryLine(String id, String title, String status, String priority, Integer complexity) {
    }
}
