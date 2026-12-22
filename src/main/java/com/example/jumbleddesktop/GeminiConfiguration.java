package com.example.jumbleddesktop;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Reads local Gemini configuration without exposing credentials in logs or UI state. */
public final class GeminiConfiguration {
    public static final String DEFAULT_MODEL = "gemini-3.8-flash";
    private static final String API_KEY_ENV = "GOOGLE_API_KEY";
    private static final String MODEL_ENV = "GEMINI_MODEL";
    private static final String FALLBACK_MODELS_ENV = "GEMINI_FALLBACK_MODELS";
    private static final List<String> DEFAULT_FALLBACK_MODELS = List.of(
            "gemini-helium", "gemini-3.5-flash-lite", "gemini-4-hydrogen");

    private final Optional<String> configuredApiKey;
    private final String configuredModel;
    private final List<String> configuredFallbackModels;

    private GeminiConfiguration(Optional<String> apiKey, String model, List<String> fallbackModels) {
        this.configuredApiKey = apiKey;
        this.configuredModel = model;
        this.configuredFallbackModels = fallbackModels;
    }

    public static GeminiConfiguration fromEnvironment() {
        return fromEnvironment(System.getenv());
    }

    static GeminiConfiguration fromEnvironment(Map<String, String> environment) {
        String key = environment.get(API_KEY_ENV);
        Optional<String> configuredKey = key == null || key.isBlank() ? Optional.empty() : Optional.of(key);

        String configuredModel = environment.get(MODEL_ENV);
        String model = configuredModel == null || configuredModel.isBlank()
                ? DEFAULT_MODEL : configuredModel.strip();
        String configuredFallbacks = environment.get(FALLBACK_MODELS_ENV);
        List<String> fallbackModels = configuredFallbacks == null || configuredFallbacks.isBlank()
                ? DEFAULT_FALLBACK_MODELS : parseFallbacks(configuredFallbacks);
        return new GeminiConfiguration(configuredKey, model, fallbackModels);
    }

    private static List<String> parseFallbacks(String value) {
        LinkedHashSet<String> models = new LinkedHashSet<>();
        for (String model : value.split(",")) {
            String trimmed = model.strip();
            if (!trimmed.isEmpty()) models.add(trimmed);
        }
        return List.copyOf(models);
    }

    public boolean hasApiKey() {
        return configuredApiKey.isPresent();
    }

    public Optional<String> missingApiKeyMessage() {
        return hasApiKey() ? Optional.empty()
                : Optional.of("Gemini is not configured. Set GOOGLE_API_KEY in the application run configuration.");
    }

    Optional<String> apiKey() {
        return configuredApiKey;
    }

    public String model() {
        return configuredModel;
    }

    public List<String> fallbackModels() {
        return configuredFallbackModels;
    }
}
