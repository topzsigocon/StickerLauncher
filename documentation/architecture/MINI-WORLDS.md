# Mini Worlds – Batch 0.10

## Purpose
A Mini World is an independent workspace with its own pages and sticker items. The existing Personal workspace ID and page rows are retained during migration.

## Persistence
Room schema version 2 adds `visualStyleKey`, `coverEmoji`, `sortOrder`, `isFavorite`, and `isActive` to `workspaces`. Migration 1→2 supplies non-null defaults and marks the legacy `workspace-personal` row active. Pages and sticker items remain in their existing tables; existing foreign-key cascade behavior is retained.

## Repository behavior
`MiniWorldRepository` creates starter workspaces idempotently, switches worlds/pages, manages names and appearance metadata, duplicates page/sticker records, and prevents deletion of the last world or last page. Duplicated sticker rows retain references to managed asset IDs; assets remain shared and are not copied.

## Current limitations
- The management UI is not yet connected to the app navigation.
- Style keys currently describe world/card identity; the Sticker Studio canvas does not yet apply per-world palettes or textures.
- Page ordering UI and drag-and-drop world ordering are not implemented.
- Native widget portability between worlds is not addressed in this batch.
- Migration and repository behavior still require instrumentation tests and an Android build/device verification.
