# Maverick System

*Created and maintained by [Nikolabg91](https://github.com/Nikolabg91).*

**Maverick System** takes over an Android TV box from two sides:

- **Maverick Launcher**: a new home screen for the TV.
- **Maverick Remote**: a phone app that turns any Android phone into an advanced remote control for that TV.

The two are built to work together. The launcher runs a small server that the phone pairs with by QR code. From then on, the phone can:
- drive the whole TV, including other apps;
- search the TV's content and see the results on the phone;
- open the launcher's sections directly;
- trigger system actions such as memory optimization.

Through the TV's own local ADB connection the launcher also handles things a normal home screen can't: it switches the stock launcher off, keeps other launchers from taking Home back, sets the sound output at every boot and installs its own updates.

Built with Kotlin and Jetpack Compose for TV. The interface is fully bilingual, **Serbian (Latin) and English**, plus 10 fun languages. The project was made in Serbia with Serbian as a first-class language, and every screen, message and description exists in both.

![Home screen](screenshots/01_home.png)

---

## Contents

- [Download and install](#download-and-install)
- [Making Maverick the default home screen](#making-maverick-the-default-home-screen)
- [ADB debugging: what it is used for](#adb-debugging-what-it-is-used-for)
- [The launcher](#the-launcher)
- [Maverick Remote, the phone remote](#maverick-remote-the-phone-remote)
- [Optimization: what exactly it does](#optimization-what-exactly-it-does)
- [Sound settings](#sound-settings)
- [Updates](#updates)
- [Languages](#languages)
- [Privacy and data sources](#privacy-and-data-sources)
- [Screenshots](#screenshots)
- [Building from source](#building-from-source)
- [Project structure](#project-structure)
- [Troubleshooting](#troubleshooting)
  - [Diagnostics: debug log](#diagnostics-debug-log)
- [License](#license)

---

## Download and install

| File | What it is | Runs on |
|---|---|---|
| [`Maverick-Launcher-v0.6.1.apk`](releases/Maverick-Launcher-v0.6.1.apk) | the TV launcher | Android TV / Google TV / Android-x86 TV boxes, Android 8.0+ |
| [`Maverick-Remote-v0.6.1.apk`](releases/Maverick-Remote-v0.6.1.apk) | the phone remote | Android phones, Android 8.0+ |

What's new in each version: [`releases/CHANGELOG.md`](releases/CHANGELOG.md). After this first install, both apps offer new versions by themselves (see [Updates](#updates)).

**TV:** copy the APK to a USB stick and open it with a file manager, or install it over the network from a computer:

```bash
adb connect <tv-ip>:5555
adb install -r Maverick-Launcher-v0.6.1.apk
```

**Phone:** open the APK on the phone. Android asks once to allow installs from your browser or file manager.

The phone's interface follows the TV's language, so it switches between Serbian and English together with the launcher.

---

## Making Maverick the default home screen

On the first start, if Maverick isn't the home screen yet, it asks once: *Make Maverick your home screen?* → **Yes, set it up** runs step 2 below and opens this page with the result.

Nothing is changed on the TV without your OK. Every step is a separate button in **Settings → General → Launcher**, so you decide what happens and can undo it.

1. **ADB access → Check.**
   - Maverick connects to the TV's own ADB service (see [ADB debugging](#adb-debugging-what-it-is-used-for)).
   - The first time, the TV shows *"Allow debugging?"*. Choose **Always allow**.
2. **Default launcher → Change.**
   - Maverick makes itself the holder of Android's Home role (`cmd role add-role-holder … android.app.role.HOME`), so the Home button now opens it.
   - If the TV refuses that (for example Google TV without root), Maverick tries `cmd package set-home-activity`, and if that is refused too, it takes over the **Home button** with its own accessibility service instead.
   - Without ADB, Android's own "choose a home app" window opens. If the TV has none, the accessibility settings open so you can turn on *Maverick Home button*.
   - The launcher that was default before is remembered.
3. **System launcher → Remove** (optional).
   - The stock home screen is disabled with `pm disable-user`. Its data is kept, and **Start** brings it back. Without ADB, the app info of the stock launcher opens, where you can disable or enable it yourself.
   - On Google TV based systems, Google's launcher is never disabled: their setup wizard would otherwise loop on a black screen. There Maverick wins through the Home role alone.
4. **Other launchers' services → Turn off** (only shown when needed).
   - Some third-party launchers run an *accessibility service* that reopens them whenever another home screen appears. This turns those services off.
   - It also takes away the `WRITE_SECURE_SETTINGS` permission such launchers use to switch their service back on after a reboot.
   - While Maverick is the default, it keeps watching this setting and switches such services off again if they come back. For a few minutes after boot it also brings itself back to the front if another launcher grabbed the screen.
5. **Home button** (optional), in **Settings → General → Home button**:
   - Maverick's own accessibility service, *Maverick Home button*, can catch the Home key and open Maverick. This helps on devices where the system launcher can't be replaced.
   - **Skip system launcher** switches straight to Maverick if another home screen shows up anyway: the stock one, a TV maker's own launcher (TCL, Xiaomi, Philips…) or a retail-mode launcher. Setup wizards are never skipped, and a launcher you open yourself from *Switch launcher* is left alone.
   - This is the same way other custom launchers (for example Projectivy) take over Google TV, where no app may replace the home screen.
   - The service only listens for the Home key and window changes; it does not read screen content.
6. **Restore previous setup** undoes everything:
   - re-enables what Maverick disabled and gives the revoked permission back;
   - restores the previous accessibility services;
   - makes the previous launcher the default again and opens it.
   - The settings of both launchers are kept.

**Switch launcher** lists other installed launchers and opens one, without changing the default.

---

## ADB debugging: what it is used for

Android doesn't let a normal app control other apps or system settings. Maverick gets around this the same way tools like scrcpy do: it opens an ADB connection to **its own TV** (`127.0.0.1:5555`, the [dadb](https://github.com/mobile-dev-inc/dadb) library) with its own key. Commands then run with the shell's rights.

**Turning it on:**
1. Enable *Developer options*: Settings → Device preferences → About → press *Build* 7 times.
2. Turn on *USB debugging* / *Network debugging* (ADB over network, port 5555).
3. In Maverick: Settings → General → Launcher → **ADB access → Check**.
4. Accept *"Allow debugging?"* on the TV with **Always allow**. This happens once.

| Needs ADB | Why |
|---|---|
| Phone remote controlling **other apps** | key presses are injected into the system as a shell user (`Injector`, scrcpy-style `injectInputEvent`) |
| Content from other apps' channels (Stremio, SmartTube…) | an app only sees its own rows in the Android TV provider; the shell sees all of them |
| Default launcher, stock launcher on/off, other launchers' services | `cmd role`, `pm disable-user`, `settings put secure …`, `pm revoke` |
| Full **Optimize** | `am force-stop` and `am kill-all` |
| **Sound output** | `setprop hal.audio.out …` and the ALSA mixer (root shell, Android-x86) |
| Silent **self-update** | `pm install` of the downloaded APK |
| Coming back to Music after a song starts in another app | `am start` from the background |

Everything else works without ADB:
- home screen, feeds, search, dock, music, profiles, PIN lock;
- phone remote navigation inside Maverick;
- volume;
- updates through Android's installer;
- a lighter memory clean-up.

When something needs ADB and it isn't allowed, the screen says so.

---

## The launcher

### Home screen
- **Four themes**, applied to every element of the launcher:
  - **Bubbles**: organic glass bubbles that wobble like jelly when they get focus.
  - **Slide bar**: one glass bar with a liquid indicator that follows focus.
  - **Big bubble**: one bubble across all sections that swells into a circle on the selected one.
  - **Neon**: cyber style with chamfered gunmetal panels, neon corner brackets and line icons that flicker on when focused (the equalizer under the focused icon plays for a few seconds, then rests, so an idle TV doesn't keep redrawing), a neon dock with pointed ends that opens from the centre, and its own grid background.
- Sections:
  - **TV** opens your TV app (chosen on first use).
  - **Cinema** opens movies, series and YouTube.
  - **Music** shows your music feed, or opens your music app.
- Top bar:
  - left: weather and date;
  - right: Wi-Fi, Bluetooth, profile, the **QR button** for the phone remote, the settings gear and a frosted-glass clock.
- In menus, pressing **Left** where focus can't go further left goes **back**, and going back keeps focus on the item you came from.
- Focus is shown with a brighter white rim and a soft grey glow, never coloured highlights. Bubbles only wobble when focus rests on them; passing over them doesn't start a wobble.
- **Clock**: six styles (Glass, Dot matrix, Thin, Outline, Bold, Digital) in four sizes, in Settings → Appearance → Clock. Every item of the top bar can be hidden, including the phone-remote QR button.
- Background: dark gradient presets (Graphite, Midnight, Plum, Forest, Ember, Ocean) with soft glows.

### Cinema
Three tabs: **Movies / Series / Tube**, plus search.
- Each tab has these shelves:
  - *New*;
  - *Continue watching*, from Android TV *Watch Next* and optionally your Stremio library;
  - *Popular*;
  - the preview channels of your installed apps, in the same card format.
- **Tube** also adds:
  - *Recommended* and two *More like: …* shelves of related YouTube videos, from YouTube's public web data with no account or API key;
  - videos you started from Maverick, under *Continue watching*.
- Every card shows the genre and, in its bottom-right corner, a badge of the **service the title comes from**. Search results also show the **app** that will open it.

### Search
Searches the Stremio catalog (Cinemeta), app channels, Netflix and YouTube (SmartTube) at the same time.
- Results show the source app. A title offered by several apps is one row: OK opens it in the first app, or move right to pick another app from the chips at the end of the row.
- *Search on YouTube* hands the query to your YouTube app.
- Which apps are searched is set in Settings → Apps.

### Music
- **History** shows *now playing* plus at least 4 earlier items. It is saved, so it survives restarts.
- **Favourite playlists** and **New by genre** come from your music apps' channels.
- Choosing a song starts it **in the background** through the app's media service when the app allows it. Otherwise the app opens and Maverick comes back to Music as soon as the audio starts.
- Music and Cinema feeds are kept strictly apart, and the first time you open Music you choose which apps feed it.

### Dock
On the home screen (MENU key, Home while on the home screen, or D-pad down onto the ••• handle), closed with Back. Other screens have no dock.
- Long-press OK on an app for:
  - app info;
  - choose icon (icon packs supported: ADW / Nova `appfilter`);
  - remove;
  - **move** it left or right.
- Optional buttons: Home, Cinema, Music, Settings, Optimize, All apps.
- Size and mode (on demand / always open) can be changed.
- Opening animation: off, *Balloon* or *Swirl*. The swirl is a calm white portal that stretches into the dock.

### Profiles and app lock
- **Profiles** each keep their own look, dock, language and feed choices.
- **App lock**: a 4-digit PIN for chosen apps. It is checked on every launch from Maverick.

---

## Maverick Remote, the phone remote

Open the **QR** bubble on the TV, or just wait: when no phone is connected, the QR code opens by itself about 10 seconds after the launcher starts. Scan it with Maverick Remote and the phone is paired. It reconnects by itself whenever you open the app again on the same Wi-Fi.

### Controls
- **Touchpad D-pad**: one big glass bubble.
  - Swipe to move. Keep the finger down after a swipe to keep moving.
  - Tap = OK. Hold still = long OK.
- **Back** and **Home** pills.
- **Volume line**: drag to set the TV volume. On TVs with fixed (HDMI-CEC) volume it sends volume keys instead.
- **Play / pause** button.
- **Section bubbles**: open the launcher's sections directly, *TV / Cinema / Music*.
  - Cinema leads to *Movies / Series / Tube*.
  - Music leads to *History / Playlists / Genres*.
- **Optimize** button in the header, which does the same as the dock's [Optimize](#optimization-what-exactly-it-does).
- **Search** with three scopes: *Cinema | Tube | Music*.
- ⋮ menu: scan again, or disconnect.

### Feedback on both screens
The remote isn't a one-way key sender. The TV and the phone react to each other:

| You do on the phone | You see on the TV | You see on the phone |
|---|---|---|
| Type in search | the TV opens its search and the text appears there **live, letter by letter**; results build up on the TV screen | the same results, with poster, year · genre and source app |
| Tap a search result | the TV starts it (movie, series, video, song or radio station) and shows Music for music | the remote comes back |
| Tap *Search* on the keyboard | focus jumps to the first result on the TV | the remote comes back |
| Tap a section bubble | the launcher opens that screen or tab, and Music focuses the chosen shelf | the bubble row changes to that section's tabs |
| Tap Optimize | a message: *Optimizing…*, then *Apps closed: N • freed X MB* | the button wobbles |
| Scan the QR | the QR window shows *Connected: <phone name>* (and closes by itself if it opened on its own) | the remote opens, with the TV's name in the header |
| Change the TV language | | the phone switches language too |

On the phone itself:
- a **status dot** shows the connection (connected / connecting / offline);
- the TV's volume is shown on the volume line;
- every control has haptics and motion:
  - the touchpad leans with your finger, an arrow flies in the swipe direction and taps send a ripple from the touch point;
  - bubbles wobble like jelly;
  - the volume thumb grows while you drag;
- scrolling search results hides the keyboard.

### Music search
Music search finds three kinds of results:
- songs and albums from your music apps' channels;
- **internet radio stations** (radio-browser.info, free), which play **inside the launcher**;
- one *play "…" in <app>* shortcut per music app.

### Dedicated remote phone
Maverick Remote can be set as the phone's **home app**, for an old phone used only as a remote:
- it starts right after the phone boots;
- Back on the main screen does nothing;
- the navigation bar stays hidden until you swipe from the bottom.

### How it works
- The launcher listens on **TCP port 8642**.
- The QR code contains the TV's address, the port, a random token and the TV and Wi-Fi names. Only a phone that knows the token is accepted.
- The protocol is plain text lines on the local network, for example:
  - `K 23` (OK);
  - `S m Desert` (search Cinema);
  - `O music` (open Music);
  - `RS {…}` (results back to the phone).

---

## Optimization: what exactly it does

### Manual Optimize
From the dock button or the phone's Optimize button.

**With ADB:**
1. Lists third-party apps (`pm list packages -3`) and running processes (`ps -A`).
2. **Force-stops** every third-party app that is currently running, **except**:
   - Maverick itself;
   - the current default launcher;
   - every app that owns an enabled accessibility service;
   - the current keyboard (input method);
   - any app whose media session is **playing** right now, so music in the background is not interrupted.
3. Runs `am kill-all`, which ends all background processes that Android considers safe to kill.
4. Shows how many apps were closed and how much memory was freed.

System apps are never force-stopped.

**Without ADB:** it only asks Android to kill background processes of installed apps (`killBackgroundProcesses`), which is all a normal app may do.

### Automatic optimization
Settings → General → Optimize, **on** by default. It is deliberately gentle:
- **When**: you return to the home screen while memory is tight (Android reports *low memory*, or less than 20 % of RAM is free).
- **How often**: at most once every 30 minutes.
- **What**: only `am kill-all`, meaning cached background processes. **No app is force-stopped.** Alarms, scheduled jobs, music and foreground services keep running.

### Other memory savings
- Images: a small in-memory cache (RGB_565) and a 150 MB disk cache. The in-memory images are dropped whenever the launcher goes to the background.
- The app list and icons reload only when apps are installed or removed.
- Feeds refresh in the background at most every 3 minutes.

---

## Sound settings

**Settings → General → Sound**. This replaces separate "audio center" apps on Android-x86 TV boxes, where the sound output often has to be chosen by hand after every boot.

### Options
| Option | What it does |
|---|---|
| **Volume** | `−` / `+` for the main media volume, shown in %; works on every device |
| **Sound output** | where the sound goes, see below |
| **Mixer at maximum** | unmutes the sound card's channels (*Master, Headphone, Speaker, PCM, SPO, IEC958/S-PDIF/HDMI*) and sets them to 100 %; the volume above still controls the level |
| **Test sound** | plays a short tone on the selected output |

**Sound output choices:**
- **System (unchanged)**: Maverick doesn't touch the output. This is the default and the right choice on regular Android TV devices.
- **Automatic (HDMI if a TV is connected)**: uses the first HDMI output when a TV or monitor is detected on HDMI, otherwise the analog output.
- **A fixed device**, for example *HDMI 0*, *HDMI 1*, *ALC269 Analog* or a USB sound card, one entry for each playback device of each sound card.

The page also shows the output in use **now**, and the name of the TV detected on HDMI.

### How it works
1. Maverick reads the sound cards and their playback devices (`/proc/asound/cards`, `/proc/asound/pcm`).
2. It reads the HDMI connection state (`monitor_present`, `monitor_name` from the cards' ELD data).
3. It reads the current output (`getprop hal.audio.out`).
4. Applying an output runs, through the TV's local ADB shell:

   ```sh
   alsa_amixer -c <card> set Master 100% unmute      # … and the other channels, if "Mixer at maximum" is on
   setprop hal.audio.primary.hdmi 1                  # only for HDMI outputs
   setprop hal.audio.out.hdmi pcmC<card>D<device>p   # only for HDMI outputs
   setprop hal.audio.out pcmC<card>D<device>p
   killall audioserver                               # only if the output actually changed
   ```

   Android restarts its audio server by itself, which then plays to the chosen device.
5. **At every boot**, about 20 seconds after start-up (it retries up to 3 times), Maverick applies the saved choice again. These properties are not kept across reboots.

> **Note:** choosing the output this way needs an Android-x86 based system, where the audio HAL reads `hal.audio.out` and the ADB shell runs as root. On regular Android TV and Google TV devices the output list stays empty. Keep *System* there; volume and the test tone still work.

---

## Updates

New versions are published in this repository. [`releases/latest.json`](releases/latest.json) names the newest APK of each app, its version and a short description in Serbian and English.

### Launcher
- Checks when you return to the home screen (at most every 6 hours), or on demand in **Settings → General → Update → Check**.
- A new version shows a dialog on the home screen with **Update** or **Later**. *Later* hides that version from the home screen, but it stays available in Settings.
- **Update**:
  1. downloads the APK and verifies it is a Maverick APK;
  2. installs it silently through the local ADB connection;
  3. the launcher restarts by itself.
- Without ADB, Android's installer asks you to confirm.

### Phone remote
Checks when it starts.
- A bar at the top shows *New version · Update · ✕*.
- **Update** downloads the APK and Android asks you to confirm the install. The first time, it also asks to allow installs from Maverick Remote.
- **✕** hides that version.

Both apps are signed with the same key across versions, so updates install over the existing app and keep all settings.

---

## Languages

- **Serbian (Latin)** and **English**: the full interface, including all descriptions. The language switches live in Settings → Language, and the phone remote follows it.
- **10 fun languages**: Pirate, Yoda, Klingon, Medieval, Robot, Caveman, Swedish Chef, Leetspeak, Valley Girl and Shakespeare. They change the visible labels; long descriptions stay in English. Long labels shrink to fit inside bubbles.

![Serbian interface](screenshots/09_home_serbian.png)

---

## Privacy and data sources

- No accounts, no analytics, no ads, no API keys. Nothing is sent anywhere except the requests needed to show content.
- Data sources, all free and public:
  - [Cinemeta](https://v3-cinemeta.strem.io) (Stremio's catalog): popular and new movies and series, search;
  - [TVmaze](https://www.tvmaze.com/api) and [Wikidata](https://www.wikidata.org): which service a title comes from;
  - [radio-browser.info](https://www.radio-browser.info): radio stations;
  - YouTube's public web data: related videos;
  - [Open-Meteo](https://open-meteo.com): weather;
  - [ipwho.is](https://ipwho.is) (backup: [ipapi.co](https://ipapi.co)): the approximate town of the TV from its public IP address, for the weather. Checked at most once a day and kept on the TV; there is no default town, so without it the weather is simply not shown;
  - the Android TV provider on the device: Watch Next and app channels.
- Stremio sign-in is optional and only used to read your *Continue watching* list.
- The phone remote talks only to the TV on your local network.

---

## Screenshots

> All titles, artists, channels and streaming services in the screenshots are made up (demo data). On a real TV the launcher shows your own apps and content.

| | |
|---|---|
| ![Big bubble](screenshots/03_home_big_bubble.png) | ![Slide bar](screenshots/02_home_slide_bar.png) |
| Big bubble theme | Slide bar theme |
| ![Neon](screenshots/36_home_neon.png) | ![Neon dock](screenshots/37_dock_neon.png) |
| Neon theme | Neon dock |
| ![Dock slide bar](screenshots/06_dock_slide_bar.png) | ![Dock](screenshots/05_home_dock.png) |
| Dock with the slide bar theme | Dock |
| ![Swirl](screenshots/07_dock_swirl.png) | ![Gradient](screenshots/08_home_no_profile_gradient.png) |
| Dock opening with the swirl animation | Midnight background, no profiles |
| ![Movies](screenshots/10_cinema_movies.png) | ![Series](screenshots/11_cinema_series.png) |
| Cinema: Movies | Cinema: Series |
| ![Tube](screenshots/12_cinema_tube.png) | ![Search](screenshots/13_search.png) |
| Cinema: Tube | Search with source apps |
| ![Music](screenshots/14_music.png) | ![Music apps](screenshots/15_music_app_picker.png) |
| Music | Choosing the music apps |
| ![Settings](screenshots/16_settings.png) | ![Launcher setup](screenshots/18_settings_general_launcher.png) |
| Settings | General → Launcher, the setup steps |
| ![Sound](screenshots/19_settings_sound.png) | ![Update](screenshots/20_settings_update.png) |
| General → Sound | General → Update |
| ![Update dialog](screenshots/21_update_dialog.png) | ![Appearance](screenshots/22_settings_appearance.png) |
| New version on the home screen | Appearance |
| ![Apps](screenshots/23_settings_apps.png) | ![App lock](screenshots/24_settings_app_lock.png) |
| Apps: default apps, feed and search | App lock |
| ![Profiles](screenshots/25_settings_profiles.png) | ![PIN](screenshots/26_pin.png) |
| Profiles | PIN pad |
| ![TV app](screenshots/27_tv_app_picker.png) | ![Phone remote QR](screenshots/28_remote_qr.png) |
| Choosing the TV app | Pairing the phone remote |
| ![Clock](screenshots/33_settings_clock.png) | ![Home setup](screenshots/34_home_setup_prompt.png) |
| Appearance → Clock | First start: offer to become the home screen |
| ![Diagnostics](screenshots/35_settings_diagnostics.png) | |
| General → Diagnostics (debug log) | |

**Maverick Remote**

| | | | |
|---|---|---|---|
| <img src="screenshots/29_remote.png" width="200"> | <img src="screenshots/30_remote_sections.png" width="200"> | <img src="screenshots/31_remote_search.png" width="200"> | <img src="screenshots/32_remote_serbian.png" width="200"> |
| Remote with touchpad | Section bubbles | Search with results on the phone | In Serbian |

---

## Building from source

**Requirements:** JDK 21, the Android SDK (platform 35, build-tools 35). The Gradle wrapper (8.11.1) downloads everything else (AGP 8.7.3, Kotlin 2.1.0).

```bash
./gradlew assembleRelease --no-daemon            # launcher → app/build/outputs/apk/release/app-release.apk
./gradlew :remote:assembleRelease --no-daemon    # remote   → remote/build/outputs/apk/release/remote-release.apk
./gradlew installDebug --no-daemon               # debug build onto a connected TV
./gradlew :app:testDebugUnitTest --no-daemon     # unit tests (settings, phone protocol, search, ...) + screenshot checks
```

The release includes a **baseline profile** (`app/src/main/baseline-prof.txt`): Android compiles the launcher's code ahead of time after install, so the first start and the first screen changes don't wait for the JIT. Many TV boxes never run Android's idle maintenance that applies it, so about 90 s after the first start of each version Maverick asks for the compilation itself over local ADB (`cmd package compile -m speed-profile`; without ADB it is left to Android). After adding classes, regenerate it with `python3 tools/gen_baseline_profile.py` (after a release build) and build again.

### Screenshots without an emulator
The screenshots come from [Paparazzi](https://github.com/cashapp/paparazzi), which renders on the JVM. Each TV screen is rendered as 4 tiles and stitched together.

```bash
./gradlew :app:recordPaparazziDebug :remote:recordPaparazziDebug --no-daemon
python3 tools/stitch_screenshots.py      # → screenshots/*.png (TV screens are 1920x1080)
```

### Publishing a release
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts` and `remote/build.gradle.kts`.
2. Build both APKs and put them in `releases/`.
3. Update `releases/latest.json` and `releases/CHANGELOG.md`.
4. Push. Installed apps offer the new version.

To test an update before pushing:
1. Serve a folder with `latest.json` and the APK over HTTP.
2. Run `adb shell setprop debug.maverick.update_base http://<computer>:<port>/` on the TV. The setting is cleared on reboot.

---

## Project structure

```
app/                          Maverick Launcher (package com.maverick.launcher)
  MainActivity.kt             Compose host, Home key handling, opening content, playing music
  LauncherViewModel.kt        screens, dock, apps, feeds, search, system state, sound, updates
  data/                       content sources (Cinemeta, TV provider, YouTube, radio), settings,
                              LocalAdb, LauncherGuard, AudioOutput, SystemCleaner, Updater
  remote/                     RemoteServer (TCP 8642) and Injector (key injection via ADB shell)
  service/HomeButtonService   optional accessibility service for the Home key
  ui/                         screens, glass components, translations (i18n/Strings.kt)
remote/                       Maverick Remote (package com.maverick.remote)
releases/                     APKs, CHANGELOG.md, latest.json (update manifest)
screenshots/                  README images (generated)
tools/                        screenshot stitching, TV restore script
```

---

## Troubleshooting

| Problem | What to do |
|---|---|
| The TV is in **retail / store demo mode** | Maverick shows a warning in Settings → General → Launcher. That mode can block debugging and the choice of home screen; turn it off in the TV's settings (or reset the TV). Until then the Home button service still works. |
| *ADB access: Not available* | Turn on network/USB debugging in Developer options, press **Check** and accept *Allow debugging* on the TV with *Always allow*. |
| The phone remote moves only inside Maverick | Same as above: keys for other apps need ADB. |
| The phone can't find the TV | Phone and TV must be on the same Wi-Fi. Use ⋮ → *Scan code again*. The QR code changes if the TV's address changes. |
| Another launcher keeps coming back | Settings → General → Launcher → *Other launchers' services → Turn off*. With Maverick as the default, it is then kept off, also after reboots. |
| No sound after choosing an output | Choose *Automatic* or another device and use *Test sound*. Choose *System* to give control back to Android. |
| You want the old home screen back | Settings → General → Launcher → **Restore previous setup**. From a computer: `tools/revert_tv.sh <tv-ip> <backup-file> [--uninstall]` with a backup of the TV's earlier state. |
| An update doesn't appear | Settings → General → Update → **Check**. The TV needs internet access to raw.githubusercontent.com. |
| Anything else | Turn on the [debug log](#diagnostics-debug-log), repeat the problem and send the log with your report. |

### Diagnostics: debug log

Settings → General → **Diagnostics → Debug logging**. Off by default. While it is on, Maverick writes a log on the TV:

- a header with the device state: Maverick version, model, Android version, the current home screen, whether Maverick is the default, the Home button service, other launchers and accessibility services, whether network ADB is open, retail mode and debugging policy;
- every launcher setup step and its result, each ADB command with its answer or error, the Home button service taking over, other launchers' services being switched off, update checks and failed installs, sound output changes, phone remote connections, apps that fail to open, and the messages shown on screen;
- warnings and errors from Maverick's own Android system log, and the full error of a crash.

The log stays on the TV, in `Android/data/com.maverick.launcher/files/logs/` (two files of up to ~1.5 MB; the oldest part is dropped), and it keeps logging after a restart until you turn it off. Maverick writes no passwords, Wi-Fi names or IP addresses into it, but it does list the installed launchers and the device model, so read it before posting it publicly.

To get the log off the TV:
- **Show on phone**: the TV shows a QR code; scan it with a phone on the same Wi-Fi and the log opens in the browser, ready to copy or share. The link works only while that window is open.
- **Save to Download**: a copy `maverick-log-<date>.txt` in the TV's Download folder (Android 10+).
- From a computer: `adb pull /sdcard/Android/data/com.maverick.launcher/files/logs/`.
- **Delete** clears it.

---

## License

Maverick System (the launcher and Maverick Remote) was created by [Nikolabg91](https://github.com/Nikolabg91) and is released under the [MIT License](LICENSE). You are free to use, modify and share it, as long as the copyright notice naming the original author is kept.

If you use, fork or redistribute it, please credit **Nikolabg91** as the original creator (for example *"Based on Maverick System by Nikolabg91"* with a link to this repository) in your README, about screen or credits. This is attribution only: no payment is required. See [NOTICE](NOTICE).
