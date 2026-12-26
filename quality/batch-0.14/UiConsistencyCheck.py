from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
home = (ROOT / "feature/home/src/main/java/com/stickerlauncher/feature/home/HomeRoute.kt").read_text()
widgets = (ROOT / "app/src/main/java/com/stickerlauncher/app/WidgetsScreen.kt").read_text()
theme = (ROOT / "core/designsystem/src/main/java/com/stickerlauncher/core/designsystem/StickerLauncherTheme.kt").read_text()
tokens = (ROOT / "core/designsystem/src/main/java/com/stickerlauncher/core/designsystem/StickerUiTokens.kt").read_text()

checks = {
    "home screen supports vertical scrolling": "verticalScroll(rememberScrollState())" in home,
    "home uses shared page spacing": "StickerUiTokens.PagePadding" in home,
    "home uses shared card geometry": "StickerUiTokens.CardCorner" in home,
    "home uses theme primary container": "MaterialTheme.colorScheme.primaryContainer" in home,
    "home uses theme surface colors": "MaterialTheme.colorScheme.surface" in home,
    "home quick actions use shared control shape": "StickerUiTokens.ControlCorner" in home,
    "widgets screen supports vertical scrolling": "verticalScroll(rememberScrollState())" in widgets,
    "widgets empty state is actionable": "Choose a widget" in widgets,
    "widgets provider list handles empty providers": "No compatible widgets are currently available." in widgets,
    "widget cards use shared card geometry": "StickerUiTokens.CardCorner" in widgets,
    "widget error uses semantic error colors": "MaterialTheme.colorScheme.errorContainer" in widgets,
    "default brand primary is blue": "Color(0xFF2563EB)" in theme,
    "default brand secondary is violet": "Color(0xFF8B5CF6)" in theme,
    "default brand accent is green": "Color(0xFF16A34A)" in theme,
    "shared tokens define hybrid card radius": "val CardCorner = 24.dp" in tokens,
    "shared tokens define sticker corner radius": "val StickerCorner = 22.dp" in tokens,
}

for name, passed in checks.items():
    print(("PASS" if passed else "FAIL") + " " + name)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
if not all(checks.values()):
    raise SystemExit(1)
