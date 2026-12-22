package com.example.jumbleddesktop;

import com.example.jumbled.core.MoveProposal;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DesktopMoveExecutor {

    public record PlannedMove(Path source, Path destination) {}

    public List<PlannedMove> prepare(Path root, List<MoveProposal> proposals) throws IOException {
        List<PlannedMove> moves = new ArrayList<>();
        Set<Path> sources = new HashSet<>();
        Set<Path> destinations = new HashSet<>();

        for (MoveProposal proposal : proposals) {
            Path sourceName = singleName(proposal.fileName());
            Path source = root.resolve(sourceName);
            String folderText = proposal.destinationFolder() == null ? "" : proposal.destinationFolder().strip();
            Path folder = folderText.isEmpty() ? root : root.resolve(singleName(folderText));
            String renamed = proposal.newFileName() == null || proposal.newFileName().isBlank()
                    ? sourceName.toString() : singleName(proposal.newFileName()).toString();
            PlannedMove move = new PlannedMove(source, folder.resolve(renamed));

            if (!sources.add(source)) throw new IOException("The plan includes the same file twice: " + sourceName);
            if (!destinations.add(move.destination())) {
                throw new IOException("The plan sends multiple files to the same destination: " + renamed);
            }
            validate(move);
            moves.add(move);
        }
        return List.copyOf(moves);
    }

    public void execute(PlannedMove move) throws IOException {
        validate(move);
        Path folder = move.destination().getParent();
        if (Files.notExists(folder, LinkOption.NOFOLLOW_LINKS)) Files.createDirectory(folder);
        if (!Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Destination folder unavailable: " + folder.getFileName());
        }
        Files.move(move.source(), move.destination());
    }

    private void validate(PlannedMove move) throws IOException {
        if (!Files.isRegularFile(move.source(), LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("File unavailable: " + move.source().getFileName());
        }
        Path folder = move.destination().getParent();
        if (Files.exists(folder, LinkOption.NOFOLLOW_LINKS)
                && !Files.isDirectory(folder, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Invalid destination folder: " + folder.getFileName());
        }
        if (Files.exists(move.destination(), LinkOption.NOFOLLOW_LINKS)) {
            throw new FileAlreadyExistsException("Destination already exists: " + move.destination().getFileName());
        }
    }

    private Path singleName(String text) {
        String name = text.strip();
        Path path = Path.of(name);
        if (name.isEmpty() || path.getRoot() != null || path.getNameCount() != 1
                || name.equals(".") || name.equals("..") || name.endsWith(".") || name.endsWith(" ")
                || name.matches(".*[\\\\/:*?\"<>|\\p{Cntrl}].*")) {
            throw new IllegalArgumentException("Use a safe single file or folder name: " + text);
        }
        return path;
    }
}
