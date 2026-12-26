# Batch 0.14 Part 2 — Sticker Studio UI Consistency

## Scope
Align the Sticker Studio surrounding UI with the shared design system introduced in Batch 0.14, without changing sticker geometry, gestures, persistence, history, or canvas rendering.

## Changes
- Added `:core:designsystem` as an implementation dependency of `:feature:editor`.
- Applied shared page padding, spacing, and corner tokens to the editor shell and canvas stage.
- Styled status feedback as a themed surface using Material color roles.
- Aligned layer rows and page-management surfaces with the active color scheme.
- Preserved the existing world-specific canvas palette.

## Validation
Source-contract checks verify dependency wiring, token usage, themed status feedback, and preservation of editor interaction/persistence markers. Android Gradle build and device behavior must be confirmed by GitHub CI and user testing.
