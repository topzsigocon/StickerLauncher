# Batch 0.8 – Sticker Engine Foundation

## Delivered

- `engine:sticker`: UI-independent sticker document, transform, layer, hit-test, topmost-selection, and bounded undo/redo history primitives.
- `feature:editor`: initial Compose Sticker Studio screen and editor interaction layer.
- Image import through Android's system content picker; selected image bytes are copied to app-private `filesDir/sticker-assets` rather than retaining a Gallery URI.
- SHA-256 recorded for imported assets; image MIME validation and a 25 MiB per-image import limit.
- Image decode is sampled to a maximum 2048px edge for the editor preview.
- Sticker selection, drag-to-move, corner resize, rotation handle, two-pointer transform gesture, layer ordering, visibility, locking, duplicate, and undo/redo foundations.
- Editor entry point added to the home screen.

## Verification

- Standalone Kotlin compilation of the engine model/history: passed.
- Executable engine smoke checks: 6/6 passed (hit testing, outside bounds, topmost layer, undo, redo, redo-branch invalidation).
- Project module wiring and required source-file checks: passed.
- Full Android Gradle build, Compose compiler, instrumentation tests, emulator tests, and physical-device tests: not run; Android SDK and Gradle are unavailable in this environment.

## Known limitations

- The editor's sample stickers are in-memory starter content; workspace persistence and asset database records are not yet integrated.
- Imported bitmap previews are held in a screen-scoped in-memory map. A production-grade bounded LRU cache and lifecycle/memory-pressure policy remain future work.
- The current editor is a foundation, not a finished vector editor. Crop/mask editing, grouping, multi-select, alignment guides, asset cleanup/reference counting, and transactional workspace saving are not included yet.
- Two-pointer transforms currently apply to the selected sticker; fine-grained gesture arbitration and coordinate-space tests still need Android UI testing.
- Rotation-aware hit testing uses the model transform; renderer and hit-test parity must be validated on device before release.

## Compatibility

The modules retain `minSdk = 29`. Image selection uses `ActivityResultContracts.GetContent`, and imported files are stored internally so deletion of the original Gallery item does not break the imported copy.
