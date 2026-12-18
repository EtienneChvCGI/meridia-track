package com.meridiatrack.backlogmcp.backlog.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Contenu du fichier backlog/product-backlog.json.
 */
public record Backlog(String project, List<Story> stories) {

    public static final String PROJECT_NAME = "MéridiaTrack";

    public Backlog {
        project = project == null ? PROJECT_NAME : project;
        stories = stories == null ? List.of() : stories.stream().filter(Objects::nonNull).toList();
    }

    public static Backlog empty() {
        return new Backlog(PROJECT_NAME, List.of());
    }

    public Backlog withStory(Story story) {
        List<Story> updated = new ArrayList<>(stories);
        updated.add(story);
        return new Backlog(project, updated);
    }

    public Backlog replaceStory(Story story) {
        return new Backlog(project, stories.stream()
                .map(existing -> existing.id().equals(story.id()) ? story : existing)
                .toList());
    }
}
