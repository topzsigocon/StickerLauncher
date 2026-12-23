# Workspace Persistence and Asset Management

## Storage boundaries

- Room database: `sticker_launcher.db` in app-private storage.
- Imported media: `files/sticker-assets/` in app-private storage.
- Database asset paths: relative paths only; never retain Gallery content URIs as the durable asset source.
- Bitmap cache: process-local, memory-bounded LRU; it is disposable and never the source of truth.

## Relational model

```text
Workspace 1 ─── * WorkspacePage 1 ─── * StickerItem
                                         │
                                         └── 0..1 Asset
```

`StickerItem.assetId` is nullable for generated/vector/fallback stickers. When populated, a foreign key protects the referenced asset from deletion. Workspace/page deletion cascades to child records; asset deletion uses RESTRICT semantics.

## Save and restore

1. Create or load the default Personal workspace and first page.
2. Read sticker rows ordered by `zIndex`.
3. Resolve asset paths only beneath the managed `sticker-assets` directory.
4. Decode images off the main thread and place them in the bounded LRU cache.
5. Persist edits using a 400 ms debounce.
6. Replace a page snapshot inside a Room transaction, so readers do not observe a partially replaced list.

## Asset lifecycle

- Import copies bytes into managed storage, computes SHA-256, and records MIME type and byte count.
- Asset records store relative paths, not absolute paths.
- Cleanup checks the number of sticker references before removing an asset.
- Canonical-path validation rejects traversal and external absolute paths.
- Missing asset files do not invalidate the rest of the workspace; the sticker document remains available for later repair/relinking.

## Migration policy

Room schema export is enabled. Future schema changes must add explicit, tested migrations and retain previous schema JSON files. Destructive migration is intentionally not enabled.
