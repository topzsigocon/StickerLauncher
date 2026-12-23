# Batch 0.10 – Theme and Asset Isolation Review (WIP)

## Scope

Review asset ownership across Mini World duplication/deletion and harden import registration and asset removal. This is not a theme archive implementation.

## Changes

- Newly imported image files are discarded if Room registration fails.
- Unreferenced asset deletion now removes the database row transactionally before deleting file bytes. The sticker-to-asset `RESTRICT` foreign key is the final concurrency guard.
- Added an orphan-file pruning operation for interrupted imports and failed post-delete cleanup. It must run only when imports are not active.
- Documented that Mini World duplication shares immutable asset records and duplicates only sticker references; deleting one world cannot delete shared assets while another sticker row references them.
- Documented requirements for future self-contained theme archives. Theme export/import itself remains out of scope.

## Verification

- Static source assertions: pending execution in this checkpoint.
- Unit test source added for rejecting a directory path as an asset file.
- Gradle compilation, Room runtime behavior, emulator/device tests: not run in this environment.
