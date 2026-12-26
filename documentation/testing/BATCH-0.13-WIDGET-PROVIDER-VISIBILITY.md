# Batch 0.13 (part 3) – Widget Provider Discovery Compatibility

## Scope

Android 11 (API 30) and later filter package queries. Sticker Launcher enumerates widget providers through `AppWidgetManager.installedProviders`; without an appropriate package-visibility declaration, providers from other packages may be omitted.

## Change

Added the narrow `<queries>` intent action `android.appwidget.action.APPWIDGET_UPDATE` to the application manifest. This makes matching widget-provider packages visible for the relevant discovery flow without requesting `QUERY_ALL_PACKAGES`. Existing `AppWidgetHost.startListening()` / `stopListening()` Activity lifecycle handling remains unchanged.

## Validation

Run `python quality/batch-0.13/WidgetProviderVisibilityCheck.py`. This source-contract check verifies XML parsing, the exact query action, absence of broad package visibility, installed-provider enumeration, and existing host lifecycle hooks.

This is not a substitute for Android Gradle CI or on-device testing. Confirm provider discovery on Android 10 and Android 11+ devices/emulators when available.
