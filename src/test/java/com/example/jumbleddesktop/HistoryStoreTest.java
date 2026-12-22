package com.example.jumbleddesktop;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HistoryStoreTest {
    @TempDir Path root;

    @Test
    void recordsListsAndRestoresSuccessfulMove() throws Exception {
        Path history = root.resolve("history");
        Path original = Files.writeString(root.resolve("notes.pdf"), "data");
        Path current = root.resolve("Labs/notes.pdf");
        Files.createDirectories(current.getParent());
        Files.move(original, current);
        HistoryStore store = new HistoryStore(history);

        String id = store.begin(root);
        store.record(id, original, current);
        HistoryStore.Batch batch = store.list().getFirst();
        assertEquals(1, batch.pendingCount());
        assertEquals(1, batch.items().size());

        HistoryStore.RestoreResult result = store.restore(id);
        assertEquals(1, result.restored());
        assertTrue(result.failures().isEmpty());
        assertTrue(Files.exists(original));
        assertFalse(Files.exists(current));
        assertEquals(0, store.list().getFirst().pendingCount());
    }

    @Test
    void reportsOccupiedRestoreDestinationAndPreservesBothFiles() throws Exception {
        Path history = root.resolve("history");
        Path original = Files.writeString(root.resolve("notes.pdf"), "original");
        Path current = root.resolve("Labs/notes.pdf");
        Files.createDirectories(current.getParent());
        Files.writeString(current, "moved");
        HistoryStore store = new HistoryStore(history);
        String id = store.begin(root);
        store.record(id, original, current);

        HistoryStore.RestoreResult result = store.restore(id);
        assertEquals(0, result.restored());
        assertEquals(1, result.failures().size());
        assertEquals("original", Files.readString(original));
        assertEquals("moved", Files.readString(current));
    }

    @Test
    void rejectsMalformedHistoryId() throws Exception {
        HistoryStore store = new HistoryStore(root.resolve("history"));
        assertThrows(IOException.class, () -> store.restore("not-an-id"));
    }
}
