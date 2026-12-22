package com.example.jumbleddesktop;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GeminiConfigurationTest {
    @Test
    void usesDefaultsWhenEnvironmentIsEmpty() {
        GeminiConfiguration config = GeminiConfiguration.fromEnvironment(Map.of());
        assertFalse(config.hasApiKey());
        assertEquals(GeminiConfiguration.DEFAULT_MODEL, config.model());
        assertFalse(config.fallbackModels().isEmpty());
        assertTrue(config.missingApiKeyMessage().isPresent());
    }

    @Test
    void trimsModelAndDeduplicatesConfiguredFallbacks() {
        GeminiConfiguration config = GeminiConfiguration.fromEnvironment(Map.of(
                "GOOGLE_API_KEY", "sample-key",
                "GEMINI_MODEL", "  gemini-test  ",
                "GEMINI_FALLBACK_MODELS", " gemini-a, ,gemini-b,gemini-a "));
        assertTrue(config.hasApiKey());
        assertEquals("gemini-test", config.model());
        assertEquals(java.util.List.of("gemini-a", "gemini-b"), config.fallbackModels());
        assertTrue(config.missingApiKeyMessage().isEmpty());
    }

    @Test
    void blankValuesUseDefaultsAndNoApiKey() {
        GeminiConfiguration config = GeminiConfiguration.fromEnvironment(Map.of(
                "GOOGLE_API_KEY", " ", "GEMINI_MODEL", " ", "GEMINI_FALLBACK_MODELS", " "));
        assertFalse(config.hasApiKey());
        assertEquals(GeminiConfiguration.DEFAULT_MODEL, config.model());
    }
}
