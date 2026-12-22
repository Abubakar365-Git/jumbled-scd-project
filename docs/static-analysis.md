# Static analysis and refactoring evidence

## Tool and scope

PMD 7.29.0 runs the Java error-prone ruleset against production sources. The manually invoked Gemini connection smoke test and the JUnit test fixtures are excluded from PMD: the former is not a unit test, and test fixtures intentionally reuse sample strings. This report is a source-quality check; it is not a security audit.

## Before and after

The saved baseline report used the same PMD error-prone ruleset and contained 16 findings, including one false positive on the manually run Gemini connection smoke test. The current production-source report has 0 findings: the application findings were fixed, and that manual test harness is excluded from PMD. See [`evidence/static-analysis/before/`](evidence/static-analysis/before/) and [`evidence/static-analysis/after/`](evidence/static-analysis/after/).

Changes made while resolving findings included replacing repeated UI strings with constants, correcting button comparison to value equality, naming configuration fields to avoid shadowing accessor names, and clarifying counters/constants in history and request code. The HistoryStore gained a package-private directory constructor so persistence tests can use isolated temporary storage; the public no-argument constructor still selects the normal app-data folder.

## Coverage report

JaCoCo XML and HTML evidence is saved under [`evidence/coverage/`](evidence/coverage/). Its 90.61% line coverage applies only to the explicitly configured scope in `build.gradle.kts`; see `test-plan.md` for exclusions.
