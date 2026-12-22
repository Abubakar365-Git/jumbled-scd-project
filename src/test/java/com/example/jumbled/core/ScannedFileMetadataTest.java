package com.example.jumbled.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScannedFileMetadataTest {
    @Test
    void acceptsValidMetadata() {
        ScannedFileMetadata metadata = new ScannedFileMetadata("notes.pdf", "pdf", 120L, "notes.pdf", "Documents");
        assertEquals("notes.pdf", metadata.fileName());
        assertEquals(120L, metadata.sizeBytes());
    }

    @Test
    void rejectsBlankFileName() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScannedFileMetadata(" ", "pdf", 1, "notes.pdf", "Documents"));
    }

    @Test
    void rejectsNullExtension() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScannedFileMetadata("notes.pdf", null, 1, "notes.pdf", "Documents"));
    }

    @Test
    void rejectsNegativeSize() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScannedFileMetadata("notes.pdf", "pdf", -1, "notes.pdf", "Documents"));
    }

    @Test
    void rejectsBlankRelativePathAndCategory() {
        assertThrows(IllegalArgumentException.class,
                () -> new ScannedFileMetadata("notes.pdf", "pdf", 1, " ", "Documents"));
        assertThrows(IllegalArgumentException.class,
                () -> new ScannedFileMetadata("notes.pdf", "pdf", 1, "notes.pdf", " "));
    }
}
