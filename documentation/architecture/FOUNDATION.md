# Sticker Launcher — Foundation Architecture

## Initial module graph

- `:app`: Android application entry point, HOME role declaration, activity composition.
- `:core:designsystem`: shared theme and visual tokens.
- `:feature:home`: home workspace shell and workspace mode policy.

Dependency direction: `:app` -> `:feature:home` -> `:core:designsystem`; `:app` -> `:core:designsystem`.

Feature modules must not depend on the app module. Domain rules must not be enforced only by Compose controls; mutation entry points must call the workspace policy/domain layer.

## Platform behavior

The main activity declares `MAIN` + `HOME` + `DEFAULT` to qualify as a home activity, plus a separate `MAIN` + `LAUNCHER` filter so the app can also be opened from the app drawer during setup. Package visibility is limited to activities matching `MAIN` + `LAUNCHER`; `QUERY_ALL_PACKAGES` is intentionally not requested.

## SDK policy

- minSdk: 29 (Android 10)
- compileSdk / targetSdk: 37 (pinned for this foundation; validate behavior and policy before release)
- Java bytecode target: 17

## Current scope limits

This is a foundation shell. App discovery, actual freeform rendering, widgets, persistence, theme import/export, folders, locker, and Toucher are not implemented yet.

## Batch 0.6 — App discovery and drawer

- `:feature:appdrawer` owns the launchable-app model, PackageManager adapter, pure catalog filtering/sorting policy, and Compose app drawer.
- App discovery queries `ACTION_MAIN` + `CATEGORY_LAUNCHER`, matching the manifest's narrow `<queries>` declaration.
- API 33+ uses `PackageManager.ResolveInfoFlags`; Android 10–12 use the integer-flags overload.
- App launch uses the exact discovered launcher activity component, rather than guessing a package's front-door activity.
- Search matches display labels and package names. Sorting supports label A–Z, label Z–A, and package name.
- Hidden-app filtering is implemented in the current screen state only. Persistent hidden-app preferences are intentionally deferred to the DataStore/settings integration batch.
- Multiple launcher activities from the same package are represented as separate launchable entries; hiding is package-wide.
