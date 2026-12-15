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
    "homeSlider": "02_pocetna_klizna_traka",
    "homeBigBubble": "03_pocetna_veliki_mehur",
    "bubblesDroplet": "04_mehurici_kapljica",
    "homeDockOpen": "05_pocetna_traka",
    "dockSlider": "06_traka_klizna_traka",
    "dockSwirl": "07_traka_vrtlog",
    "homeNoProfile": "08_pocetna_bez_profila_gradijent",
    "homeEnglish": "09_home_english",
    "media": "10_bioskop_filmovi",
    "mediaSeries": "11_bioskop_serije",
    "mediaYoutube": "12_bioskop_tube",
    "search": "13_pretraga",
    "music": "14_muzika",
    "musicSources": "15_muzika_izbor_aplikacija",
    "settings": "16_podesavanja",
    "settingsSlideBar": "17_podesavanja_klizna_traka",
    "settingsGeneral": "18_podesavanja_opste",
    "settingsAppearance": "19_podesavanja_izgled",
    "settingsApps": "20_podesavanja_aplikacije",
    "settingsAppsLock": "21_aplikacije_zakljucavanje",
    "settingsProfile": "22_podesavanja_profili",
    "pinDialog": "23_pin",
    "appPicker": "24_izbor_tv_aplikacije",
    "remoteQr": "25_daljinski_qr",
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

# Telefonski daljinski (Paparazzi u modulu :remote, jedna slika po ekranu).
REMOTE = ROOT / "remote/src/test/snapshots/images"
for test, name in {"remote": "26_daljinski", "subSections": "27_daljinski_sekcije", "results": "28_daljinski_pretraga"}.items():
    src = REMOTE / f"com.maverick.remote_RemoteShots_{test}.png"
    if src.exists():
        Image.open(src).convert("RGB").save(OUT / f"{name}.png")
        print((OUT / f"{name}.png").relative_to(ROOT))
