from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
GRADLE = (ROOT / "feature/editor/build.gradle.kts").read_text()
ROUTE = (ROOT / "feature/editor/src/main/java/com/stickerlauncher/feature/editor/StickerEditorRoute.kt").read_text()
CHECKS = {
    "editor depends on shared design system": 'implementation(project(":core:designsystem"))' in GRADLE,
    "editor imports shared tokens": "import com.stickerlauncher.core.designsystem.StickerUiTokens" in ROUTE,
    "shared page padding applied": ".padding(StickerUiTokens.PagePadding)" in ROUTE,
    "shared canvas corner token applied": "RoundedCornerShape(StickerUiTokens.LargeCardCorner)" in ROUTE,
    "status feedback uses themed surface": "MaterialTheme.colorScheme.surfaceVariant" in ROUTE and "MaterialTheme.colorScheme.onSurfaceVariant" in ROUTE,
    "page-management surfaces use theme colors": "MaterialTheme.colorScheme.primaryContainer" in ROUTE,
    "world canvas palette preserved": "CanvasPalette.fromStyleKey(canvasStyleKey)" in ROUTE,
    "sticker gesture detector preserved": "awaitEachGesture" in ROUTE,
    "sticker history preserved": "commitHistory(stickers)" in ROUTE,
    "workspace save path preserved": "workspaceRepository.savePage" in ROUTE,
    "sticker bitmap rendering preserved": "drawImage(" in ROUTE,
    "page management preserved": "managePagesExpanded" in ROUTE,
}
for label, passed in CHECKS.items():
    print(("PASS" if passed else "FAIL") + " — " + label)
if not all(CHECKS.values()):
    raise SystemExit(1)
print(f"{len(CHECKS)}/{len(CHECKS)} checks passed")
