from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MODEL = ROOT / "engine/sticker/src/main/java/com/stickerlauncher/engine/sticker/StickerDocument.kt"
TESTS = ROOT / "engine/sticker/src/test/java/com/stickerlauncher/engine/sticker/StickerGeometryTest.kt"
model = MODEL.read_text(encoding="utf-8")
tests = TESTS.read_text(encoding="utf-8")
checks = {
    "finite sticker position validation": "x.isFinite() && y.isFinite()" in model,
    "finite positive dimensions validation": "width.isFinite() && height.isFinite() && width > 0f && height > 0f" in model,
    "finite right and bottom bounds validation": "(x + width).isFinite() && (y + height).isFinite()" in model,
    "finite rotation validation": "rotationDegrees.isFinite()" in model,
    "finite positive scale validation": "scaleX.isFinite() && scaleY.isFinite() && scaleX > 0f && scaleY > 0f" in model,
    "scaled dimensions overflow validation": "(width * scaleX).isFinite() && (height * scaleY).isFinite()" in model,
    "finite opacity range validation": "opacity.isFinite() && opacity in 0f..1f" in model,
    "finite non-negative outline validation": "outlineWidth.isFinite() && outlineWidth >= 0f" in model,
    "finite non-negative shadow radius validation": "shadowRadius.isFinite() && shadowRadius >= 0f" in model,
    "finite shadow opacity range validation": "shadowOpacity.isFinite() && shadowOpacity in 0f..1f" in model,
    "non-finite transform regression tests": "transformRejectsNonFinitePositionAndRotation" in tests and "transformRejectsNonFiniteScaleAndOpacity" in tests,
    "overflow regression tests": "transformRejectsOverflowingBoundsAndScaledDimensions" in tests,
    "style validation regression tests": "stickerStyleRejectsInvalidDimensionsAndOpacity" in tests,
}
failed = [name for name, ok in checks.items() if not ok]
for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + ": " + name)
if failed:
    raise SystemExit(f"{len(failed)}/{len(checks)} checks failed")
print(f"All {len(checks)} geometry hardening source checks passed.")
