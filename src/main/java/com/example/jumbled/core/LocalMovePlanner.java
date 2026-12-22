package com.example.jumbled.core;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocalMovePlanner implements MovePlanner {

    private static final Pattern MOVE_GROUP = Pattern.compile(
            "^move\\s+all\\s+(?:pdfs|\\.([a-z0-9]+)\\s+files)\\s+into\\s+(.+)$",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern MOVE_ONE = Pattern.compile(
            "^move\\s+(?:only\\s+)?(.+?)\\s+into\\s+(.+)$",
            Pattern.CASE_INSENSITIVE
    );

    @Override
    @SuppressWarnings("PMD.AvoidLiteralsInIfCondition")
    public List<MoveProposal> plan(String instruction, List<String> availableFiles) {
        String text = instruction.strip();
        Matcher group = MOVE_GROUP.matcher(text);

        if (group.matches()) {
            String extension = group.group(1) == null ? "pdf" : group.group(1);
            String suffix = "." + extension.toLowerCase(Locale.ROOT);
            String folder = group.group(2).strip();

            return availableFiles.stream()
                    .filter(name -> name.toLowerCase(Locale.ROOT).endsWith(suffix))
                    .sorted()
                    .map(name -> new MoveProposal(name, folder))
                    .toList();
        }

        Matcher single = MOVE_ONE.matcher(text);
        if (!single.matches()) {
            throw new IllegalArgumentException(
                    "Try: Move only notes.pdf into Labs, or Move all PDFs into Labs."
            );
        }

        String requested = single.group(1).strip();
        String folder = single.group(2).strip();

        if (availableFiles.contains(requested)) {
            return List.of(new MoveProposal(requested, folder));
        }

        List<String> matches = availableFiles.stream()
                .filter(name -> name.equalsIgnoreCase(requested))
                .toList();

        if (matches.isEmpty()) {
            throw new IllegalArgumentException("File not found: " + requested);
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException("Use the exact capitalization: " + requested);
        }

        return List.of(new MoveProposal(matches.get(0), folder));
    }
}
