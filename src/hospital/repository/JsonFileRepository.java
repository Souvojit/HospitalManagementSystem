package hospital.repository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

/** Generic repository that synchronizes in-memory records with a JSON file. */
public class JsonFileRepository<T, ID> extends InMemoryRepository<T, ID> {
    private final Path filePath;
    private final Function<T, Map<String, Object>> serializer;
    private final Function<Map<String, String>, T> deserializer;

    public JsonFileRepository(
            Path filePath,
            Function<T, ID> idExtractor,
            Function<T, Map<String, Object>> serializer,
            Function<Map<String, String>, T> deserializer) {
        super(idExtractor);
        this.filePath = Objects.requireNonNull(filePath, "File path cannot be null.");
        this.serializer = Objects.requireNonNull(serializer, "Serializer cannot be null.");
        this.deserializer = Objects.requireNonNull(deserializer, "Deserializer cannot be null.");
        loadFromFile();
    }

    @Override public void save(T entity) {
        super.save(entity);
        persistToFile();
    }

    @Override public void update(ID id, T entity) {
        super.update(id, entity);
        persistToFile();
    }

    @Override public void delete(ID id) {
        super.delete(id);
        persistToFile();
    }

    private void loadFromFile() {
        if (Files.notExists(filePath)) return;
        try {
            String content = Files.readString(filePath, StandardCharsets.UTF_8);
            for (Map<String, String> row : JsonCodec.parseObjectArray(content)) {
                super.save(deserializer.apply(row));
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to read repository file: " + filePath, ex);
        }
    }

    private void persistToFile() {
        try {
            Path parent = filePath.getParent();
            if (parent != null) Files.createDirectories(parent);
            List<Map<String, Object>> serialized = new ArrayList<>();
            for (T item : findAll()) {
                serialized.add(serializer.apply(item));
            }
            Files.writeString(filePath, JsonCodec.toJsonArray(serialized), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to write repository file: " + filePath, ex);
        }
    }
}
