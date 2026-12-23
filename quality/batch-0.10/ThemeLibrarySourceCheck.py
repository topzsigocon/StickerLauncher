from pathlib import Path
root = Path(__file__).resolve().parents[2]
repo = root / "app/src/main/java/com/stickerlauncher/app/ThemeCatalogRepository.kt"
ui = root / "app/src/main/java/com/stickerlauncher/app/ThemeLibraryScreen.kt"
main = root / "app/src/main/java/com/stickerlauncher/app/MainActivity.kt"
home = root / "feature/home/src/main/java/com/stickerlauncher/feature/home/HomeRoute.kt"
checks = {
    "repository exposes installed theme list": "suspend fun listInstalled()" in repo.read_text(),
    "repository exposes active theme": "suspend fun getActive()" in repo.read_text(),
    "theme library lists installed themes": "LazyColumn" in ui.read_text() and "repository.listInstalled()" in ui.read_text(),
    "theme activation action": "repository.activate(theme.id)" in ui.read_text(),
    "theme favorite action": "repository.setFavorite" in ui.read_text(),
    "theme rename dialog": "Rename theme" in ui.read_text(),
    "delete confirmation": "Delete ${target.name}?" in ui.read_text(),
    "active theme delete warning": "active theme cannot be deleted" in ui.read_text(),
    "main activity routes theme library": "ThemeLibraryScreen(" in main.read_text(),
    "home themes action wired": "onOpenThemes = { showThemes = true }" in main.read_text() and "onOpenThemes" in home.read_text(),
    "theme details inventory action": "repository.getStorageDetails(theme.id)" in ui.read_text(),
    "theme storage size and file count displayed": "formatThemeBytes(inventory.totalBytes)" in ui.read_text() and "inventory.fileCount" in ui.read_text(),
    "asset inventory displayed": "inventory.assetFiles.take(8)" in ui.read_text(),
    "storage inspection rejects paths outside theme root": "!directory.toPath().startsWith(root.toPath())" in repo.read_text(),
    "storage inspection skips symbolic links": "Files.isSymbolicLink(child.toPath())" in repo.read_text(),
    "duplicate import is safely rejected": "Theme is already registered" in repo.read_text(),
    "quarantine collision is rejected": "if (quarantine.exists()) return false" in repo.read_text(),
}
for name, ok in checks.items(): print(("PASS" if ok else "FAIL") + " " + name)
raise SystemExit(0 if all(checks.values()) else 1)
