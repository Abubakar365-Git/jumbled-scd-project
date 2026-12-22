package com.example.jumbleddesktop;

import java.util.concurrent.CompletionException;

/** Manual IntelliJ entry point. Run explicitly; Gradle's test task does not invoke this main method. */
public final class GeminiConnectionSmokeTest {
    private GeminiConnectionSmokeTest() { }

    public static void main(String[] args) {
        GeminiService service = new GeminiService(GeminiConfiguration.fromEnvironment());
        try {
            String response = service.testConnection().join();
            System.out.println(response);
        } catch (CompletionException error) {
            Throwable cause = error.getCause();
            System.err.println(cause == null ? "Gemini connection test failed." : cause.getMessage());
            System.exit(1);
        }
    }
}
