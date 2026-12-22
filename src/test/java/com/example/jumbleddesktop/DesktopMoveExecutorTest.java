package com.example.jumbleddesktop;

import com.example.jumbled.core.MoveProposal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DesktopMoveExecutorTest {
    @TempDir Path root;
    private final DesktopMoveExecutor executor = new DesktopMoveExecutor();

    @Test
    void preparesAndExecutesMoveAndRename() throws Exception {
        Path source = Files.writeString(root.resolve("notes.pdf"), "test");
        var moves = executor.prepare(root, List.of(new MoveProposal("notes.pdf", "Labs", "week1.pdf")));
        assertEquals(1, moves.size());
        assertEquals(root.resolve("Labs/week1.pdf"), moves.getFirst().destination());
        executor.execute(moves.getFirst());
        assertFalse(Files.exists(source));
        assertEquals("test", Files.readString(root.resolve("Labs/week1.pdf")));
    }

    @Test
    void rejectsPathTraversal() throws Exception {
        Files.writeString(root.resolve("notes.pdf"), "test");
        assertThrows(IllegalArgumentException.class,
                () -> executor.prepare(root, List.of(new MoveProposal("../notes.pdf", "Labs"))));
    }

    @Test
    void rejectsMissingSource() {
        assertThrows(IOException.class,
                () -> executor.prepare(root, List.of(new MoveProposal("missing.pdf", "Labs"))));
    }

    @Test
    void rejectsExistingDestinationWithoutOverwriting() throws Exception {
        Files.writeString(root.resolve("notes.pdf"), "source");
        Files.createDirectory(root.resolve("Labs"));
        Files.writeString(root.resolve("Labs/notes.pdf"), "keep");
        assertThrows(IOException.class,
                () -> executor.prepare(root, List.of(new MoveProposal("notes.pdf", "Labs"))));
        assertEquals("keep", Files.readString(root.resolve("Labs/notes.pdf")));
    }

    @Test
    void rejectsDuplicateSourcesAndDestinations() throws Exception {
        Files.writeString(root.resolve("one.pdf"), "one");
        Files.writeString(root.resolve("two.pdf"), "two");
        assertThrows(IOException.class, () -> executor.prepare(root, List.of(
                new MoveProposal("one.pdf", "Labs"), new MoveProposal("one.pdf", "Other"))));
        assertThrows(IOException.class, () -> executor.prepare(root, List.of(
                new MoveProposal("one.pdf", "Labs", "same.pdf"), new MoveProposal("two.pdf", "Labs", "same.pdf"))));
    }
}
