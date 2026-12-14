#!/usr/bin/env python3
"""Spaja Paparazzi delove (r0c0, r0c1, r1c0, r1c1) u screenshots/<ekran>.png (1920x1080).

Upotreba (iz korena projekta):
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
    "home": "01_pocetna",
    "homeDockOpen": "02_pocetna_traka",
    "media": "03_bioskop_filmovi",
    "mediaSeries": "04_bioskop_serije",
    "mediaYoutube": "05_bioskop_youtube",
    "search": "06_pretraga",
    "music": "07_muzika",
    "settings": "08_podesavanja",
    "settingsGeneral": "09_podesavanja_opste",
    "settingsAppearance": "10_podesavanja_izgled",
    "settingsApps": "11_podesavanja_aplikacije",
    "homeEnglish": "12_home_english",
    "homeNoProfile": "13_pocetna_bez_profila_gradijent",
    "settingsProfile": "14_podesavanja_profili",
    "pinDialog": "15_pin",
    "setupPrompt": "16_prvo_pokretanje",
    "appPicker": "19_izbor_tv_aplikacije",
    "settingsAppsLock": "20_aplikacije_zakljucavanje",
    "homeSlider": "21_pocetna_klizna_traka",
    "mediaTiles": "23_bioskop_plocice",
    "settingsTiles": "24_podesavanja_plocice",
    "settingsSlideBar": "25_podesavanja_klizna_traka",
    "dockTiles": "26_traka_plocice",
    "homeBigBubble": "27_pocetna_veliki_mehur",
    "musicSources": "28_muzika_izbor_aplikacija",
    "homeTiles": "22_pocetna_plocice",
}

tiles = defaultdict(dict)
for f in SRC.glob("*_ScreenshotTest_*_r?c?.png"):
    m = re.search(r"_ScreenshotTest_(\w+?)_r(\d)c(\d)\.png$", f.name)
    if m:
        tiles[m.group(1)][(int(m.group(2)), int(m.group(3)))] = f

if not tiles:
    sys.exit(f"Nema delova u {SRC}")

OUT.mkdir(exist_ok=True)
for test, parts in sorted(tiles.items()):
    w, h = Image.open(parts[(0, 0)]).size
    canvas = Image.new("RGB", (w * 2, h * 2))
    for (r, c), path in parts.items():
        canvas.paste(Image.open(path).convert("RGB"), (c * w, r * h))
    out = OUT / f"{NAMES.get(test, test)}.png"
    canvas.save(out)
    print(out.relative_to(ROOT), canvas.size)
