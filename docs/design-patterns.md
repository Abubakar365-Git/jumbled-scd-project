# Design pattern note

Jumbled uses the **Strategy pattern** for move planning. `MovePlanner` defines the planning contract, and `LocalMovePlanner` provides a concrete strategy. The controller can ask a planner for a proposal without embedding the local matching rules in the UI. This keeps the planning behavior replaceable and testable.

The Gemini preview is currently handled by `GeminiService`; it is not described as a second Strategy implementation unless the code is deliberately refactored to implement `MovePlanner` and satisfy that same contract. This note describes the implemented structure and avoids claiming patterns that are not present in code.
