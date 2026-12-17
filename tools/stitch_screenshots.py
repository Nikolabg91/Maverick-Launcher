#!/usr/bin/env python3
"""Stitches the Paparazzi tiles (r0c0, r0c1, r1c0, r1c1) into screenshots/<screen>.png (1920x1080).

Usage (from the project root):
    ./gradlew recordPaparazziDebug --no-daemon && python3 tools/stitch_screenshots.py
"""
import re
import sys
from collections import defaultdict
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "app/src/test/snapshots/images"
OUT = ROOT / "screenshots"
NAMES = {
    "home": "01_home",
    "homeSlider": "02_home_slide_bar",
    "homeBigBubble": "03_home_big_bubble",
    "homeDockOpen": "05_home_dock",
    "dockSlider": "06_dock_slide_bar",
    "dockSwirl": "07_dock_swirl",
    "homeNoProfile": "08_home_no_profile_gradient",
    "homeSerbian": "09_home_serbian",
    "media": "10_cinema_movies",
    "mediaSeries": "11_cinema_series",
    "mediaYoutube": "12_cinema_tube",
    "search": "13_search",
    "music": "14_music",
    "musicSources": "15_music_app_picker",
    "settings": "16_settings",
    "settingsSlideBar": "17_settings_slide_bar",
    "settingsGeneral": "18_settings_general_launcher",
    "settingsSound": "19_settings_sound",
    "settingsUpdate": "20_settings_update",
    "updateDialog": "21_update_dialog",
    "settingsAppearance": "22_settings_appearance",
    "settingsClock": "33_settings_clock",
    "homeSetupDialog": "34_home_setup_prompt",
    "settingsDebug": "35_settings_diagnostics",
    "homeNeon": "36_home_neon",
    "dockNeon": "37_dock_neon",
    "settingsNeon": "38_settings_neon",
    "settingsApps": "23_settings_apps",
    "settingsAppsLock": "24_settings_app_lock",
    "settingsProfile": "25_settings_profiles",
    "pinDialog": "26_pin",
    "appPicker": "27_tv_app_picker",
    "remoteQr": "28_remote_qr",
}

tiles = defaultdict(dict)
for f in SRC.glob("*_ScreenshotTest_*_r?c?.png"):
    m = re.search(r"_ScreenshotTest_(\w+?)_r(\d)c(\d)\.png$", f.name)
    if m:
        tiles[m.group(1)][(int(m.group(2)), int(m.group(3)))] = f

if not tiles:
    sys.exit(f"No tiles in {SRC}")

def save(img, out):
    """Writes only when the picture changed (no git churn from re-encoding the same pixels)."""
    if out.exists():
        old = Image.open(out).convert("RGB")
        if old.size == img.size and old.tobytes() == img.tobytes():
            return False
    img.save(out)
    return True


OUT.mkdir(exist_ok=True)
for test, parts in sorted(tiles.items()):
    w, h = Image.open(parts[(0, 0)]).size
    canvas = Image.new("RGB", (w * 2, h * 2))
    for (r, c), path in parts.items():
        canvas.paste(Image.open(path).convert("RGB"), (c * w, r * h))
    out = OUT / f"{NAMES.get(test, test)}.png"
    if save(canvas, out):
        print(out.relative_to(ROOT), canvas.size)

# Phone remote (Paparazzi in module :remote, one image per screen).
REMOTE = ROOT / "remote/src/test/snapshots/images"
for test, name in {"remote": "29_remote", "subSections": "30_remote_sections", "results": "31_remote_search", "remoteSerbian": "32_remote_serbian"}.items():
    src = REMOTE / f"com.maverick.remote_RemoteShots_{test}.png"
    out = OUT / f"{name}.png"
    # Only a fresh render (newer than the published picture); otherwise an old snapshot left from
    # an earlier :remote run would overwrite a newer screenshot when only the launcher was rendered.
    if src.exists() and (not out.exists() or src.stat().st_mtime > out.stat().st_mtime):
        if save(Image.open(src).convert("RGB"), out):
            print(out.relative_to(ROOT))
