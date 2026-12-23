# Batch 0.10 – Theme Package Foundation

## Added
- `engine:theme` module independent of UI and database modules.
- Versioned `ThemeManifest` contract (`sticker-launcher-theme`, schema 1).
- Manifest validation for format, schema, ID, name, app version, timestamp, and asset count.
- ZIP inspection policy with required root files, duplicate path rejection, path traversal and absolute path rejection, per-entry and total uncompressed size limits, and entry count limits.
- Unit tests for current manifest acceptance, unsupported schema/unsafe IDs, and unsafe archive paths.

## Package layout contract
- `manifest.json`
- `workspace.json`
- `styles.json`
- `preview.webp`
- `checksums.json`
- `assets/**`

## Not implemented yet
- JSON serialization/deserialization.
- SHA-256 checksum manifest parsing and per-file digest verification.
- Export writer, staging directory, and atomic import/rollback.
- UI for import/export.

## Verification
- Source-level checks are not a substitute for Gradle compilation or Android runtime tests.
- Gradle wrapper JAR is absent in this checkpoint; compilation and JUnit execution remain unverified.
