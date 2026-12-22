# Defect and limitation log

| ID | Finding | Evidence / impact | Status |
| --- | --- | --- | --- |
| L-01 | Gemini calls can be blocked by provider quota/rate limits or temporary service errors. | User-observed HTTP 429 and 503 responses; fallback is attempted, but all configured models can be unavailable at once. | Known external service limitation; UI reports failure and no files are changed during preview. |
| L-02 | The automated suite does not exercise JavaFX screen flows or live Gemini requests. | Those classes are excluded from the coverage threshold because they require UI interaction or external credentials/network. | Manual acceptance checks are listed in `test-plan.md`. |

No confirmed failing unit-test defects remain in the current local run. This log records known limitations and is not evidence that every UI/API scenario has been verified.
