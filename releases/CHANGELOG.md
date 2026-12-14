# Changelog

## v0.2.0 – 2026-12-15

First release of the **phone remote** and a large round of visual work on the launcher.

### Downloads
- `Maverick-Launcher-v0.2.0.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- `Maverick-Daljinski-v0.2.0.apk` – phone remote (Android phone, 8.0+)

### New: phone remote "Maverick daljinski"
- QR pairing: the **QR** button in the TV top bar shows a code; the app scans it (CameraX + ZXing) and connects over Wi-Fi with a per-TV token.
- Minimal glass remote: D-pad + OK, Back, Home, Menu, previous/next, sliding play/pause toggle, volume slider, haptic feedback, key repeat on hold.
- Header shows the Wi-Fi name (SSID) and the TV name; ⋮ menu → scan again / disconnect.
- Search: the remote slides up into a search screen with a *Movies/Series | Tube* switch. Typing shows live in the TV search; *Tube* = YouTube results only; *Search* moves the TV focus to the first result. Works even if another app is open (the TV returns to Maverick first).
- Reconnects automatically after the phone is unlocked or the app comes back to the foreground.
- TV side: keys are injected through the TV's own local ADB, so they work in every app (needs "Always allow" on the TV's debugging prompt once).

### Launcher
- Bubbles: when focus moves to a neighbouring bubble, the liquid flows over, a thin bridge snaps, and the new bubble wobbles – the joint looks like one body. No transition when focus comes from the top bar or the dock.
- Neutral focus everywhere (white rim + grey glow), no coloured highlights; the *Tiles* theme was removed.
- Big bubble: same glass style, white glow only, fainter gloss.
- Dock animations: off / *Balloon* / *Swirl* (calm white portal, no sparks), selectable in *Settings → Appearance*. The home menu lifts and shrinks so an open dock never covers it.
- Clock: frosted glass digits without outline; now at the far right of the top bar, with settings and the QR button to its left.
- Music: smaller app badges on highlighted cards; top bar shows only the clock.
- Setup is no longer automatic: the first-run prompt and "Automatic setup" were removed. Each step is its own button in *Settings → General → Launcher*, including a new one to turn off other launchers' accessibility services.

### Fixes
- Changing a switch in any settings page no longer throws you back to the home screen (the switch animation crashed the app).

## v0.1.0
- First version of the launcher: bubbles / slide bar / big bubble themes, Bioskop (Movies, Series, Tube), search, music, dock, profiles, PIN lock, icon packs, auto-optimization.
