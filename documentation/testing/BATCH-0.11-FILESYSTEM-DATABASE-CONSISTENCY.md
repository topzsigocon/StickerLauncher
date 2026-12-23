# Batch 0.11 – Filesystem and Database Consistency

## Scope

This checkpoint adds startup reconciliation for theme package directories and sticker assets. It addresses process-death windows where a filesystem operation may finish before its corresponding Room transaction (or vice versa).

## Theme recovery behavior

- A `.themeId.delete-*` quarantine is restored when the Room catalog row still exists and the canonical destination is absent.
- A delete quarantine is removed when its catalog row is already gone, completing a deletion interrupted after the database commit.
- A `.themeId.backup-*` directory is restored if the catalog still references the theme and the destination is absent; otherwise it is cleaned when a destination is already present or no catalog row remains.
- A `.themeId.incoming-*` directory is treated as transient and removed during startup recovery.
- Unknown hidden entries are deliberately left untouched for diagnosis.
- Catalog rows whose install path is not the expected direct child or whose directory is missing are removed through a Room transaction.
- Unregistered direct-child directories are removed only when a bounded manifest parse confirms that the manifest theme ID matches the directory name.
- Transient import staging entries are cleaned at startup.

## Sticker asset recovery behavior

- After world/page cascade deletes, asset rows are checked against sticker reference counts.
- Unreferenced rows are deleted transactionally before their private files are removed.
- Unregistered files left by interrupted imports or failed file cleanup are pruned separately.
- Referenced assets are retained. This process does not delete assets still referenced by any sticker.

## Startup ordering

`MainActivity` waits for theme and asset reconciliation to finish before resolving the active theme style. This avoids rendering from a stale catalog during startup recovery.

## Verification boundaries

`quality/batch-0.11/FilesystemDatabaseConsistencyCheck.py` is a static source-contract check. It does not execute Room transactions, simulate process death, validate actual filesystem crash behavior, or replace Android instrumentation tests. Full Android Gradle build, JUnit, emulator, and physical-device testing remain outstanding.
