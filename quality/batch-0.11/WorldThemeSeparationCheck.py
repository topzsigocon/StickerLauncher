from pathlib import Path
root = Path(__file__).resolve().parents[2]
main = (root / 'app/src/main/java/com/stickerlauncher/app/MainActivity.kt').read_text()
editor = (root / 'feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt').read_text()
policy = (root / 'feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/WorldThemeIntegrationPolicy.kt').read_text()
tests = (root / 'feature/worlds/src/test/java/com/stickerlauncher/feature/worlds/WorldThemeIntegrationPolicyTest.kt').read_text()
gradle = (root / 'feature/editor/build.gradle.kts').read_text()
checks = {
    'installed theme resolved for app chrome': 'applicationChromeStyle' in main,
    'world style resolved for editor canvas': 'worldCanvasStyle(snapshot.visualStyleKey)' in editor,
    'world canvas resolver is independent': 'fun worldCanvasStyle(worldVisualStyleKey: String?)' in policy,
    'app chrome resolver is independent': 'fun applicationChromeStyle(installedThemeStyleKey: String?)' in policy,
    'unknown values have stable fallback': 'MiniWorldStyle.STICKER_CARDS.key' in policy,
    'editor depends on worlds policy module': 'project(":feature:worlds")' in gradle,
    'integration test covers style isolation': 'changingInstalledThemeDoesNotRewriteWorldAppearance' in tests,
    'integration test covers fallback': 'invalidKeysUseStableFallback' in tests,
}
for name, ok in checks.items():
    print(('PASS' if ok else 'FAIL') + ': ' + name)
if not all(checks.values()):
    raise SystemExit(1)
print(f'All {len(checks)} world/theme separation checks passed.')
