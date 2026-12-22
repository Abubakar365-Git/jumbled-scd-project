package com.example.jumbled.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LocalMovePlannerTest {
    private final LocalMovePlanner planner = new LocalMovePlanner();

    @Test
    void plansOneNamedFile() {
        List<MoveProposal> result = planner.plan("Move only notes.pdf into Labs", List.of("notes.pdf", "slides.pptx"));
        assertEquals(List.of(new MoveProposal("notes.pdf", "Labs")), result);
    }

    @Test
    void matchesNamedFileWithoutCaseSensitivityWhenUnambiguous() {
        List<MoveProposal> result = planner.plan("Move notes.pdf into Labs", List.of("Notes.PDF"));
        assertEquals("Notes.PDF", result.getFirst().fileName());
    }

    @Test
    void plansEveryPdfAndSortsNames() {
        List<MoveProposal> result = planner.plan("Move all PDFs into Course Files", List.of("b.pdf", "clip.mp4", "a.PDF"));
        assertEquals(List.of("a.PDF", "b.pdf"), result.stream().map(MoveProposal::fileName).toList());
    }

    @Test
    void plansFilesByRequestedExtension() {
        List<MoveProposal> result = planner.plan("Move all .png files into Images", List.of("x.png", "y.PNG", "z.jpg"));
        assertEquals(2, result.size());
        assertTrue(result.stream().allMatch(move -> move.destinationFolder().equals("Images")));
    }

    @Test
    void reportsMissingNamedFile() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> planner.plan("Move missing.pdf into Labs", List.of("notes.pdf")));
        assertTrue(error.getMessage().contains("File not found"));
    }

    @Test
    void rejectsAmbiguousCaseInsensitiveFileName() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> planner.plan("Move notes.pdf into Labs", List.of("Notes.pdf", "NOTES.PDF")));
        assertTrue(error.getMessage().contains("exact capitalization"));
    }

    @Test
    void rejectsUnsupportedInstruction() {
        assertThrows(IllegalArgumentException.class,
                () -> planner.plan("Organize these by subject", List.of("notes.pdf")));
    }
}
