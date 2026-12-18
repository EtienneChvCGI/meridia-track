package com.meridiatrack.backlogmcp.backlog;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.meridiatrack.backlogmcp.backlog.model.Backlog;
import com.meridiatrack.backlogmcp.backlog.model.Priority;
import com.meridiatrack.backlogmcp.backlog.model.StatusChange;
import com.meridiatrack.backlogmcp.backlog.model.Story;
import com.meridiatrack.backlogmcp.backlog.model.StoryStatus;
import com.meridiatrack.backlogmcp.backlog.model.Verification;

/**
 * Règles du Product Backlog : validation systématique des paramètres et garde-fous du workflow Scrum.
 */
@Service
public class BacklogService {

    static final Pattern STORY_ID = Pattern.compile("^US-(\\d{2,3})$");
    static final Pattern SPRINT_ID = Pattern.compile("^sprint-[1-9]\\d{0,2}$");
    static final Set<Integer> ALLOWED_COMPLEXITY = Set.of(1, 2, 3, 5, 8, 13);
    static final int MAX_CRITERIA = 15;
    static final int MIN_EVIDENCE_LENGTH = 10;

    private static final Pattern LEADING_PREFIX = Pattern.compile(
            "^(en tant qu[e']\\s*|je souhaite\\s+|afin de\\s+|afin d'\\s*)", Pattern.CASE_INSENSITIVE);

    private final BacklogRepository repository;
    private final Clock clock;

