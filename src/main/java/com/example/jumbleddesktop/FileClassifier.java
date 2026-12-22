package com.example.jumbleddesktop;

import java.util.Locale;

public class FileClassifier {
    public static String categoryFor(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "Other";
        }

        String extension = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);

        return switch (extension) {
            case "pdf", "doc", "docx", "txt", "ppt", "pptx", "xls", "xlsx" -> "Documents";
            case "jpg", "jpeg", "png", "gif", "webp" -> "Images";
            case "mp4", "mkv", "mov" -> "Videos";
            case "mp3", "wav", "m4a" -> "Audio";
            case "zip", "rar", "7z" -> "Archives";
            case "ipynb" -> "Notebooks";
            case "exe" -> "Executables";
            default -> "Other";
        };
    }
}