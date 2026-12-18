package com.meridiatrack.backlogmcp.mcp;

import java.util.List;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import com.meridiatrack.backlogmcp.backlog.BacklogService;
import com.meridiatrack.backlogmcp.backlog.NewStory;
import com.meridiatrack.backlogmcp.backlog.SprintSummary;
import com.meridiatrack.backlogmcp.backlog.model.Story;

/**
 * Outils MCP exposés aux agents. Aucune logique ici : tout est délégué au BacklogService.
 * La restriction par agent est assurée par la liste "tools" de chaque agent (.claude/agents).
 */
@Component
public class BacklogTools {

    private final BacklogService service;

    public BacklogTools(BacklogService service) {
        this.service = service;
    }

    @McpTool(name = "list_stories",
            description = "Lister les User Stories du Product Backlog MéridiaTrack, avec leurs critères d'acceptation, "
                    + "priorité, complexité, statut, sprint et historique. Filtres optionnels par statut et par sprint.")
    public List<Story> listStories(
            @McpToolParam(required = false, description = "Filtre par statut : TODO, IN_PROGRESS, IN_REVIEW, DONE, BLOCKED")
            String status,
            @McpToolParam(required = false, description = "Filtre par sprint, ex. sprint-1")
            String sprint) {
        return service.listStories(status, sprint);
    }

    @McpTool(name = "create_story",
            description = "Créer une User Story (réservé au product-owner). La description est construite au format "
                    + "« En tant que ..., je souhaite ..., afin de ... ». Statut initial : TODO.")
    public Story createStory(
            @McpToolParam(required = false, description = "Identifiant US-01, US-02... Généré automatiquement si absent. Doit être unique.")
            String id,
            @McpToolParam(description = "Titre court (3 à 120 caractères)")
            String title,
            @McpToolParam(description = "Rôle de l'utilisateur, ex. « opérateur logistique »")
            String asA,
            @McpToolParam(description = "Besoin, ex. « créer un colis »")
            String iWant,
            @McpToolParam(description = "Bénéfice attendu, ex. « suivre son acheminement »")
            String soThat,
            @McpToolParam(description = "Critères d'acceptation vérifiables (1 à 15), idéalement Given / When / Then")
            List<String> acceptanceCriteria,
            @McpToolParam(description = "Priorité : HIGH, MEDIUM ou LOW")
            String priority,
            @McpToolParam(description = "Complexité indicative : 1, 2, 3, 5, 8 ou 13")
            Integer complexity,
            @McpToolParam(required = false, description = "Sprint cible, ex. sprint-1")
            String sprint) {
        return service.createStory(new NewStory(id, title, asA, iWant, soThat, acceptanceCriteria,
                priority, complexity, sprint));
    }

    @McpTool(name = "update_story_status",
            description = "Modifier le statut d'une User Story (réservé au scrum-master). Statuts : TODO, IN_PROGRESS, "
                    + "IN_REVIEW, DONE, BLOCKED. DONE n'est accepté que depuis IN_REVIEW, avec criteriaVerified égal "
                    + "au nombre de critères d'acceptation et une preuve (evidence). BLOCKED et la réouverture d'une "
                    + "story DONE exigent un commentaire.")
    public Story updateStoryStatus(
            @McpToolParam(description = "Identifiant de la User Story, ex. US-01")
            String storyId,
            @McpToolParam(description = "Nouveau statut : TODO, IN_PROGRESS, IN_REVIEW, DONE ou BLOCKED")
            String status,
            @McpToolParam(required = false, description = "Commentaire (obligatoire pour BLOCKED et pour rouvrir une story DONE)")
            String comment,
            @McpToolParam(required = false, description = "Pour DONE : nombre de critères d'acceptation vérifiés par dev-tests")
            Integer criteriaVerified,
            @McpToolParam(required = false, description = "Pour DONE : preuve de vérification (résultat de mvn clean test, tests couvrant chaque critère)")
            String evidence) {
        return service.updateStoryStatus(storyId, status, comment, criteriaVerified, evidence);
    }

    @McpTool(name = "sprint_summary",
            description = "Résumé de l'avancement d'un sprint : nombre de User Stories par statut, points réalisés, "
                    + "pourcentage d'avancement et User Stories bloquées.")
    public SprintSummary sprintSummary(
            @McpToolParam(description = "Identifiant du sprint, ex. sprint-1")
            String sprintId) {
        return service.sprintSummary(sprintId);
    }
}
