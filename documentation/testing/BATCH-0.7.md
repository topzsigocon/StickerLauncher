# Batch 0.7 – Persistent App Drawer Settings

## Implemented
- Preferences DataStore for hidden package names, recent activity IDs, grid columns, icon size, label visibility, and layout personality.
- Recently used strip, ordered by latest launch and capped at 12 stored activity IDs (six shown in the strip).
- Recently installed sorting based on each package’s first-install timestamp.
- App Drawer Studio controls for 3–7 columns, 40–88dp icon size, and label visibility.
- Three visual personalities: Sticker Cards, Clean Grid, and Compact Collection.
- Dynamic package-change receiver while the App Drawer is visible; catalog refreshes on package add/remove/change/replace.
- Stale hidden-package and recent-activity references are pruned after a successful catalog scan.

## Verification status
- Source and configuration checks are performed for this checkpoint.
- Unit test sources are included. Six pure app-catalog logic checks were compiled and executed with kotlinc. Full Gradle/JUnit Android module execution, Android compilation, emulator/device testing remain unverified because the environment does not have the Android SDK/Gradle toolchain installed.
- DataStore 1.3.0 is the stable release selected from the AndroidX release notes (October 21, 2026).

## Design note
The three App Drawer personalities are initial user-selectable layouts, not separate themes. Sticker Cards is the default. Grid and icon-size values are clamped in the persistence layer to prevent invalid settings.
