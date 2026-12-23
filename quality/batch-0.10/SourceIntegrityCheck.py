from pathlib import Path

root = Path(__file__).resolve().parents[2]
checks = {
    "database version 3": ('core/database/src/main/java/com/stickerlauncher/core/database/StickerLauncherDatabase.kt', 'version = 3'),
    "migrations 1 to 2 and 2 to 3 registered": ('core/database/src/main/java/com/stickerlauncher/core/database/StickerLauncherDatabase.kt', '.addMigrations(MIGRATION_1_2, MIGRATION_2_3)'),
    "legacy Personal preserved": ('core/database/src/main/java/com/stickerlauncher/core/database/StickerLauncherDatabase.kt', "WHERE id = 'workspace-personal'"),
    "migration normalizes active-world flag": ('core/database/src/main/java/com/stickerlauncher/core/database/StickerLauncherDatabase.kt', 'UPDATE workspaces SET isActive = 0'),
    "DAO can detect multiple active worlds": ('core/database/src/main/java/com/stickerlauncher/core/database/WorkspaceDao.kt', 'getActiveWorkspaces()'),
    "active world load": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'getActiveWorkspace()'),
    "page load validates ownership": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'takeIf { it.workspaceId == workspaceId }'),
    "save uses explicit world and page IDs": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'savePage(workspaceId: String, pageId: String'),
    "active page switch is transactional": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'workspaceDao.activateWorkspace(workspaceId, pageId'),
    "starter worlds": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'workspace-favorites'),
    "starter repair enforces one active world": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'activeWorlds.size != 1 || !activePageIsValid'),
    "world deletion checks and mutates in transaction": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'db.withTransaction {\n            val worlds = dao.getAllWorkspaces()\n            require(worlds.size > 1)'),
    "page switch validates ownership inside transaction": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'db.withTransaction {\n            require(dao.getWorkspace(worldId) != null)'),
    "page deletion validates count inside transaction": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'db.withTransaction {\n            val world = dao.getWorkspace(worldId) ?: error("Mini World not found")\n            val pages = dao.getPagesForWorkspace(worldId)\n            require(pages.size > 1)'),
    "last world guard": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'At least one Mini World must remain'),
    "last page guard": ('feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt', 'At least one page must remain in each world'),
    "editor page selector": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'DropdownMenu(expanded = pageMenuExpanded'),
    "previous and next page controls": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', '‹ Previous'),
    "switch flushes current page first": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'savePage(oldWorldId, oldPageId, stickers)'),
    "page-specific undo history": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'pageHistories[snapshot.pageId]'),
    "new pages remain empty": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'mutableStateOf<List<StickerDocument>>(emptyList())'),
    "page creation validates name": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'Page name cannot be empty'),
    "page creation verifies world": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'getWorkspace(workspaceId) ?: error("Mini World not found")'),
    "page rename verifies ownership": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'getPage(pageId)?.workspaceId == workspaceId'),
    "page reorder uses temporary indices": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', '10_000 + index'),
    "page deletion protects final page": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt', 'pages.size > 1'),
    "active page replacement stored": ('core/database/src/main/java/com/stickerlauncher/core/database/WorkspaceDao.kt', 'setWorkspaceActivePage'),
    "page manager dialog": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'Text("Manage pages")'),
    "create page action in editor": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'Text("+ Create page")'),
    "rename page action in editor": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'Text("Save name")'),
    "delete confirmation warns about data": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'This permanently deletes the page and its sticker layout.'),
    "active page saved before delete": ('feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt', 'savePage(activeWorkspaceId, activePageId, stickers)'),
}
failed = []
for label, (relative, needle) in checks.items():
    if needle not in (root / relative).read_text():
        failed.append(label)
        print(f"FAIL: {label}")
    else:
        print(f"PASS: {label}")
if failed:
    raise SystemExit(f"{len(failed)} source checks failed: {', '.join(failed)}")
preview = root / "documentation/previews/sticker-studio-page-management.png"
if not preview.is_file() or preview.read_bytes()[:8] != b"\x89PNG\r\n\x1a\n":
    raise SystemExit("FAIL: page management preview is missing or invalid PNG")
print("PASS: page management preview is valid PNG")
print(f"All {len(checks) + 1} source integrity checks passed.")
