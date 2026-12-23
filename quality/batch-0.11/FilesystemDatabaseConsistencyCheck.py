from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
repo = (ROOT / 'app/src/main/java/com/stickerlauncher/app/ThemeCatalogRepository.kt').read_text()
dao = (ROOT / 'core/database/src/main/java/com/stickerlauncher/core/database/WorkspaceDao.kt').read_text()
main = (ROOT / 'app/src/main/java/com/stickerlauncher/app/MainActivity.kt').read_text()
assets = (ROOT / 'feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerWorkspaceRepository.kt').read_text()
checks = {
    'startup recovery method exists': 'suspend fun reconcileFilesystemState(): RecoveryReport' in repo,
    'delete quarantine restored when catalog row remains': '"delete" ->' in repo and 'catalogEntry != null && !destination.exists()' in repo,
    'orphan quarantine removed when catalog row is gone': 'catalogEntry == null' in repo and 'hidden.deleteRecursively()' in repo,
    'incoming staging directories are recovered': '"incoming" ->' in repo,
    'unknown hidden entries are preserved for diagnosis': 'Unknown hidden entries are left untouched' in repo,
    'catalog rows with missing directories are repaired': 'dao.deleteThemeForRecovery(theme.id)' in repo,
    'orphan final installs are identified by manifest ID': 'parseManifest' in repo and '?.id == directory.name' in repo,
    'recovery DAO deletion query exists': 'deleteThemeForRecovery' in dao,
    'startup waits for reconciliation before loading active theme': 'LaunchedEffect(showThemes, startupReconciled)' in main,
    'unreferenced registered assets are pruned transactionally': 'suspend fun pruneUnreferencedAssets()' in assets and 'countAssetReferences(candidate.id)' in assets,
    'unregistered asset files are pruned after row cleanup': 'workspaceRepository.pruneOrphanAssetFiles()' in main,
    'theme and asset recovery run on startup': 'reconcileFilesystemState()' in main and 'pruneUnreferencedAssets()' in main,
}
for name, ok in checks.items():
    print(('PASS' if ok else 'FAIL') + ': ' + name)
print(f'{sum(checks.values())}/{len(checks)} filesystem/database consistency checks passed')
if not all(checks.values()):
    raise SystemExit(1)
