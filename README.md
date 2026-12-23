# Sticker Launcher

Personal-use native Android launcher project. Current development checkpoint: **Batch 0.12 – Integrated Repository Audit (WIP)**. The latest code archive inspected for this checkpoint is the Batch 0.11 WIP repository.

## Requirements

- Android Studio version supporting AGP 9.4.x
- JDK 17
- Android SDK Platform 37
- Gradle 9.6.0 (wrapper distribution is pinned in `gradle/wrapper/gradle-wrapper.properties`)

## Project modules

- `app`: Android launcher entry point and top-level screen switching
- `core:designsystem`: shared Compose theme
- `core:database`: Room database, workspace/page/sticker/asset entities and DAOs
- `feature:home`: home screen shell and Edit/Lock mode controls
- `feature:appdrawer`: launchable-app discovery and app drawer
- `engine:sticker`: platform-independent sticker model, geometry, layer hit testing, and undo/redo history
- `feature:editor`: Compose Sticker Studio, image import, canvas rendering, persistence repository, and editor interactions

## Batch 0.8 status

The first Sticker Engine and Sticker Studio source foundation has been added. It supports starter sticker layers, selection, drag-to-move, corner resizing, rotation, two-pointer transforms, layer visibility/locking/order, duplication, undo/redo foundations, and copying selected images into app-private storage.

Standalone Kotlin compilation and six engine smoke checks passed. **A full Android Gradle build has not been performed** because this environment does not contain Gradle or an Android SDK. Compose compilation, emulator testing, and device testing remain pending. The Gradle wrapper distribution URL is pinned, but the wrapper bootstrap JAR/scripts are not included in this checkpoint.

## Important limitations

This is an incremental engineering foundation, not a release-ready launcher. Workspace persistence, database-backed asset records, bounded LRU bitmap caching, crop/masking, grouping, multi-select, alignment guides, and transactional save/restore remain future batches. Imported images are copied into internal app storage and are not dependent on the original Gallery file.


## Batch 0.9 status

Room 2.8.5-backed workspace persistence and asset registry have been added; KSP is pinned to 2.3.15 for Room code generation. Sticker Studio restores the default Personal workspace, debounces page saves, stores imported asset metadata and relative internal paths, and uses a bounded bitmap LRU cache. Asset deletion is guarded against live sticker references and path traversal. Room schema export is enabled and destructive migrations are not configured.

The source and configuration checkpoint has been statically inspected and archived. Full Gradle build, KSP code generation, Room runtime, Android device testing, and end-to-end restart recovery remain pending because this environment does not include an Android SDK/Gradle installation.

### Mini Worlds (Batch 0.10 – work in progress)
Mini Worlds introduces independent workspaces (Personal, Work, Games, Favorites), each with its own pages, appearance metadata, and saved sticker layout. The implementation is currently in progress; see `documentation/architecture/MINI-WORLDS.md` for scope and known limitations.

### Mini Worlds management (Batch 0.10 WIP)
The app-level `MiniWorldsScreen` is connected to `MainActivity` navigation. It provides world creation/switching, rename, duplication, favorite, reorder, delete, and page management. The repository hardening in this batch makes duplication atomic and repairs incomplete starter-world/page state without replacing existing user content. Android build and runtime verification remain pending.

## Batch 0.10 – Theme catalog persistence

The database schema is now version 3. Migration `2 -> 3` creates the `installed_themes` catalog and its indexes without rewriting workspace, page, sticker, or asset rows. The database DAO exposes catalog operations, including a transactional `activateTheme` helper that first verifies the target exists and then switches the active flag, plus `deleteInactiveTheme` so the active theme cannot be deleted through that operation.

The catalog stores the installed theme directory and manifest metadata. File installation and database registration are still separate operations; a higher-level coordinator must reconcile them (including rollback/orphan cleanup) before this is exposed as a user-facing import workflow.


## Current checkpoint — Batch 0.12 integrated repository audit

The Batch 0.11 WIP repository has been re-inspected. All six available Python source-contract suites passed (93/93 checks total). These checks validate source structure and documented contracts only; they are not JUnit or Android runtime tests. The archive is intact, but the Gradle wrapper launchers/JAR and Android SDK are not present in this repository/environment, and the documented JDK 17 toolchain is not available in the inspection environment. No full Android build, KSP generation, JUnit, emulator, SAF round-trip, Room runtime, or physical-device test has been performed. See `documentation/testing/BATCH-0.12-INTEGRATED-REPOSITORY-AUDIT.md`.

Batch 0.12 is an audit/documentation checkpoint, not a release milestone. Batch 0.9 remains the last release-verified baseline; Batch 0.10 and 0.11 remain WIP pending full build and runtime validation.
