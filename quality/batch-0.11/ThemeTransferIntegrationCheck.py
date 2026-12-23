from pathlib import Path
root = Path(__file__).resolve().parents[2]
screen = (root / 'app/src/main/java/com/stickerlauncher/app/ThemeLibraryScreen.kt').read_text()
repo = (root / 'app/src/main/java/com/stickerlauncher/app/ThemeCatalogRepository.kt').read_text()
checks = {
    'SAF import contract registered': 'ActivityResultContracts.OpenDocument()' in screen,
    'SAF export contract registered': 'ActivityResultContracts.CreateDocument' in screen,
    'import action visible': 'Import theme package' in screen and 'importLauncher.launch' in screen,
    'export action visible per theme': 'Text("Export")' in screen and 'exportLauncher.launch' in screen,
    'import copies selected content URI': 'contentResolver.openInputStream(uri)' in screen,
    'temporary import file cleaned': 'finally { stagedFile.delete() }' in screen,
    'temporary export file cleaned': 'finally { archive.delete() }' in screen,
    'import delegates to validated repository': 'repository.installPackage(stagedFile)' in screen,
    'export delegates to package writer': 'ThemePackageWriter.write' in repo,
    'export validates private theme root': 'directory.toPath().startsWith(root.toPath())' in repo,
    'export skips symbolic links': 'Files.isSymbolicLink(file.toPath())' in repo,
    'export checks required package content': all(x in repo for x in ['workspace.json', 'styles.json', 'preview.webp']),
    'stale disconnected-picker message removed': 'Import support will be connected' not in screen,
}
for name, ok in checks.items():
    print(('PASS' if ok else 'FAIL') + ': ' + name)
if not all(checks.values()):
    raise SystemExit(1)
print(f'All {len(checks)} integration source checks passed.')
