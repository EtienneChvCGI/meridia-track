package com.meridiatrack.backlogmcp.backlog.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * User Story du Product Backlog.
 *
 * @param description « En tant que ..., je souhaite ..., afin de ... »
 * @param complexity  estimation indicative (suite de Fibonacci)
 * @param sprint      sprint cible (ex. sprint-1) ou null
 */
public record Story(
        String id,
        String title,
        String description,
        List<String> acceptanceCriteria,
        Priority priority,
        Integer complexity,
        StoryStatus status,
        String sprint,
        Verification verification,
        List<StatusChange> history) {

    public Story {
        acceptanceCriteria = acceptanceCriteria == null ? List.of()
                : acceptanceCriteria.stream().filter(Objects::nonNull).toList();
        history = history == null ? List.of() : history.stream().filter(Objects::nonNull).toList();
        status = status == null ? StoryStatus.TODO : status;
    }

    public Story withStatus(StoryStatus newStatus, Verification newVerification, StatusChange change) {
        List<StatusChange> newHistory = new ArrayList<>(history);
        newHistory.add(change);
        return new Story(id, title, description, acceptanceCriteria, priority, complexity,
                newStatus, sprint, newVerification, newHistory);
    }
}
