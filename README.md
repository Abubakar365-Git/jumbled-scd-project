# Jumbled

Jumbled is a JavaFX desktop prototype for organizing files. It can scan a chosen folder, prepare local or AI-assisted move/rename proposals, let the user review them, apply approved changes, and restore successful changes from history.

## Run

Requirements: JDK 24 and an internet connection for Gradle dependency resolution. Open the project in IntelliJ IDEA and run `com.example.jumbleddesktop.Launcher`, or use `gradlew.bat run` on Windows / `./gradlew run` on macOS or Linux. The packaged ZIP from `gradlew.bat portableDistribution` contains launch scripts and runtime libraries; it requires Java 24 on the target machine.

Gemini is optional for local rules. To enable the AI preview, provide `GOOGLE_API_KEY` in the process environment. `GEMINI_MODEL` can override the configured primary model. Never commit API keys.

## Verify

Run `gradlew.bat clean check` on Windows or `./gradlew clean check` on macOS/Linux. This runs the JUnit suite, enforces the configured 70% minimum line coverage for the tested scope, and runs PMD on production sources. The workflow saves the test, coverage, and PMD reports as a build artifact.

Current evidence is in [`docs/`](docs/): the [final project report](docs/Jumbled_Final_Project_Report.docx), test plan, defect log, pattern note, coverage and static-analysis scope. Coverage deliberately excludes JavaFX UI classes and the external Gemini adapter; see [`docs/test-plan.md`](docs/test-plan.md) for the measured scope and limitations.
