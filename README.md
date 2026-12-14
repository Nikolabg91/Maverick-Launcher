# Maverick Launcher

A custom **Android TV home screen** built with Kotlin and Jetpack Compose for TV — glass bubbles, live feeds from your streaming apps and a dock that is always one button away.

> 🇷🇸 Prilagođeni početni ekran za Android TV: stakleni mehurići, feed filmova i serija iz tvojih aplikacija, muzika, pretraga i traka sa aplikacijama. Interfejs je na srpskom i engleskom.

![Home screen](screenshots/01_pocetna.png)

## Features

- **Four home themes**, applied to every glass element in the launcher:
  - **Bubbles** – organic glass bubbles that wobble briefly when focused.
  - **Slide bar** – a glass bar with a liquid indicator that follows focus.
  - **Tiles** – calm rounded glass tiles.
  - **Big bubble** – one bubble across all sections that swells into a perfect circle on the selected one.
- **Bioskop (Cinema)** – Movies / Series / Tube tabs:
  - New, Continue watching (Android TV *Watch Next*), Popular, and the preview channels of your installed apps (Netflix, Stremio, SmartTube…).
  - Genre labels and an origin-service badge on every banner.
- **Search** across the catalog and your apps, with a "search on YouTube" shortcut.
- **Music** – history, playlists and new releases from your music apps' channels.
- **Dock** on every screen (MENU, Home or D-pad down):
  - long-press OK on an app → app info, choose icon, remove, or **move** it left/right;
  - configurable buttons and size, icon-pack support (ADW/Nova).
- **Profiles** with their own settings, plus a **4-digit PIN app lock**.
- **One-tap setup**:
  - makes Maverick the default launcher and turns the stock launcher off;
  - everything can be reverted from Settings.
- **Gentle auto-optimization** – when memory is low it clears only cached background processes, at most every 30 minutes; no apps are force-stopped.
- Free data sources only, no API keys: Cinemeta, TVmaze, Wikidata and the Android TV provider.

## Screenshots

| | |
|---|---|
| ![Big bubble](screenshots/27_pocetna_veliki_mehur.png) | ![Slide bar](screenshots/21_pocetna_klizna_traka.png) |
| Big bubble theme | Slide bar theme |
| ![Tiles](screenshots/22_pocetna_plocice.png) | ![Dock](screenshots/02_pocetna_traka.png) |
| Tiles theme | Dock |
| ![Movies](screenshots/03_bioskop_filmovi.png) | ![Series](screenshots/04_bioskop_serije.png) |
| Bioskop – Movies | Bioskop – Series |
| ![Search](screenshots/06_pretraga.png) | ![Music](screenshots/07_muzika.png) |
| Search | Music |
| ![Settings](screenshots/08_podesavanja.png) | ![Appearance](screenshots/10_podesavanja_izgled.png) |
| Settings | Appearance (categories left, options right) |
| ![Apps](screenshots/11_podesavanja_aplikacije.png) | ![PIN](screenshots/15_pin.png) |
| App settings | PIN lock |

## Install

1. Download `app-release.apk` from [Releases](../../releases), or build it yourself (see below).
2. Install it on the TV:
   ```bash
   adb connect <tv-ip>:5555
   adb install -r app-release.apk
   ```
3. Press Home and pick **Maverick**, or open the app and accept the setup prompt.

Optional extras:

- **Network debugging (ADB) on the TV.** Turn it on and accept the prompt once. Maverick then uses it to read other apps' channels and to turn the stock launcher on or off.
- **Accessibility service.** Turn it on in *Settings → General* so the Home button always returns to Maverick.

Requires Android 8.0+ (API 26). Tested on Google TV (Android 14).

## Build

Requirements: JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew assembleRelease     # app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug       # debug build
```

Screenshots are rendered on the JVM with Paparazzi, no emulator needed:

```bash
./gradlew recordPaparazziDebug && python3 tools/stitch_screenshots.py
```

## Tech

- Kotlin 2.1, Jetpack Compose, `androidx.tv:tv-material`
- Coil (image loading, disk cache)
- [dadb](https://github.com/mobile-dev-inc/dadb), for local ADB on the TV itself
- Architecture: a single `LauncherViewModel` produces `LauncherUiState` and `LauncherActions`, which drive the whole UI. See [`CLAUDE.md`](CLAUDE.md) for a map of the code.
