# Batch 0.10 – Theme Installation Engine

## Implemented
- Added a platform-independent installation engine for previously staged `.sttheme` directories.
- Validates the manifest format, schema, theme ID, metadata and declared asset count before installation.
- Rejects duplicate theme IDs by default; replacement is an explicit policy.
- Copies into a private incoming directory and publishes by directory move.
- For replacement, moves the prior installation to a backup and restores it if publication fails.
- Rejects unsafe staged paths and verifies destination containment.

## Verification
- Standalone Kotlin compilation of all `engine:theme` main sources: passed.
- Added JUnit tests for successful installation and duplicate-ID rejection. The JUnit suite was not executed in this environment.
- Full Android/Gradle build and device tests remain pending.

## Scope note
This engine installs files into a themes directory. Database registration, UI integration, and asset reference counting are separate follow-up work. It assumes the input staging directory was produced by `ThemePackageImporter`; it does not independently re-run archive checksum verification.
