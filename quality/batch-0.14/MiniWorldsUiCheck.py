from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
source = (ROOT / "app/src/main/java/com/stickerlauncher/app/MiniWorldsScreen.kt").read_text()
repository = (ROOT / "feature/worlds/src/main/java/com/stickerlauncher/feature/worlds/MiniWorldRepository.kt").read_text()

checks = {
    "Mini Worlds uses adaptive card columns": "GridCells.Adaptive(minSize = 292.dp)" in source,
    "all five visual styles have separate palettes": all(f"MiniWorldStyle.{style} -> WorldPalette" in source for style in ["SCRAPBOOK", "MINIMAL", "ARCADE", "CELEBRATION", "STICKER_CARDS"]),
    "world card reflects active state": "active = world.id == activeId" in source and '"✓  Current World"' in source,
    "world switching retains repository transaction path": "repository.switchWorld(world.id)" in source and "db.withTransaction" in repository,
    "page count is surfaced per world": "pageCounts[world.id]" in source,
    "creation allows selecting a world visual style": "repository.createWorld(newName, newStyle)" in source,
    "favorite action remains available": "repository.setFavorite(world.id, !world.isFavorite)" in source,
    "management and page management remain available": "onManage = { managedWorld = world }" in source and "onPages = { showPagesFor = world }" in source,
    "loading and empty states are present": 'CircularProgressIndicator()' in source and '"Your spaces will appear here."' in source,
    "error state uses semantic error color": "MaterialTheme.colorScheme.error" in source,
    "world card uses accessible favorite description": 'contentDescription = "Favorite world"' in source,
}

for name, passed in checks.items():
    print(("PASS" if passed else "FAIL") + " " + name)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
if not all(checks.values()):
    raise SystemExit(1)
