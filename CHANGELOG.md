# Changelog

## Batch 0.9 – Workspace Persistence and Asset Management
- Added Room database module and normalized workspace/page/sticker/asset records.
- Added transactional workspace page snapshot persistence and restore.
- Added internal asset metadata registry with SHA-256 and relative managed paths.
- Added path traversal protection and reference-aware asset cleanup.
- Added bounded LRU bitmap cache and debounced editor autosave.

## Batch 0.8 – Sticker Engine Foundation
- Added sticker document, transform, layer, hit-testing, and history foundations.
- Added Compose Sticker Studio and internal image import.

## Batch 0.7 – Persistent App Drawer Settings
- Added app drawer preferences and layout options.

## Batch 0.6 – App Discovery
- Added installed launcher app discovery, catalog search, sorting, and app drawer.

## Batch 0.5 – Build Foundation
- Added native Android modular project foundation.

## Batch 0.10 – Mini Worlds (work in progress)
- Added Mini World metadata to workspace persistence and Room migration 1→2.
- Added DAO operations for world activation, appearance, favorites, ordering, and page management.
- Added a transactional MiniWorldRepository for starter worlds, creation, switching, duplication, and deletion.
- Updated Sticker Studio persistence to load and save the active world's active page.
- Added style-key fallback and uniqueness tests.
- UI integration, full migration tests, Gradle build, and Android device verification remain pending.

## Batch 0.10 WIP — Mini Worlds UI integration
- Added an initial Mini Worlds screen with starter-world cards, active-world switching, favorites, and world creation.
- Added Home navigation entry to Mini Worlds and app-level route state.
- The screen initializes starter worlds through `MiniWorldRepository` and refreshes active-world state after actions.
- Page management, rename/duplicate/delete controls, renderer style application, and automated Android build/device verification remain pending.

### Batch 0.10 WIP follow-up
- Added world management actions: rename, duplicate, delete, and reorder.
- Added page management actions: create, rename, switch, delete, and reorder.
- Hardened page ordering against unique-index collisions and duplication of legacy empty workspaces.
- Static source checks passed; Android build/runtime validation remains pending.


### Batch 0.10 WIP — Sticker Studio page management
- Added in-editor page creation, rename, reorder, and guarded deletion.
- Added explicit active-page save before deleting the current page and atomic active-page replacement.
- Added a confirmation step before deleting a page and retained the minimum-one-page invariant.
- Added a page-management design preview.
- Static source verification only; Gradle and Android runtime validation remain pending.

## Batch 0.10 – Mini Worlds management hardening (WIP)
- Reviewed the existing app-level Mini Worlds screen and confirmed it is connected to MainActivity navigation, with create, switch, rename, duplicate, favorite, reorder, delete, and page management actions.
- Made world duplication a single Room transaction so a failed copy cannot leave an empty duplicate behind.
- Made page creation transactional and validated the parent Mini World.
- Fixed deleting the active page of an inactive world so it updates that world's remembered page without accidentally activating it.
- Hardened starter-world initialization to repair missing pages and invalid active-page references without replacing existing content.
- Build/device verification remains pending because the Gradle wrapper JAR/system Gradle is unavailable in this environment.


## Batch 0.10 WIP – Theme and Asset Isolation Review
- Clean up a newly imported image if its database registration fails.
- Change unreferenced asset deletion to remove the Room row transactionally before deleting the file, relying on the asset foreign-key RESTRICT constraint to prevent deletion while referenced.
- Add orphan-file pruning for interrupted imports and failed filesystem cleanup; this maintenance operation must not run concurrently with imports.
- Document Mini World asset sharing and future self-contained theme archive requirements.
- Add a managed asset path policy test for directory targets.

## Batch 0.10 – Theme Package Foundation
- Added a versioned `.sttheme` manifest contract and strict manifest validation.
- Added conservative ZIP archive limits, duplicate-path detection, required-file checks, and traversal/absolute-path rejection.
- Added unit tests for manifest compatibility and archive path safety.
- Export/import execution and JSON decoding remain future work; this batch establishes the validation boundary only.

## Batch 0.10 – Theme Export and Integrity Engine
- Added a platform-independent `.sttheme` package writer with manifest validation.
- Added safe asset path checks, per-entry and total payload limits, SHA-256 file checksums, temporary-file output, and post-write archive inspection.
- Added unit test cases for successful package creation and manifest/asset-count mismatch rejection.
- Export remains a core engine capability; no user-facing export screen or Android storage integration is claimed in this batch.

