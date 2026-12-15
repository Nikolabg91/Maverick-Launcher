# Maverick Launcher

A custom **Android TV home screen** built with Kotlin and Jetpack Compose for TV — glass bubbles, live feeds from your streaming apps, a dock that is always one button away, and a **phone remote** app.

> 🇷🇸 Prilagođeni početni ekran za Android TV: stakleni mehurići, feed filmova i serija iz tvojih aplikacija, muzika, pretraga, traka sa aplikacijama i aplikacija za telefon koja postaje daljinski. Interfejs je na srpskom i engleskom.

![Home screen](screenshots/01_pocetna.png)

## Features

- **Three home themes**, applied to every glass element in the launcher:
  - **Bubbles** – organic glass bubbles; moving focus to the next bubble makes the liquid flow over and snap, then the new bubble wobbles.
  - **Slide bar** – a glass bar with a liquid indicator that follows focus.
  - **Big bubble** – one bubble across all sections that swells into a perfect circle on the selected one.
- Neutral focus everywhere: a brighter white rim and a soft grey glow, no coloured highlights.
- Frosted-glass clock at the far right of the top bar, next to the settings gear and the QR (phone remote) button.
- **Bioskop (Cinema)** – Movies / Series / Tube tabs:
  - New, Continue watching (Android TV *Watch Next*), Popular, and the preview channels of your installed apps (Netflix, Stremio, SmartTube…);
  - Tube adds *Recommended* and *More like: …* shelves of related YouTube videos (no account or API key).
  - Genre labels and an origin-service badge on every banner.
- **Search** across the catalog and your apps, with a "search on YouTube" shortcut.
- **Music** – history (now playing + at least 4), playlists and new releases from your music apps' channels; a chosen song starts in the background when the app allows it, otherwise Maverick returns as soon as it plays.
- **Dock** on every screen (MENU, Home or D-pad down):
  - long-press OK on an app → app info, choose icon, remove, or **move** it left/right;
  - configurable buttons and size, icon-pack support (ADW/Nova);
  - opening animation: off, *Balloon* (inflate) or *Swirl* (a calm white portal that stretches into the dock);
  - the home menu lifts and shrinks so the open dock never covers it.
- **Phone remote ("Maverick daljinski")** – scan the QR code on the TV and the phone becomes a remote:
  - section bubbles (TV / Bioskop / Muzika and their tabs), a **touchpad D-pad** (swipe to move, tap = OK, hold = long OK), Back, Home, play/pause and a volume line, with haptics and jelly wobble;
  - header shows the TV name and an Optimize button; reconnects by itself after the phone is unlocked;
  - **Search** with *Bioskop | Tube | Muzika* scopes: the query appears live on the TV and the results are listed on the phone too (tap one to play it). Music search also finds internet radio stations, which play inside the launcher.
  - the QR code opens on the TV by itself after start when no phone is connected;
  - can be set as the phone's home app (a phone used only as a remote).
- **Updates** – the launcher and the phone remote check this repository ([`releases/latest.json`](releases/latest.json)) and offer a new version; the launcher installs itself and restarts, the remote hands the APK to Android's installer.
- **Sound** in *Settings → General → Sound*: volume, sound output (automatic HDMI/analog or a fixed device), mixer at maximum and a test tone; the output is set again at every start (Android-x86 boxes, no separate audio app needed).
- **12 interface languages**: Serbian, English and 10 fun ones (Pirate, Yoda, Klingon, Medieval, Robot, Caveman, Swedish Chef, Leetspeak, Valley Girl, Shakespeare).
- **Profiles** with their own settings, plus a **4-digit PIN app lock**.
- **Step-by-step setup**, every step is a separate button in *Settings → General → Launcher* (nothing runs automatically):
  - check ADB access, make Maverick the default launcher, turn the stock launcher off/on, turn off other launchers' accessibility services;
  - the previous state is remembered and everything can be reverted with one button;
  - while Maverick is the default, other launchers can't take Home back (their accessibility services stay off, also after a reboot).
- **Gentle auto-optimization** – when memory is low it clears only cached background processes, at most every 30 minutes; no apps are force-stopped.
- Free data sources only, no API keys: Cinemeta, TVmaze, Wikidata, radio-browser.info, YouTube's public web data and the Android TV provider.

