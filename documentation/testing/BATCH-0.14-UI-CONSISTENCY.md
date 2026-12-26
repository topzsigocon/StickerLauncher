# Batch 0.14 – UI Consistency Foundation

## Scope

This batch begins implementation of the approved Professional Hybrid visual direction: a creative sticker canvas supported by clean, organized controls and professional navigation surfaces.

## Changes

- Added shared Compose geometry tokens for page spacing, section spacing, cards, controls, and sticker tiles.
- Updated the default application palette to blue `#2563EB`, violet `#8B5CF6`, and green `#16A34A`.
- Refined the Home screen to use semantic Material color roles and shared shape/spacing tokens.
- Added vertical scrolling to the Home screen so content remains reachable on shorter displays.
- Refined the Widgets screen with a clearer heading, actionable empty state, semantic error surface, consistent widget cards, and provider-empty handling.
- Kept widget-host allocation, binding, configuration, and removal behavior unchanged.

## Validation

- `quality/batch-0.14/UiConsistencyCheck.py`: 16 source-contract checks.
- Android Gradle build, Compose compiler, emulator, and physical-device validation are not performed in this environment; GitHub CI remains the integration gate.

## Compatibility and safety

- No manifest, permission, database, signing, keystore, or GitHub workflow changes.
- No broad package visibility permission added.
- Existing theme variants remain intact; this palette change applies to the default `sticker_cards` style.
