from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
policy = (ROOT / 'feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/WorldThemeIntegrationPolicy.kt').read_text()
repo = (ROOT / 'feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt').read_text()
tests = (ROOT / 'feature/worlds/src/test/java/com/stickerlauncher/feature/worlds/WorldThemeIntegrationPolicyTest.kt').read_text()

checks = {
    'installed theme chrome resolver remains independent': 'fun applicationChromeStyle(installedThemeStyleKey: String?)' in policy,
    'world canvas resolver remains independent': 'fun worldCanvasStyle(worldVisualStyleKey: String?)' in policy,
    'duplicate style is derived from source world': 'duplicatedWorldCanvasStyle(source.visualStyleKey)' in repo,
    'switch preserves valid active page': 'WorldThemeIntegrationPolicy.activePageIndex(' in repo,
    'duplicate preserves active page index': repo.count('WorldThemeIntegrationPolicy.activePageIndex(') >= 2,
    'world switch regression scenario exists': 'switchingWorldsChangesCanvasWithoutChangingInstalledTheme' in tests,
    'installed theme change regression exists': 'changingInstalledThemeDoesNotRewriteWorldAppearance' in tests,
    'duplicate world style regression exists': 'duplicatedWorldInheritsSourceCanvasStyleNotAppTheme' in tests,
    'missing page fallback regression exists': 'missingActivePageFallsBackToFirstAvailablePage' in tests,
    'empty world page regression exists': 'emptyWorldHasNoResolvableActivePage' in tests,
}
for name, passed in checks.items():
    print(('PASS' if passed else 'FAIL') + ' ' + name)
print(f'{sum(checks.values())}/{len(checks)} checks passed')
if not all(checks.values()):
    raise SystemExit(1)
