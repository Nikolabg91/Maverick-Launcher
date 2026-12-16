# Maverick daljinski (phone remote, module `:remote`)

Phone app `com.maverick.remote` that drives the Maverick launcher on the TV over the local network.
Development of the remote happens in its own chat; launcher work stays in the other one. Root `CLAUDE.md` still applies (toolchain, resource limits, privacy of screenshots, test TV rules).

## Build / check
- Release APK: `./gradlew :remote:assembleRelease --no-daemon` → `remote/build/outputs/apk/release/remote-release.apk`, then copy to `../Android Daljinski/Maverick-Daljinski.apk` (that is the file the user installs on the phone).
- Previews (Paparazzi, JVM, no emulator): `./gradlew :remote:recordPaparazziDebug --no-daemon` → `remote/src/test/snapshots/images/` (tracked in git). Tests in `remote/src/test/.../RemoteShots.kt` (400x820 dp, `Tv` with fake data — no real names/IPs).
- Bump `versionCode`/`versionName` in `remote/build.gradle.kts` for a release; note it in `releases/CHANGELOG.md` and put the APK in `releases/Maverick-Remote-vX.Y.Z.apk` (only when the user asks for a release).
- Phone install: the user installs the APK themselves (no phone on adb unless they say so).

## Files (`remote/src/main/java/com/maverick/remote/`)
- `MainActivity.kt` — pages SCAN / REMOTE / KEYBOARD / OFFLINE (`AnimatedContent`: search slides the remote up, keyboard comes from below). Connects in `onStart`, `pause()` in `onStop` (no connection in background), client kept across rotation.
- Can be the phone's HOME app (dedicated remote phone): HOME intent filter, `singleTask`, `directBootAware` (prefs "tv" live in device-protected storage, so it starts before unlock — needed because the phone's stock launcher is direct-boot aware and otherwise wins at boot); Back on the main page does nothing; navigation bar hidden (swipe from the bottom shows it briefly).
- `RemoteClient.kt` — `Tv` (parsed from QR, saved in prefs "tv"), `Link` state, `lang` (sr/en from the TV), `Results`/`TvResult` (search results from the TV), single TCP socket with `tcpNoDelay`, outbox channel, auto-reconnect every 800 ms, ping `P` every 4 s, stale commands dropped on reconnect. `disconnect()` = user chose offline (no auto-reconnect), `pause()` = temporary.
- `RemoteScreen.kt` — main remote, minimal flat style, two columns: header (status dot + TV name, optimize button `O optimize`, ⋮ rescan/disconnect; no frame, no SSID) → section bubbles right under the header (`Bubbles.kt`: TV / BIOSKOP / MUZIKA; Bioskop → FILMOVI/SERIJE/TUBE, Muzika → ISTORIJA/PLEJLISTE/ŽANROVI, no back bubble: phone Back/Home keys reset the row; bubbles inflate staggered and jelly-wobble on tap) → left: Back/Home bubble pills (wobble on release) above the D-pad = one big EMPTY bubble used as a touchpad (swipe = one `K` move in that direction, held after a swipe repeats; tap = `K` OK; still hold 480 ms = long OK `D/R/U 23`; bubble leans with the finger, swipe = axis wobble + chevron flying that way + rim arc, tap = whole-bubble squish + ring from the touch point); right: frameless thin volume line (+ mute icon) whose thumb grows with the level while dragging and springs back with a wobble on release (nav block sits directly under the bubbles) → spacer → media row: previous / play-pause (icon toggles) / next bubble pills → bottom: search pill + round keyboard button = `TypeBar` (field above the phone keyboard: new chars sent as `T`, deletions as DEL, IME Send = ENTER; types into whatever field is focused on the TV). No MENU.
- `KeyboardScreen.kt` — TV search: scope slider Bioskop | Tube | Muzika (`S m|t|a`), query sent live; results from the TV listed below (poster via Coil, title, year · genre, source app), scroll hides the keyboard, tap = `SO key` and back to the remote. IME Search = `SG`.
- `Updater.kt` — `RemoteUpdater` reads `releases/latest.json` (entry "remote") on GitHub on every `onStart` (auto at most once an hour, `RemoteUpdater.request`) and from ⋮ → Proveri ažuriranja (manual: also shows a skipped version, toasts "latest version" / "couldn't check"); `UpdateBanner` (top pill: New version · Update · ✕ = skip that version) downloads the APK and commits a PackageInstaller session (`UpdateReceiver` shows the system confirmation; REQUEST_INSTALL_PACKAGES). A release must bump `versionCode` and update `latest.json`.
- `Strings.kt` — `RStrings` SR/EN; language follows the launcher (`L` / OK field 5).
- `ScanScreen.kt` — CameraX + zxing QR scan.
- `Glass.kt` — `bubble()` surface + `Animatable.wobble()` (shared by all bubbles), `RemoteKey(bubble = true)`; surfaces: calm near-black `remoteBackground`, `glass()` = faint fill + hairline border (name kept), `RemoteKey`. UI designed at 380x780 dp and scaled to the screen.
- Design source: `../Android Daljinski/Daljinski Mobilni.jpeg`.

