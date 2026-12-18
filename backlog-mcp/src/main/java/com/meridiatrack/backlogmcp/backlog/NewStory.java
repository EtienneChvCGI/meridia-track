package com.meridiatrack.backlogmcp.backlog;

import java.util.List;

/**
 * Paramètres bruts de création d'une User Story, avant validation.
 */
public record NewStory(
        String id,
        String title,
        String asA,
        String iWant,
        String soThat,
        List<String> acceptanceCriteria,
        String priority,
        Integer complexity,
        String sprint) {
}
