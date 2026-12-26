from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
MANIFEST = ROOT / "app/src/main/AndroidManifest.xml"
ACTIVITY = ROOT / "app/src/main/java/com/stickerlauncher/app/MainActivity.kt"
WIDGETS = ROOT / "app/src/main/java/com/stickerlauncher/app/WidgetsScreen.kt"
manifest_text = MANIFEST.read_text(encoding="utf-8")
activity = ACTIVITY.read_text(encoding="utf-8")
widgets = WIDGETS.read_text(encoding="utf-8")
root = ET.fromstring(manifest_text)
android = "{http://schemas.android.com/apk/res/android}"
queries = root.find("queries")
query_actions = [] if queries is None else [
    action.get(android + "name")
    for intent in queries.findall("intent")
    for action in intent.findall("action")
]
checks = {
    "Android manifest parses as XML": root.tag == "manifest",
    "widget-provider visibility query is declared": "android.appwidget.action.APPWIDGET_UPDATE" in query_actions,
    "broad package visibility is not requested": "android.permission.QUERY_ALL_PACKAGES" not in manifest_text,
    "widget provider discovery uses installedProviders": "installedProviders" in widgets,
    "widget host starts with Activity lifecycle": "widgets.host.startListening()" in activity,
    "widget host stops with Activity lifecycle": "widgets.host.stopListening()" in activity,
}
failed = [name for name, ok in checks.items() if not ok]
for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + ": " + name)
if failed:
    raise SystemExit(f"{len(failed)}/{len(checks)} checks failed")
print(f"All {len(checks)} widget visibility source checks passed.")
