# Sticker Engine – Initial Design

## Boundaries

`engine:sticker` owns platform-independent document and geometry primitives. It does not depend on Compose, Android `Context`, or persistence. `feature:editor` owns the Compose canvas, Android image picker integration, and app-private asset import adapter.

## Core model

- `StickerDocument`: identity, optional asset reference, title, transform, layer state, style, and fallback preview color.
- `Transform2D`: workspace position, dimensions, rotation, scale, and opacity.
- `LayerProperties`: Z-order, visibility, and edit lock.
- `StickerStyle`: outline and shadow parameters.

## Interaction pipeline

1. Convert pointer coordinates into workspace coordinates.
2. Resolve the topmost selectable visible/unlocked layer.
3. Apply move, resize, rotate, or two-pointer transform to the selected document.
4. Commit immutable workspace snapshots to bounded undo/redo history.
5. Render visible layers in ascending Z-order.

## Asset import

The picker returns a content URI. `StickerAssetStore` validates image MIME type, streams a bounded copy into app-private storage, computes SHA-256, and returns a stable asset record. The original URI is not stored as the long-term asset source.

## Asset ownership and lifecycle (Batch 0.10 WIP)

- Imported image bytes are copied into the app-private `files/sticker-assets/` directory; a Gallery/content URI is not retained as the durable source.
- Sticker rows reference an asset through a Room foreign key with `RESTRICT` deletion semantics. Duplicating a Mini World duplicates sticker rows while sharing the immutable asset record; deleting one world therefore does not invalidate another world's stickers.
- If registration of a newly copied file fails, the editor discards that unregistered copy.
- Asset removal first deletes the unreferenced database row inside a Room transaction. The foreign key prevents removal while any sticker row still references the asset. Only after the transaction succeeds is the managed file deleted. A failed file deletion leaves an orphan file, not a database record pointing at missing bytes.
- `pruneOrphanAssetFiles()` removes files in the managed asset directory that have no corresponding database record. Run this only during an exclusive maintenance/startup window, not concurrently with an import.
- Theme export/import is not yet implemented. Future `.sttheme` packages must copy assets into a package-owned asset namespace, validate checksums and archive paths, and never make a theme depend on an external Gallery URI or another theme's mutable files.