## Protocol (TV side: `app/.../launcher/remote/RemoteServer.kt`, TCP 8642)
- QR: `maverick://connect?h=ip&p=port&k=token&n=tv&w=wifi` (shown by `RemoteQrDialog` in `app/.../ui/components/Overlays.kt`).
- Handshake: `HELLO <token> <urlencoded phone model>` → `OK name|wifi|vol|max|lang` or `DENIED`.
- Phone → TV (one per line): `D/R/U <keycode>` (down/repeat/up), `K <keycode>` (tap), `T <text>`, `V 0..1000` (volume), `S m|t|a <query>` (search Bioskop / Tube / Muzika), `SG` (go to results), `SO <key>` (play result, key = `<itemId>-<sourceId>`), `O tv|cinema|music` (open section like the Home bubble), `O movies|series|tube` (Bioskop on that tab), `O recent|playlists|genres` (Muzika, focus that section; ignored if the music feed is empty), `O optimize` (same as the dock's Optimizacija, toast on the TV), `P` (ping → `P`).
- TV → phone: `P`, `L sr|en` (language changed), `RS <json>` = `{q, busy, items:[{k,t,s,b,i}]}` (key, title, subtitle, source name, image url), max 40, sent on every result change (debounced 150 ms).
- TV side of `O`/`SO`: `RemoteServer.actions` → `MainActivity.runRemote` (if the launcher is in the background it presses HOME first and runs it on resume).
- Keys injected on the TV by `Injector.java` via local ADB shell (`app_process`, scrcpy-style). Needs the TV's "allow USB debugging" prompt accepted once. Volume via `AudioManager`, or VOLUME± keys when volume is fixed (HDMI-CEC).
- Any protocol change must be made on both sides (remote + `RemoteServer.kt`) and stay backward-tolerant where cheap (old phone app ↔ new launcher).
- Music search (`S a`): `RealContentRepository.searchMusic` = matching items from music apps' channels/Watch Next + radio stations (`data/RadioSource.kt`, radio-browser.info, no key) + one "play <query> in <app>" per music app (`msearch:<pkg>`, `MEDIA_PLAY_FROM_SEARCH`). Selecting: radio plays inside the launcher (`RadioPlayer`, MediaPlayer + audio focus; Play/Pause key toggles it while the launcher is in front) and the launcher shows Muzika; app items start the app, then after 3.5 s HOME is injected and Muzika opens.
- TV-side search handling: `MainActivity.kt` collects `RemoteServer.searches`; from another app it injects HOME first and applies on resume; `LauncherViewModel.remoteSearch` (Tube = YouTube results only).

## Notes
- UI text in `Strings.kt` (SR/EN, follows the TV language). Style goal: minimal and professional — no glow dots, no gradients on keys, no coloured accents.
- Testing the full chain needs the launcher on the TV too: `./gradlew :app:assembleRelease --no-daemon` + `adb install -r` (installing is allowed; never change the TV's launcher setup).