## Batch 0.10 – Theme Import and Verification Foundation
- Added a platform-independent theme package staging importer.
- Re-inspects ZIP structure before extraction, enforces safe paths and archive limits, verifies the exact package file set against SHA-256 checksums, and stages to a temporary directory before finalizing.
- Added tests for a successful writer-to-importer round trip and rejection of a tampered package.
- Import staging is not yet a full theme installation flow; database registration, asset ownership integration, and rollback across app state remain future work.

## Batch 0.10 – Theme Installation Engine
- Added a platform-independent staged-theme installation engine.
- Added manifest/schema and asset-count validation before publication.
- Added duplicate-ID rejection by default and explicit replacement policy.
- Added incoming-directory publication and backup restoration on replacement failure.
- Added installation tests for successful install and duplicate-ID rejection.

## Batch 0.10 – Theme Catalog Coordination
- Added `ThemeCatalogRepository` to coordinate verified package staging, filesystem installation, Room registration, activation, rename, favorites, and inactive-theme deletion.
- Failed catalog registration removes the newly installed directory; deletion uses a quarantine rename so the catalog row can be restored if the database operation fails.
- Added the theme engine and Room coroutine transaction dependencies to the app module.
- This is a repository foundation; the Theme Library UI and Android runtime verification remain pending.
\n## Batch 0.10 – Live Theme Application Foundation\n- Added allowlisted theme style-key loading and shared Material 3 palette switching.\n- Added focused tests and documented visual integration boundaries.\n
## Batch 0.10 – Theme Preview and Editor Integration
- Applied Mini World canvas accent colors to selection/transform handles, Add Sticker action, and selected layer rows.
- Added a non-destructive Theme Library preview dialog using the installed theme style key.
- Added CanvasPalette unit tests and integration verification notes.

## Batch 0.11 integration checkpoint
- Connected Theme Library import/export controls to Android Storage Access Framework document contracts.
- Added guarded export of installed theme package contents through the existing self-validating `.sttheme` writer.
- Added source-level integration checks and documented device-test limitations.

## Batch 0.11 – Workspace and Theme Regression Hardening
- Centralized active-page resolution so world switching and world duplication preserve a valid selected page, with a deterministic first-page fallback when the stored page ID is stale.
- Made duplicated Mini Worlds explicitly inherit the source world's normalized canvas style rather than any installed application theme style.
- Expanded world/theme policy regression coverage for world switching, installed-theme changes, duplicate-world appearance, stale active-page IDs, and empty-page collections.
- Added a repeatable source-level regression check and standalone Kotlin policy smoke validation.
- Full Android Gradle/JUnit/device validation remains pending.

## Batch 0.11 – Filesystem and Database Consistency (WIP)
- Added startup reconciliation for interrupted theme import/install/delete operations, including safe restoration of quarantined theme directories when the Room catalog row still exists.
- Added cleanup of orphaned theme directories only when a bounded manifest parse confirms the directory and manifest theme IDs match.
- Added transactional repair for catalog rows whose managed theme directory is missing or invalid.
- Added reference-aware cleanup of asset rows left unreferenced after Mini World/page cascade deletion, followed by orphan asset-file pruning.
- Startup now waits for theme and asset reconciliation before resolving the active application theme.
- Added a static consistency source check and documented crash-recovery boundaries; full Room/Android process-death tests remain pending.

## Batch 0.12.1 — Build fixes and CI (not yet verified by a build)
- Removed the Compose compiler plugin from the two non-Compose engine modules.
- Raised compileSdk to 37.1 and pinned built-in Kotlin to 2.5.0.
- Exposed Room from core:database; added missing Compose foundation dependencies.
- Fixed a suspend function reference and two missing imports.
- Stopped recycling evicted bitmaps that may still be drawn.
- Corrected two failing unit tests and replaced deprecated createTempDir.
- Added GitHub Actions workflows: CI with report artifact, and ZIP unpack and build.

## Batch 0.12.2 — App icon and fixed signing
- Added the adaptive launcher icon.
- Added optional fixed signing from GitHub Actions secrets.

## Batch 0.12.3 — Sticker gestures
- Fixed double movement, one Undo step per gesture, and stale Undo/Redo buttons.

## Batch 0.13 (part 1) — Home actions
- Home "Add Sticker" opens Sticker Studio and the image picker.
- Added a Widgets screen: add, show and remove app widgets.
