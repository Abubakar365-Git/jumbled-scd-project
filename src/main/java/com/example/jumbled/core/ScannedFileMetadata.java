package com.example.jumbled.core;

/** Metadata sent to the organization planner. File contents are never included. */
public record ScannedFileMetadata(
        String fileName,
        String extension,
        long sizeBytes,
        String relativePath,
        String category) {

    public ScannedFileMetadata {
        if (fileName == null || fileName.isBlank()) throw new IllegalArgumentException("File name is required.");
        if (extension == null) throw new IllegalArgumentException("File extension is required.");
        if (sizeBytes < 0) throw new IllegalArgumentException("File size cannot be negative.");
        if (relativePath == null || relativePath.isBlank()) throw new IllegalArgumentException("Relative path is required.");
        if (category == null || category.isBlank()) throw new IllegalArgumentException("File category is required.");
    }
}
