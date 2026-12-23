# Batch 0.6 — Verification plan and status

## Automated unit tests authored

- Case-insensitive label search.
- Package-name search.
- Hidden-app filtering for normal and hidden views.
- Ascending and descending label sort order.

## Platform behavior covered by implementation

- Android API 29–32: legacy `queryIntentActivities(Intent, int)` overload.
- Android API 33+: `queryIntentActivities(Intent, ResolveInfoFlags)` overload.
- Launcher discovery intent is restricted to `ACTION_MAIN` + `CATEGORY_LAUNCHER`.
- Launch targets the exact discovered activity component.

## Not yet verified on a device or emulator

- Gradle sync and dependency resolution.
- Kotlin/Compose compilation and unit-test execution.
- Runtime package visibility on OEM Android builds.
- Actual app icon rendering and app launch behavior.
- Persisting hidden apps (planned with DataStore).
