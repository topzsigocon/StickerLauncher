# Batch 0.10 – Live Theme Application Foundation

- Added a bounded `styles.json` style-key reader with an explicit allowlist.
- Added shared Material 3 palettes for scrapbook, minimal, arcade, celebration, and default styles.
- MainActivity resolves the active installed theme style on return from Theme Library and applies it to the shared Compose MaterialTheme.
- Added unit tests for supported, unknown, and oversized style documents.

Limitations: only the shared Material 3 color scheme is applied. Sticker canvas rendering, typography, shapes, wallpaper, transitions, and per-component theme assets are not yet driven by installed themes. Tests have been authored but require Gradle/JUnit execution.