## Screenshots

> All titles, artists, channels and streaming services in the screenshots are made up (demo data); the launcher shows your real apps and content. Older screenshots are in [`screenshots/arhiva/`](screenshots/arhiva).

| | |
|---|---|
| ![Big bubble](screenshots/03_pocetna_veliki_mehur.png) | ![Slide bar](screenshots/02_pocetna_klizna_traka.png) |
| Big bubble theme | Slide bar theme |
| ![Liquid flow](screenshots/04_mehurici_kapljica.png) | ![Dock](screenshots/05_pocetna_traka.png) |
| Bubbles – liquid flow between bubbles | Dock |
| ![Swirl](screenshots/07_traka_vrtlog.png) | ![Phone remote QR](screenshots/25_daljinski_qr.png) |
| Dock – swirl animation | Pair the phone remote |
| ![Movies](screenshots/10_bioskop_filmovi.png) | ![Series](screenshots/11_bioskop_serije.png) |
| Bioskop – Movies | Bioskop – Series |
| ![Search](screenshots/13_pretraga.png) | ![Music](screenshots/14_muzika.png) |
| Search | Music |
| ![Settings](screenshots/16_podesavanja.png) | ![Appearance](screenshots/19_podesavanja_izgled.png) |
| Settings | Appearance (categories left, options right) |
| ![Apps](screenshots/20_podesavanja_aplikacije.png) | ![PIN](screenshots/23_pin.png) |
| App settings | PIN lock |

**Phone remote**

| | | |
|---|---|---|
| <img src="screenshots/26_daljinski.png" width="260"> | <img src="screenshots/27_daljinski_sekcije.png" width="260"> | <img src="screenshots/28_daljinski_pretraga.png" width="260"> |
| Remote (touchpad) | Section bubbles | Search (Bioskop · Tube · Muzika) |

## Install

1. Download [`Maverick-Launcher-v0.4.0.apk`](releases/Maverick-Launcher-v0.4.0.apk) from the [`releases/`](releases) folder (open it and press *Download raw file*), or build it yourself (see below). What's new: [`releases/CHANGELOG.md`](releases/CHANGELOG.md).
2. Install it on the TV:
   ```bash
   adb connect <tv-ip>:5555
   adb install -r Maverick-Launcher-v0.4.0.apk
   ```
3. Press Home and pick **Maverick**, or go through the steps in *Settings → General → Launcher*.

Phone remote:

1. Install [`Maverick-Daljinski-v0.4.0.apk`](releases/Maverick-Daljinski-v0.4.0.apk) on an Android phone (8.0+), on the same Wi-Fi as the TV.
2. On the TV press the **QR** button in the top bar and scan the code with the app.
3. If the TV asks *"Allow USB/network debugging?"*, choose *Always allow* – the launcher uses its own local ADB to send the keys, so the remote works in every app.

Optional extras:

- **Network debugging (ADB) on the TV.** Turn it on and accept the prompt once. Maverick then uses it to read other apps' channels and to turn the stock launcher on or off.
- **Accessibility service.** Turn it on in *Settings → General* so the Home button always returns to Maverick.

Requires Android 8.0+ (API 26). Tested on Google TV (Android 14).

## Build

Requirements: JDK 17+ and the Android SDK (platform 35).

```bash
./gradlew :app:assembleRelease      # TV launcher: app/build/outputs/apk/release/app-release.apk
./gradlew :remote:assembleRelease   # phone remote: remote/build/outputs/apk/release/remote-release.apk
./gradlew assembleDebug             # debug builds
```

Screenshots are rendered on the JVM with Paparazzi, no emulator needed:

```bash
./gradlew recordPaparazziDebug && python3 tools/stitch_screenshots.py
```

## Tech

- Kotlin 2.1, Jetpack Compose, `androidx.tv:tv-material`
- Coil (image loading, disk cache)
- [dadb](https://github.com/mobile-dev-inc/dadb), for local ADB on the TV itself (other apps' channels, key injection for the remote)
- Phone remote: CameraX + ZXing (QR), plain TCP line protocol on port 8642, paired with a per-TV token
- Architecture: a single `LauncherViewModel` produces `LauncherUiState` and `LauncherActions`, which drive the whole UI. See [`CLAUDE.md`](CLAUDE.md) for a map of the code.
