# Test plan and current evidence

## Scope

Automated checks cover local move planning, file metadata validation, extension classification, safe move/rename preparation and execution, history recording/restoration, and Gemini configuration defaults/overrides. Tests use temporary folders and do not call Gemini or require an API key.

## Results

- JUnit 5: 25 tests across 6 test classes; all passed in the local Gradle run on JDK 24.
- JaCoCo line coverage: 193 / 213 lines (90.61%) in the configured test scope; minimum enforced by Gradle is 70%.
- Production static analysis: PMD error-prone ruleset; baseline had 16 findings and the current report has 0 findings after the documented small refactors.
- Local verification command: `gradlew.bat clean check pmdMain jacocoTestReport jacocoTestCoverageVerification jar`.

## Coverage boundaries

Coverage excludes `HelloApplication`, `HelloController`, `FolderBrowserDialog`, `SvgIcon`, and `Launcher` because they are JavaFX UI/entry classes, plus `GeminiService` and `GeminiConnectionSmokeTest` because they wrap external network calls/manual smoke testing. The threshold therefore describes the tested application logic and persistence/configuration scope, not the entire desktop app. The UI and live Gemini endpoint still need manual end-to-end checks.

## Manual acceptance checks before presentation

1. Launch from IntelliJ and confirm the main window opens.
2. Select a disposable folder with mixed files; verify scan results and local preview.
3. Request a Gemini preview only if a valid key and available quota are configured; check fallback/error messaging when unavailable.
4. Review proposals, apply one safe move, inspect the destination, then restore it from History.
5. Confirm occupied destinations and invalid paths are reported without overwriting files.

These manual checks are a checklist; they are not claimed as automated test results.
