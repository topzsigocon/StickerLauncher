# Batch 0.13 (part 2) — Sticker Geometry Hardening

**Status:** Source change prepared; awaiting repository CI confirmation.

## Scope

This patch hardens the platform-independent sticker model only. It does not change UI behavior, database schema, theme packages, launcher navigation, CI workflows, or signing configuration.

## Changes

- `Transform2D` now requires finite coordinates, positive finite dimensions, finite rotation, positive finite scales, and opacity in the finite `0..1` range.
- The model rejects right/bottom bounds and scaled dimensions that overflow to infinity.
- `StickerStyle` now requires finite non-negative outline width and shadow radius, plus finite shadow opacity in `0..1`.
- JUnit regression cases cover NaN, infinity, overflow, negative dimensions, and invalid opacity.
- A Python source-contract check guards the validation contract.

## Validation evidence

| Validation | Result |
|---|---|
| New source-contract check | 13/13 passed |
| Existing six source-contract suites | 93/93 passed |
| Kotlin/JVM compile of sticker engine main sources | Passed with `kotlinc` |
| Runtime constructor-invariant smoke checks | Passed |
| Android Gradle build | Not run in this environment |
| JUnit execution | Not run in this environment |
| Emulator / physical device | Not run |

## Signing and CI protection

No `.github/workflows` file, signing configuration, keystore, alias, or secret name is changed by this patch. No signing key or credential is included. Preserve the existing GitHub signing secrets and their current configuration.

## Integration gate

Upload the patch ZIP to the repository root using the existing Unpack and Build workflow. Review the resulting CI report. If Gradle build or JUnit fails, use the exact CI logs before preparing the next patch.