    public BacklogService(BacklogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public List<Story> listStories(String status, String sprint) {
        StoryStatus statusFilter = isBlank(status) ? null : parseStatus(status);
        String sprintFilter = isBlank(sprint) ? null : parseSprint(sprint);
        return repository.load().stories().stream()
                .filter(story -> statusFilter == null || story.status() == statusFilter)
                .filter(story -> sprintFilter == null || sprintFilter.equals(story.sprint()))
                .toList();
    }

    public synchronized Story createStory(NewStory request) {
        Backlog backlog = repository.load();

        String id = isBlank(request.id()) ? nextId(backlog) : parseStoryId(request.id());
        if (findStory(backlog, id) != null) {
            throw new BacklogException("L'identifiant " + id + " existe déjà dans le backlog.");
        }

        String title = text("title", request.title(), 3, 120);
        String asA = stripPrefix(text("asA", request.asA(), 3, 300));
        String iWant = stripPrefix(text("iWant", request.iWant(), 3, 300));
        String soThat = stripPrefix(text("soThat", request.soThat(), 3, 300));
        String description = "En tant que " + asA + ", je souhaite " + iWant + ", afin de " + soThat + ".";

        List<String> criteria = criteria(request.acceptanceCriteria());
        Priority priority = parsePriority(request.priority());
        int complexity = parseComplexity(request.complexity());
        String sprint = isBlank(request.sprint()) ? null : parseSprint(request.sprint());

        StatusChange creation = new StatusChange(null, StoryStatus.TODO, now(), "Création de la User Story");
        Story story = new Story(id, title, description, criteria, priority, complexity,
                StoryStatus.TODO, sprint, null, List.of(creation));
        repository.save(backlog.withStory(story));
        return story;
    }

    public synchronized Story updateStoryStatus(String storyId, String status, String comment,
                                                Integer criteriaVerified, String evidence) {
        String id = parseStoryId(storyId);
        StoryStatus target = parseStatus(status);
        String cleanComment = isBlank(comment) ? null : text("comment", comment, 1, 500);

        Backlog backlog = repository.load();
        Story story = findStory(backlog, id);
        if (story == null) {
            throw new BacklogException("User Story " + id + " introuvable.");
        }
        StoryStatus current = story.status();
        if (current == target) {
            throw new BacklogException("La User Story " + id + " est déjà au statut " + target + ".");
        }
        if (target == StoryStatus.BLOCKED && cleanComment == null) {
            throw new BacklogException("Le passage en BLOCKED exige un commentaire décrivant le blocage.");
        }
        if (current == StoryStatus.DONE && cleanComment == null) {
            throw new BacklogException("La réouverture d'une User Story DONE exige un commentaire justificatif.");
        }

        Verification verification = story.verification();
        if (target == StoryStatus.DONE) {
            verification = verifyDone(story, criteriaVerified, evidence);
        } else if (current == StoryStatus.DONE) {
            verification = null;
        }

        Story updated = story.withStatus(target, verification, new StatusChange(current, target, now(), cleanComment));
        repository.save(backlog.replaceStory(updated));
        return updated;
    }

    public SprintSummary sprintSummary(String sprintId) {
        String sprint = parseSprint(sprintId);
        List<Story> stories = listStories(null, sprint);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (StoryStatus status : StoryStatus.values()) {
            byStatus.put(status.name(), stories.stream().filter(s -> s.status() == status).count());
        }
        int totalPoints = stories.stream().mapToInt(BacklogService::points).sum();
        int donePoints = stories.stream().filter(s -> s.status() == StoryStatus.DONE)
                .mapToInt(BacklogService::points).sum();
        int completion = totalPoints == 0 ? 0 : Math.round(donePoints * 100f / totalPoints);
        List<String> blocked = stories.stream().filter(s -> s.status() == StoryStatus.BLOCKED)
                .map(Story::id).toList();
        List<SprintSummary.StoryLine> lines = stories.stream()
                .map(s -> new SprintSummary.StoryLine(s.id(), s.title(), s.status().name(),
                        s.priority() == null ? null : s.priority().name(), s.complexity()))
                .toList();

        return new SprintSummary(sprint, stories.size(), byStatus, totalPoints, donePoints, completion, blocked, lines);
    }

    private Verification verifyDone(Story story, Integer criteriaVerified, String evidence) {
        if (story.status() != StoryStatus.IN_REVIEW) {
            throw new BacklogException("Une User Story ne passe en DONE que depuis IN_REVIEW (revue qualité). "
                    + "Statut actuel de " + story.id() + " : " + story.status() + ".");
        }
        int expected = story.acceptanceCriteria().size();
        if (expected == 0) {
            throw new BacklogException("La User Story " + story.id() + " n'a aucun critère d'acceptation : "
                    + "impossible de la déclarer DONE.");
        }
        if (criteriaVerified == null || criteriaVerified != expected) {
            throw new BacklogException("DONE refusé : les " + expected + " critères d'acceptation de " + story.id()
                    + " doivent être vérifiés (criteriaVerified reçu : " + criteriaVerified + ").");
        }
        if (isBlank(evidence) || evidence.strip().length() < MIN_EVIDENCE_LENGTH) {
            throw new BacklogException("DONE refusé : le paramètre evidence doit référencer la preuve de vérification "
                    + "(résultat de mvn clean test, tests couvrant les critères).");
        }
        return new Verification(expected, text("evidence", evidence, MIN_EVIDENCE_LENGTH, 2000), now());
    }

    private String nextId(Backlog backlog) {
        int max = backlog.stories().stream()
                .map(story -> STORY_ID.matcher(story.id() == null ? "" : story.id()))
                .filter(Matcher::matches)
                .mapToInt(matcher -> Integer.parseInt(matcher.group(1)))
                .max().orElse(0);
        return String.format(Locale.ROOT, "US-%02d", max + 1);
    }

    private static Story findStory(Backlog backlog, String id) {
        return backlog.stories().stream().filter(s -> id.equals(s.id())).findFirst().orElse(null);
    }

    private static int points(Story story) {
        return story.complexity() == null ? 0 : story.complexity();
    }

    private static String parseStoryId(String value) {
        String id = isBlank(value) ? "" : value.strip().toUpperCase(Locale.ROOT);
        if (!STORY_ID.matcher(id).matches()) {
            throw new BacklogException("Identifiant de User Story invalide : '" + value + "' (format attendu : US-01).");
        }
        return id;
    }

    private static String parseSprint(String value) {
        String sprint = isBlank(value) ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (!SPRINT_ID.matcher(sprint).matches()) {
            throw new BacklogException("Identifiant de sprint invalide : '" + value + "' (format attendu : sprint-1).");
        }
        return sprint;
    }

    private static StoryStatus parseStatus(String value) {
        return parseEnum(StoryStatus.class, value, "Statut");
    }

    private static Priority parsePriority(String value) {
        return parseEnum(Priority.class, value, "Priorité");
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value, String label) {
        String allowed = Arrays.stream(type.getEnumConstants()).map(Enum::name).collect(Collectors.joining(", "));
        if (isBlank(value)) {
            throw new BacklogException(label + " obligatoire. Valeurs autorisées : " + allowed + ".");
        }
        try {
            return Enum.valueOf(type, value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BacklogException(label + " invalide : '" + value + "'. Valeurs autorisées : " + allowed + ".");
        }
    }

    private static int parseComplexity(Integer value) {
        if (value == null || !ALLOWED_COMPLEXITY.contains(value)) {
            throw new BacklogException("Complexité invalide : " + value + ". Valeurs autorisées : 1, 2, 3, 5, 8, 13.");
        }
        return value;
    }

    private static List<String> criteria(List<String> values) {
        if (values == null || values.isEmpty()) {
            throw new BacklogException("Au moins un critère d'acceptation vérifiable est obligatoire.");
        }
        if (values.size() > MAX_CRITERIA) {
            throw new BacklogException("Trop de critères d'acceptation (" + values.size() + ", maximum " + MAX_CRITERIA + ").");
        }
        return values.stream().map(c -> text("acceptanceCriteria", c, 10, 500)).toList();
    }

    private static String text(String field, String value, int min, int max) {
        if (isBlank(value)) {
            throw new BacklogException("Le champ " + field + " est obligatoire.");
        }
        String cleaned = value.strip().replaceAll("\\s+", " ");
        if (cleaned.chars().anyMatch(Character::isISOControl)) {
            throw new BacklogException("Le champ " + field + " contient des caractères de contrôle.");
        }
        if (cleaned.length() < min || cleaned.length() > max) {
            throw new BacklogException("Le champ " + field + " doit contenir entre " + min + " et " + max + " caractères.");
        }
        return cleaned;
    }

    private static String stripPrefix(String value) {
        String result = LEADING_PREFIX.matcher(value).replaceFirst("");
        return result.replaceAll("[\\s.,;]+$", "");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String now() {
        return OffsetDateTime.now(clock).withNano(0).toString();
    }
}
