# Batch 0.11 — Workspace and Theme Regression Hardening

## Changes

- `WorldThemeIntegrationPolicy.activePageIndex` preserves the requested active page when it exists, otherwise chooses the first available page; an empty page list returns `-1`.
- `MiniWorldRepository.switchWorld` now uses the shared active-page resolver rather than duplicating fallback logic.
- `MiniWorldRepository.duplicateWorld` uses the same resolver and explicitly derives the copied canvas style from the source world's style key.
- Expanded policy tests cover installed-theme/world-canvas separation during world switches, installed-theme changes, duplicate-world appearance, valid/stale active page IDs, and empty page lists.
- Added `quality/batch-0.11/WorldThemeRegressionCheck.py` for repeatable source-level integration assertions.

## Verification performed

- World/theme source regression assertions: 10/10 passed.
- Standalone Kotlin compilation of `MiniWorld.kt` and `WorldThemeIntegrationPolicy.kt`: passed.
- Standalone Kotlin policy smoke assertions: 6/6 passed.
- ZIP archive integrity and SHA-256 manifest are verified for the delivered project archive.

## Not performed

- Full Android Gradle build.
- JUnit execution (the test source was updated but the suite was not run).
- Room database integration tests or Android process-death tests.
- Emulator or physical-device testing.

## Invariants to retain

1. Installed theme style controls application chrome only.
2. Each Mini World's persisted `visualStyleKey` controls its canvas.
3. Duplicating a world copies its source canvas style and page selection, not the installed theme style.
4. Switching worlds retains a valid active page; a stale page ID falls back deterministically.
5. A world with no pages is an invalid repository state and must not silently fabricate an active page during switching.
