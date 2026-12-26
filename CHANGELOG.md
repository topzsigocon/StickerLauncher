## Batch 0.14 Part 3 — Mini Worlds UI
- Reworked Mini Worlds into an adaptive card grid with distinct Scrapbook, Minimal, Arcade, Celebration, and Sticker Cards visual identities.
- Added active-world summary, per-world page counts, clear switch feedback, and style selection when creating a world.
- Preserved the existing world and page management repository actions.
- Added a design preview and an 11-check Mini Worlds UI source-contract suite; Android Gradle/device validation remains pending GitHub CI.

## Batch 0.14 – UI Consistency Foundation
- Added shared Compose geometry tokens for spacing, cards, controls, and sticker tiles.
- Aligned the default `sticker_cards` palette with the approved blue `#2563EB`, violet `#8B5CF6`, and green `#16A34A` brand colors.
- Refined Home and Widgets screen surfaces, hierarchy, empty/error states, and shared shape usage.
- Added vertical scrolling to Home and Widgets to keep controls reachable on shorter screens.
- Preserved existing widget-host lifecycle and binding logic.
- Added a 16-check UI source-contract suite; Android Gradle/device validation remains pending CI.

## Batch 0.13 (part 3) – Widget Provider Discovery Compatibility
- Added the narrow `APPWIDGET_UPDATE` package-visibility query required to discover installed widget providers on Android 11+ under package visibility filtering.
- Avoided broad `QUERY_ALL_PACKAGES` permission.
- Added a repeatable source-contract check for the manifest query and existing widget-host lifecycle hooks.

# Changelog

## Batch 0.13 (part 2) – Sticker Geometry Hardening
- Hardened `Transform2D` against non-finite positions, dimensions, rotation, scale, opacity, and overflowed bounds/scaled dimensions.
- Hardened `StickerStyle` against non-finite or negative outline/shadow dimensions and invalid shadow opacity.
- Added focused JUnit regression tests and a 13-check source-contract suite.
- Kotlin/JVM compilation and constructor-invariant smoke checks passed locally; Android Gradle build and JUnit execution remain pending GitHub CI confirmation.

## Batch 0.13 (part 1) — Home actions
- Home "Add Sticker" opens Sticker Studio and the image picker.
- Added a Widgets screen: add, show and remove app widgets.

## Batch 0.12.3 — Sticker gestures
- Fixed double movement, one Undo step per gesture, and stale Undo/Redo buttons.

## Batch 0.12.2 — App icon and fixed signing
- Added the adaptive launcher icon.
- Added optional fixed signing from GitHub Actions secrets.

## Batch 0.12.1 — Build fixes and CI
- Removed the Compose compiler plugin from the two non-Compose engine modules.
- Raised compileSdk to 37.1 and pinned built-in Kotlin to 2.5.0.
- Exposed Room from core:database; added missing Compose foundation dependencies.
- Fixed a suspend function reference and two missing imports.
- Stopped recycling evicted bitmaps that may still be drawn.
- Corrected two failing unit tests and replaced deprecated createTempDir.
- Added GitHub Actions workflows: CI with report artifact, and ZIP unpack and build.

## Batch 0.12 — Integrated Repository Audit
- Recorded the six source-contract suites and their 93/93 passing checks.
- Documented that source checks are not equivalent to Android Gradle, JUnit, Room runtime, SAF, emulator, or device validation.

## Batch 0.11 integration checkpoint
- Connected Theme Library import/export controls to Android Storage Access Framework document contracts.
- Added guarded export of installed theme package contents through the existing self-validating `.sttheme` writer.
- Added source-level integration checks and documented device-test limitations.

## Batch 0.10 — Mini Worlds and Theme Library foundations
- Added Mini World persistence and management, theme catalog/package contracts, import/export foundations, and filesystem/database recovery checks.

## Batch 0.9 — Workspace Persistence and Asset Management
- Added Room database module and normalized workspace/page/sticker/asset records.
- Added transactional workspace page snapshot persistence and restore.
- Added internal asset metadata registry with SHA-256 and relative managed paths.
- Added path traversal protection and reference-aware asset cleanup.
- Added bounded LRU bitmap cache and debounced editor autosave.

## Batch 0.8 — Sticker Engine Foundation
- Added sticker document, transform, layer, hit-testing, and history foundations.
- Added Compose Sticker Studio and internal image import.

## Batch 0.7 — Persistent App Drawer Settings
- Added app drawer preferences and layout options.

## Batch 0.6 — App Discovery
- Added installed launcher app discovery, catalog search, sorting, and app drawer.

## Batch 0.5 — Build Foundation
- Added native Android modular project foundation.


## Batch 0.14 Part 2 — Sticker Studio UI Consistency
- Connected the Sticker Studio module to shared design-system UI tokens.
- Aligned editor page padding, canvas corner treatment, layer rows, and page-management surfaces with the shared UI system.
- Replaced the editor's neutral status text with a themed status surface for clearer save and interaction feedback.
- Kept canvas palettes and sticker rendering behavior intact.
