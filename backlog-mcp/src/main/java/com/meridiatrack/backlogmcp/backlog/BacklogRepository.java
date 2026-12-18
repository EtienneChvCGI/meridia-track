package com.meridiatrack.backlogmcp.backlog;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

import com.meridiatrack.backlogmcp.backlog.model.Backlog;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Stockage du backlog dans un fichier JSON local. Écriture atomique (fichier temporaire puis déplacement).
 */
public class BacklogRepository {

    private final Path file;
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public BacklogRepository(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public Path file() {
        return file;
    }

    public synchronized Backlog load() {
        if (!Files.exists(file)) {
            return Backlog.empty();
        }
        try {
            return mapper.readValue(file.toFile(), Backlog.class);
        } catch (JacksonException e) {
            throw new BacklogException("Fichier backlog illisible (" + file + ") : " + e.getOriginalMessage(), e);
        }
    }

    public synchronized void save(Backlog backlog) {
        try {
            Path dir = file.getParent();
            Files.createDirectories(dir);
            Path tmp = Files.createTempFile(dir, ".product-backlog", ".tmp");
            try {
                mapper.writeValue(tmp.toFile(), backlog);
                move(tmp);
            } finally {
                Files.deleteIfExists(tmp);
            }
        } catch (IOException | JacksonException e) {
            throw new BacklogException("Écriture du backlog impossible (" + file + ") : " + e.getMessage(), e);
        }
    }

    private void move(Path tmp) throws IOException {
        try {
            Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
