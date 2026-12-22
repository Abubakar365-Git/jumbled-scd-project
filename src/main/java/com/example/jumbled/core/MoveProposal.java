package com.example.jumbled.core;

/** A preview-only suggestion to move and optionally rename one file. */
public record MoveProposal(String fileName, String destinationFolder, String newFileName) {
    /** Backward-compatible constructor for ordinary moves. */
    public MoveProposal(String fileName, String destinationFolder) {
        this(fileName, destinationFolder, "");
    }
}
