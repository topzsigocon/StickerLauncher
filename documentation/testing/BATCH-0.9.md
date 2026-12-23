# Batch 0.9 – Workspace Persistence and Asset Management

## Added
- `core:database` Room module with workspace, page, sticker item, and asset entities.
- Foreign-key relationships: workspace → pages → sticker items; sticker asset references are protected with `RESTRICT` deletion.
- Room DAOs and database singleton; schema export configured for generated migration artifacts.
- `StickerWorkspaceRepository` loads/creates the default Personal workspace and saves page snapshots transactionally.
- Sticker Studio restores its last saved page and debounces saves after edits.
- Imported assets are registered with MIME type, relative managed path, byte size, SHA-256, and creation timestamp.
- Managed asset path validation prevents path traversal during cleanup.
- Bounded LRU bitmap cache with memory-based sizing and eviction cleanup.
- Unit tests for managed asset path acceptance and traversal rejection.

## Data safety decisions
- Database file is app-private: `sticker_launcher.db`.
- Imported images remain in app-private `files/sticker-assets/` storage.
- Database stores relative paths, not external Gallery URIs or absolute paths.
- Workspace item replacement occurs in a Room transaction.
- Asset deletion is refused while any sticker references the asset; database foreign key also enforces this.
- Room schema export is enabled. Future schema changes must add explicit migrations; destructive migration is not enabled.
- A 400 ms save debounce reduces redundant writes while keeping edits promptly persisted.

## Verification status
- Static project/module checks and ZIP integrity checks performed.
- Managed asset path policy tests added; full Gradle/JUnit execution is pending because this environment does not have the Android SDK/Gradle toolchain.
- Full Android/Compose compilation, Room KSP generation, migration runtime checks, and device restart/recovery tests are not claimed as passed.
