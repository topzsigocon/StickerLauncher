# Batch 0.10 – Theme Preview and Editor Integration

## Scope
- Apply the resolved Mini World canvas palette to sticker selection handles, resize/rotate handles, the Add Sticker action, selected layer rows, and canvas labels.
- Add a non-destructive Theme Library preview dialog based on each installed theme's validated `styles.json` style key.
- Preview can be dismissed without changing the active theme; explicit “Use this theme” performs activation.

## Verification
- Added `CanvasPaletteTest` for scrapbook mapping, case-insensitive keys, and safe fallback.
- Static source review confirms canvas selection accents and toolbar use the palette accent.
- Static source review confirms Theme Library reads style files on `Dispatchers.IO` and offers preview separately from activation.

## Not yet verified
- Full Gradle build and JUnit execution are not available in this environment because the Gradle wrapper JAR and system Gradle are absent.
- Compose runtime rendering and Android device behavior remain pending.
