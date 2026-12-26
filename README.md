# Sticker Launcher

Personal-use native Android launcher project. Current development checkpoint: **Batch 0.14 Part 3 – Mini Worlds UI (WIP; awaiting GitHub CI validation)**.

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
- `feature:editor`: Compose Sticker Studio, image import, canvas rendering, persistence repository, and editor interactions
- `feature:worlds`: Mini Worlds management and workspace/theme integration
- `engine:sticker`: platform-independent sticker model, geometry, layer hit testing, and undo/redo history
- `engine:theme`: theme package contracts, archive policy, and installation engine

The current working baseline is the user-supplied GitHub repository archive. The user reports that Unpack and Build with CI is operational; the current CI run result must still be checked from its GitHub artifact/logs.

## Historical checkpoint notes

- Batch 0.9 remains the last release-verified baseline recorded in the earlier audit.
- Batch 0.10 and 0.11 introduced Mini Worlds, theme catalog/package handling, SAF transfer, and filesystem/database recovery foundations. These remain subject to full build and runtime validation.
- Batch 0.12 was an integrated source audit, not a release milestone. Its six static source-contract suites recorded 93/93 passing checks.
- Batch 0.13 part 1 added Home actions and the initial Widgets screen. Treat runtime status as pending the current CI/device evidence.

## Batch 0.13 (part 2) – Sticker geometry hardening

Sticker transform and style models now reject non-finite values, invalid opacity ranges, non-positive dimensions/scales, and arithmetic overflow in bounds or scaled dimensions. This prevents invalid geometry from entering hit-testing, rendering, and persisted sticker state through normal model construction. Focused JUnit regression tests and a repeatable source-contract check were added.

Validation performed in the development environment: the new source-contract check passed 13/13; all six existing source-contract suites passed 93/93; the platform-independent sticker engine Kotlin sources compiled with `kotlinc`, and constructor-invariant smoke checks passed. The Android Gradle build and JUnit execution were not run in this environment, so CI remains the integration gate.


## Batch 0.13 (part 3) – Widget provider discovery compatibility

Added the narrow Android package-visibility query for app-widget providers so `AppWidgetManager.installedProviders` can discover eligible widgets on Android 11+ without requesting broad package visibility. This is a manifest-level compatibility change; device behavior and GitHub CI remain the integration gate.


## Batch 0.14 – UI Consistency Foundation

Introduces shared Compose spacing/shape tokens, the approved blue-violet-green default palette, and the first implementation pass of the Professional Hybrid UI direction on Home and Widgets screens. Home and Widgets now scroll on shorter displays; widget empty/error/provider states have clearer presentation. Widget-host behavior is unchanged. Source-contract checks are included; Android Gradle and device validation remain pending GitHub CI.


### UI consistency — Batch 0.14 Part 2
Sticker Studio now consumes shared design-system spacing and corner tokens. Its status feedback and page-management surfaces use the active Material color scheme while preserving the existing per-world canvas palette.
