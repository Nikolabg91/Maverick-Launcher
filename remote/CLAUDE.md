# Maverick daljinski (phone remote, module `:remote`)

Phone app `com.maverick.remote` that drives the Maverick launcher on the TV over the local network.
Development of the remote happens in its own chat; launcher work stays in the other one. Root `CLAUDE.md` still applies (toolchain, resource limits, privacy of screenshots, test TV rules).

## Build / check
- Release APK: `./gradlew :remote:assembleRelease --no-daemon` → `remote/build/outputs/apk/release/remote-release.apk`, then copy to `../Android Daljinski/Maverick-Daljinski.apk` (that is the file the user installs on the phone).
- Previews (Paparazzi, JVM, no emulator): `./gradlew :remote:recordPaparazziDebug --no-daemon` → `remote/src/test/snapshots/images/` (tracked in git). Tests in `remote/src/test/.../RemoteShots.kt` (400x820 dp, `Tv` with fake data — no real names/IPs).
- Bump `versionCode`/`versionName` in `remote/build.gradle.kts` for a release; note it in `releases/CHANGELOG.md` and put the APK in `releases/Maverick-Daljinski-vX.Y.Z.apk` (only when the user asks for a release).
- Phone install: the user installs the APK themselves (no phone on adb unless they say so).

## Files (`remote/src/main/java/com/maverick/remote/`)
- `MainActivity.kt` — pages SCAN / REMOTE / KEYBOARD / OFFLINE (`AnimatedContent`: search slides the remote up, keyboard comes from below). Connects in `onStart`, `pause()` in `onStop` (no connection in background), client kept across rotation.
- `RemoteClient.kt` — `Tv` (parsed from QR, saved in prefs "tv"), `Link` state, single TCP socket with `tcpNoDelay`, outbox channel, auto-reconnect every 800 ms, ping `P` every 4 s, stale commands dropped on reconnect. `disconnect()` = user chose offline (no auto-reconnect), `pause()` = temporary.
- `RemoteScreen.kt` — main remote UI (compact header SSID · TV name, D-pad, sliding play/pause, volume, ⋮ menu rescan/disconnect). No divider lines.
- `KeyboardScreen.kt` — TV search: top slider Filmovi/Serije | Tube, query sent live, Pretraži = `SG`.
- `ScanScreen.kt` — CameraX + zxing QR scan.
- `Glass.kt` — glass look (`remoteBackground`, `RemoteKey` etc.). UI designed at 380x780 dp and scaled to the screen.
- Design source: `../Android Daljinski/Daljinski Mobilni.jpeg`.

## Protocol (TV side: `app/.../launcher/remote/RemoteServer.kt`, TCP 8642)
- QR: `maverick://connect?h=ip&p=port&k=token&n=tv&w=wifi` (shown by `RemoteQrDialog` in `app/.../ui/components/Overlays.kt`).
- Handshake: `HELLO <token> <urlencoded phone model>` → `OK name|wifi|vol|max` or `DENIED`.
- Commands (one per line): `D/R/U <keycode>` (down/repeat/up), `K <keycode>` (tap), `T <text>`, `V 0..1000` (volume), `S m|t <query>` (search Bioskop / Tube), `SG` (go to results), `P` (ping → `P`).
- Keys injected on the TV by `Injector.java` via local ADB shell (`app_process`, scrcpy-style). Needs the TV's "allow USB debugging" prompt accepted once. Volume via `AudioManager`, or VOLUME± keys when volume is fixed (HDMI-CEC).
- Any protocol change must be made on both sides (remote + `RemoteServer.kt`) and stay backward-tolerant where cheap (old phone app ↔ new launcher).
- TV-side search handling: `MainActivity.kt` collects `RemoteServer.searches`; from another app it injects HOME first and applies on resume; `LauncherViewModel.remoteSearch` (Tube = YouTube results only).

## Notes
- UI text is Serbian (latin) hard-coded in the composables (no i18n in the remote yet).
- Testing the full chain needs the launcher on the TV too: `./gradlew :app:assembleRelease --no-daemon` + `adb install -r` (installing is allowed; never change the TV's launcher setup).
