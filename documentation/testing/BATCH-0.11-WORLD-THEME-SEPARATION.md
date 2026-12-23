# Batch 0.11 — World and Installed Theme Separation

## Integration rule

Installed themes and Mini World appearance are separate scopes:

- The active installed theme supplies the application chrome style.
- Each Mini World's persisted `visualStyleKey` supplies that world's canvas style.
- Switching or activating an installed theme must not rewrite any workspace row.
- Switching Mini Worlds must not change the installed-theme catalog's active flag.
- Unknown or missing keys resolve to the stable `sticker_cards` fallback.

## Source changes

- Added `WorldThemeIntegrationPolicy` with separate resolvers for application chrome and world canvas.
- `MainActivity` resolves the installed theme through the application-chrome resolver.
- `StickerEditorRoute` resolves the loaded workspace style through the world-canvas resolver.
- Added the `feature:worlds` dependency to the editor module so the same policy is used by the editor rather than duplicated.
- Added unit tests for normalization, scope separation, and fallback behavior.

## Verification

- `WorldThemeSeparationCheck.py`: 8 static source assertions passed.
- `ThemeTransferIntegrationCheck.py`: 13 static source assertions passed.
- Batch 0.10 workspace source-integrity check: 33 assertions passed.
- Theme Library source check: 17 assertions passed.

These are source-level checks, not JUnit execution or an Android build. The Gradle wrapper JAR and system Gradle are unavailable in this environment, so Android/Compose compilation, JUnit, SAF device behavior, and physical-device rendering remain unverified.
