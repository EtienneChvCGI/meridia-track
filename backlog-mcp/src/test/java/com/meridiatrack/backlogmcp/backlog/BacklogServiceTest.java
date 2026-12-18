package com.meridiatrack.backlogmcp.backlog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.meridiatrack.backlogmcp.backlog.model.Priority;
import com.meridiatrack.backlogmcp.backlog.model.Story;
import com.meridiatrack.backlogmcp.backlog.model.StoryStatus;

class BacklogServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-18T09:00:00Z"), ZoneOffset.UTC);

    @TempDir
    Path tempDir;

    private Path file;
    private BacklogService service;

    @BeforeEach
    void setUp() {
        file = tempDir.resolve("backlog/product-backlog.json");
        service = new BacklogService(new BacklogRepository(file), CLOCK);
    }

    private NewStory story(String id, String sprint, String... criteria) {
        return new NewStory(id, "Créer un colis", "opérateur logistique", "créer un colis",
                "suivre son acheminement", List.of(criteria), "high", 3, sprint);
    }

    private Story createDefault(String id) {
        return service.createStory(story(id, "sprint-1",
                "Étant donné des données valides, le colis est créé",
                "Étant donné un poids nul, la création est refusée"));
    }

    @Test
    @DisplayName("Création : la story est persistée au statut TODO avec une description normalisée")
    void createStory_valid_persistedAsTodo() {
        Story created = service.createStory(new NewStory(null, "Créer un colis", "En tant que opérateur logistique",
                "je souhaite créer un colis.", "afin de suivre son acheminement", List.of("Le colis est enregistré en base"),
                "HIGH", 3, "Sprint-1"));

        assertThat(created.id()).isEqualTo("US-01");
        assertThat(created.status()).isEqualTo(StoryStatus.TODO);
        assertThat(created.priority()).isEqualTo(Priority.HIGH);
        assertThat(created.sprint()).isEqualTo("sprint-1");
        assertThat(created.description())
                .isEqualTo("En tant que opérateur logistique, je souhaite créer un colis, afin de suivre son acheminement.");
        assertThat(created.history()).hasSize(1);
        assertThat(Files.exists(file)).isTrue();
        assertThat(service.listStories(null, null)).extracting(Story::id).containsExactly("US-01");
    }

    @Test
    @DisplayName("Création : identifiant généré à la suite du plus grand existant")
    void createStory_withoutId_generatesNextId() {
        createDefault("US-07");

        assertThat(createDefault(null).id()).isEqualTo("US-08");
    }

    @Test
    @DisplayName("Création : un identifiant déjà utilisé est refusé")
    void createStory_duplicateId_rejected() {
        createDefault("US-01");

        assertThatThrownBy(() -> createDefault("us-01"))
                .isInstanceOf(BacklogException.class).hasMessageContaining("existe déjà");
    }

    @Test
    @DisplayName("Création : paramètres invalides refusés (id, priorité, complexité, sprint, critères)")
    void createStory_invalidParameters_rejected() {
        String c = "Critère d'acceptation vérifiable";
        assertThatThrownBy(() -> service.createStory(story("STORY-1", null, c)))
                .hasMessageContaining("Identifiant de User Story invalide");
        assertThatThrownBy(() -> service.createStory(new NewStory(null, "Titre", "rôle", "besoin", "bénéfice",
                List.of(c), "URGENT", 3, null))).hasMessageContaining("Priorité invalide");
        assertThatThrownBy(() -> service.createStory(new NewStory(null, "Titre", "rôle", "besoin", "bénéfice",
                List.of(c), "LOW", 4, null))).hasMessageContaining("Complexité invalide");
        assertThatThrownBy(() -> service.createStory(story(null, "sprint-x", c)))
                .hasMessageContaining("Identifiant de sprint invalide");
        assertThatThrownBy(() -> service.createStory(story(null, null)))
                .hasMessageContaining("Au moins un critère");
        assertThat(service.listStories(null, null)).isEmpty();
    }

    @Test
    @DisplayName("Statut : une valeur hors liste est refusée")
    void updateStatus_unknownStatus_rejected() {
        createDefault("US-01");

        assertThatThrownBy(() -> service.updateStoryStatus("US-01", "FINISHED", null, null, null))
                .hasMessageContaining("Statut invalide");
    }

    @Test
    @DisplayName("Statut : DONE refusé si la story n'est pas IN_REVIEW")
    void updateStatus_doneFromInProgress_rejected() {
        createDefault("US-01");
        service.updateStoryStatus("US-01", "IN_PROGRESS", null, null, null);

        assertThatThrownBy(() -> service.updateStoryStatus("US-01", "DONE", null, 2, "mvn clean test OK, 12 tests"))
                .hasMessageContaining("depuis IN_REVIEW");
    }

    @Test
    @DisplayName("Statut : DONE refusé si tous les critères ne sont pas vérifiés ou sans preuve")
    void updateStatus_doneWithoutFullVerification_rejected() {
        createDefault("US-01");
        service.updateStoryStatus("US-01", "IN_REVIEW", null, null, null);

        assertThatThrownBy(() -> service.updateStoryStatus("US-01", "DONE", null, 1, "mvn clean test OK, 12 tests"))
                .hasMessageContaining("2 critères");
        assertThatThrownBy(() -> service.updateStoryStatus("US-01", "DONE", null, 2, " "))
                .hasMessageContaining("evidence");
        assertThat(service.listStories("IN_REVIEW", null)).hasSize(1);
    }

    @Test
    @DisplayName("Statut : DONE accepté depuis IN_REVIEW avec critères vérifiés et preuve")
    void updateStatus_doneWithVerification_accepted() {
        createDefault("US-01");
        service.updateStoryStatus("US-01", "IN_REVIEW", null, null, null);

        Story done = service.updateStoryStatus("US-01", "done", "Revue OK", 2, "mvn clean test OK, ParcelServiceTest");

        assertThat(done.status()).isEqualTo(StoryStatus.DONE);
        assertThat(done.verification().verifiedCriteria()).isEqualTo(2);
        assertThat(done.verification().verifiedAt()).isEqualTo("2026-12-18T09:00Z");
        assertThat(done.history()).hasSize(3);
    }

    @Test
    @DisplayName("Statut : BLOCKED et réouverture d'une story DONE exigent un commentaire")
    void updateStatus_blockedOrReopenWithoutComment_rejected() {
        createDefault("US-01");
        assertThatThrownBy(() -> service.updateStoryStatus("US-01", "BLOCKED", null, null, null))
                .hasMessageContaining("BLOCKED exige un commentaire");

        service.updateStoryStatus("US-01", "IN_REVIEW", null, null, null);
        service.updateStoryStatus("US-01", "DONE", null, 2, "mvn clean test OK, ParcelServiceTest");
        assertThatThrownBy(() -> service.updateStoryStatus("US-01", "IN_PROGRESS", null, null, null))
                .hasMessageContaining("réouverture");

        Story reopened = service.updateStoryStatus("US-01", "IN_PROGRESS", "Anomalie trouvée en review", null, null);
        assertThat(reopened.verification()).isNull();
    }

    @Test
    @DisplayName("Statut : story inconnue refusée")
    void updateStatus_unknownStory_rejected() {
        assertThatThrownBy(() -> service.updateStoryStatus("US-99", "IN_PROGRESS", null, null, null))
                .hasMessageContaining("introuvable");
    }

    @Test
    @DisplayName("Résumé de sprint : comptage par statut, points et avancement")
    void sprintSummary_countsStatusesAndPoints() {
        createDefault("US-01");
        createDefault("US-02");
        service.createStory(story("US-03", "sprint-2", "Critère d'un autre sprint"));
        service.updateStoryStatus("US-01", "IN_REVIEW", null, null, null);
        service.updateStoryStatus("US-01", "DONE", null, 2, "mvn clean test OK, ParcelServiceTest");
        service.updateStoryStatus("US-02", "BLOCKED", "Dépendance US-01", null, null);

        SprintSummary summary = service.sprintSummary("sprint-1");

        assertThat(summary.totalStories()).isEqualTo(2);
        assertThat(summary.storiesByStatus()).containsEntry("DONE", 1L).containsEntry("BLOCKED", 1L).containsEntry("TODO", 0L);
        assertThat(summary.totalPoints()).isEqualTo(6);
        assertThat(summary.donePoints()).isEqualTo(3);
        assertThat(summary.completionPercent()).isEqualTo(50);
        assertThat(summary.blockedStories()).containsExactly("US-02");
    }

    @Test
    @DisplayName("Lecture : un fichier JSON invalide produit une erreur explicite")
    void listStories_corruptedFile_explicitError() throws Exception {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "{ pas du json");

        assertThatThrownBy(() -> service.listStories(null, null))
                .isInstanceOf(BacklogException.class).hasMessageContaining("illisible");
    }
}
