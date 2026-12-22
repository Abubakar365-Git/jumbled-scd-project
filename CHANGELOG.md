# Changelog

## 1.0.0 - 2026-12-22

- Added JUnit 5 tests for local planning, metadata, file classification, file operations, history restore, and Gemini configuration.
- Added JaCoCo line coverage reporting and a 70% threshold for the documented tested scope.
- Added PMD production-source analysis and captured before/after reports.
- Added a Gradle GitHub Actions workflow that runs checks and archives reports.
- Added a test plan, limitations log, and implemented Strategy pattern note.
- Added a testable HistoryStore directory constructor; normal application behavior continues to use its default app-data directory.
