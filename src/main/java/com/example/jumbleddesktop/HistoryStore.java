package com.example.jumbleddesktop;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

/** Persistent record of successful Jumbled moves, used to restore an applied batch. */
public final class HistoryStore {
    private static final String COUNT_PROPERTY = "count";
    private static final String ITEM_PROPERTY_PREFIX = "item.";
    private final Path directory;

    public HistoryStore() {
        this(defaultDirectory());
    }

    HistoryStore(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
    }

    private static Path defaultDirectory() {
        String appData = System.getenv("APPDATA");
        Path base = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".jumbled")
                : Path.of(appData, "Jumbled");
        return base.resolve("history");
    }

    public synchronized String begin(Path root) throws IOException {
        Files.createDirectories(directory);
        String id = UUID.randomUUID().toString();
        Properties properties = new Properties();
        properties.setProperty("id", id);
        properties.setProperty("createdAt", Instant.now().toString());
        properties.setProperty("root", root.toAbsolutePath().normalize().toString());
        properties.setProperty(COUNT_PROPERTY, "0");
        write(id, properties);
        return id;
    }

    public synchronized void record(String id, Path original, Path current) throws IOException {
        Properties properties = read(id);
        int count = Integer.parseInt(properties.getProperty(COUNT_PROPERTY, "0"));
        properties.setProperty(ITEM_PROPERTY_PREFIX + count + ".original", original.toAbsolutePath().normalize().toString());
        properties.setProperty(ITEM_PROPERTY_PREFIX + count + ".current", current.toAbsolutePath().normalize().toString());
        properties.setProperty(ITEM_PROPERTY_PREFIX + count + ".restored", "false");
        properties.setProperty(COUNT_PROPERTY, Integer.toString(count + 1));
        write(id, properties);
    }

    public synchronized List<Batch> list() throws IOException {
        if (Files.notExists(directory)) return List.of();
        List<Batch> batches = new ArrayList<>();
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(path -> path.getFileName().toString().endsWith(".properties")).toList()) {
                Properties properties = new Properties();
                try (Reader reader = Files.newBufferedReader(file)) { properties.load(reader); }
                int count = Integer.parseInt(properties.getProperty(COUNT_PROPERTY, "0"));
                List<Item> items = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    items.add(new Item(Path.of(properties.getProperty(ITEM_PROPERTY_PREFIX + i + ".original")),
                            Path.of(properties.getProperty(ITEM_PROPERTY_PREFIX + i + ".current")),
                            Boolean.parseBoolean(properties.getProperty(ITEM_PROPERTY_PREFIX + i + ".restored", "false"))));
                }
                batches.add(new Batch(properties.getProperty("id"), Instant.parse(properties.getProperty("createdAt")),
                        Path.of(properties.getProperty("root")), List.copyOf(items)));
            }
        }
        batches.sort(Comparator.comparing(Batch::createdAt).reversed());
        return List.copyOf(batches);
    }

    /** Restores every still-restorable item in one batch. Each successful item is persisted immediately. */
    public synchronized RestoreResult restore(String id) throws IOException {
        Properties properties = read(id);
        Path root = Path.of(properties.getProperty("root")).toAbsolutePath().normalize();
        int count = Integer.parseInt(properties.getProperty(COUNT_PROPERTY, "0"));
        int restored = 0;
        List<String> failures = new ArrayList<>();
        for (int i = count - 1; i >= 0; i--) {
            String prefix = ITEM_PROPERTY_PREFIX + i + ".";
            if (Boolean.parseBoolean(properties.getProperty(prefix + "restored", "false"))) continue;
            Path original = Path.of(properties.getProperty(prefix + "original")).toAbsolutePath().normalize();
            Path current = Path.of(properties.getProperty(prefix + "current")).toAbsolutePath().normalize();
            if (!original.startsWith(root) || !current.startsWith(root)) {
                failures.add(current.getFileName() + ": saved history path is outside the original folder");
                continue;
            }
            if (!Files.isRegularFile(current, LinkOption.NOFOLLOW_LINKS)) {
                failures.add(current.getFileName() + ": file is missing from its applied location");
                continue;
            }
            if (Files.exists(original, LinkOption.NOFOLLOW_LINKS)) {
                failures.add(original.getFileName() + ": original location is occupied; nothing was overwritten");
                continue;
            }
            try {
                Files.createDirectories(original.getParent());
                Files.move(current, original);
                properties.setProperty(prefix + "restored", "true");
                write(id, properties);
                restored++;
            } catch (IOException | SecurityException error) {
                failures.add(current.getFileName() + ": " + (error.getMessage() == null ? "could not restore" : error.getMessage()));
            }
        }
        return new RestoreResult(restored, List.copyOf(failures));
    }

    private Properties read(String id) throws IOException {
        if (id == null || !id.matches("[0-9a-fA-F-]{36}")) throw new IOException("Invalid history entry.");
        Path file = directory.resolve(id + ".properties");
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) { properties.load(reader); }
        return properties;
    }

    private void write(String id, Properties properties) throws IOException {
        Files.createDirectories(directory);
        Path target = directory.resolve(id + ".properties");
        Path temporary = directory.resolve(id + ".tmp");
        try (Writer writer = Files.newBufferedWriter(temporary)) { properties.store(writer, "Jumbled applied changes"); }
        try {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException error) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public record Item(Path original, Path current, boolean restored) {}
    public record Batch(String id, Instant createdAt, Path root, List<Item> items) {
        public Batch { items = List.copyOf(items); }
        public long pendingCount() { return items.stream().filter(item -> !item.restored()).count(); }
    }
    public record RestoreResult(int restored, List<String> failures) {
        public RestoreResult { failures = List.copyOf(failures); }
    }
}
