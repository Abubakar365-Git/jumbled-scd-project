package com.example.jumbleddesktop;

import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Opens the native directory picker and returns the selected folder. */
final class FolderBrowserDialog {
    private FolderBrowserDialog() { }

    static Optional<Path> show(Window owner, Path startingFolder) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Choose folder to organize");

        Path initial = startingFolder != null && Files.isDirectory(startingFolder)
                ? startingFolder : Path.of(System.getProperty("user.home"));
        if (Files.isDirectory(initial)) chooser.setInitialDirectory(initial.toFile());

        File selected = chooser.showDialog(owner);
        return selected == null ? Optional.empty() : Optional.of(selected.toPath());
    }
}
