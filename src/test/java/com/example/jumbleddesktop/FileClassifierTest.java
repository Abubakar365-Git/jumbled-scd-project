package com.example.jumbleddesktop;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileClassifierTest {
    @Test
    void classifiesKnownFileTypesWithoutCaseSensitivity() {
        assertEquals("Documents", FileClassifier.categoryFor("report.PDF"));
        assertEquals("Images", FileClassifier.categoryFor("photo.jpeg"));
        assertEquals("Videos", FileClassifier.categoryFor("clip.MP4"));
        assertEquals("Audio", FileClassifier.categoryFor("voice.wav"));
        assertEquals("Archives", FileClassifier.categoryFor("backup.zip"));
        assertEquals("Notebooks", FileClassifier.categoryFor("analysis.ipynb"));
        assertEquals("Executables", FileClassifier.categoryFor("tool.exe"));
    }

    @Test
    void returnsOtherForNamesWithoutUsableKnownExtension() {
        assertEquals("Other", FileClassifier.categoryFor("README"));
        assertEquals("Other", FileClassifier.categoryFor(".hidden"));
        assertEquals("Other", FileClassifier.categoryFor("file.unknown"));
        assertEquals("Other", FileClassifier.categoryFor("file."));
    }
}
