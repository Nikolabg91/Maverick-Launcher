# Changelog

All versions of **Maverick System**: the TV launcher (*Maverick Launcher*) and the phone remote (*Maverick Remote*, shown as *Maverick daljinski* in Serbian). APK files of older versions are kept in the [GitHub releases](https://github.com/Nikolabg91/Maverick-System/releases).

## Launcher v0.6.1 – 2026-12-17

Faster, lighter on an idle TV, and a tidier search.

### Downloads
- `Maverick-Launcher-v0.6.1.apk` – TV launcher (Android 8.0+)
- The phone remote is unchanged: `Maverick-Remote-v0.6.1.apk`

Installed launchers offer this version by themselves.

### Launcher
- **Faster start**: the APK carries a baseline profile for all of the launcher's code. Many TV boxes never apply it by themselves, so about 90 s after the first start of a new version Maverick asks Android to compile it ahead of time over local ADB (without ADB it is left to Android). The first start and the first screen changes no longer wait for the JIT.
- **Search**: a title offered by several apps is one row instead of one row per app. OK opens it in the first app; move right to pick another app from the chips at the end of the row.
- **Weather for your town**: the town is found from the TV's public IP address (ipwho.is, backup ipapi.co), checked at most once a day. There is no default town any more; without one, the town is simply not shown.
- **Neon theme**: the equalizer under the focused icon plays for about 4 s and then rests, so an idle TV doesn't keep redrawing 60 times a second.
- **Settings**: the clock is at the far right of the top bar, as on the home screen.
- **Settings → General → Launcher**: the *Start / Remove* buttons sit under the stock launcher's status instead of floating above its title.
- **Settings → Appearance → Home screen**: the description lists the current themes (it still mentioned the removed glass tiles and not Neon).
- Back goes through Android's predictive back system (no visible change on a TV; removes a system warning and is ready for newer Android versions).

### For developers
- Unit tests for saved settings (round trip, old and broken data), the phone protocol (QR code, search results), app channel parsing, search grouping and the weather location.
- `tools/gen_baseline_profile.py` regenerates the baseline profile; `tools/stitch_screenshots.py` no longer overwrites newer phone-remote screenshots with old snapshots.

## Launcher v0.6.0 – 2026-12-17

A new theme for the TV launcher: **Neon**.

### Downloads
- `Maverick-Launcher-v0.6.0.apk` – TV launcher (Android 8.0+)
- The phone remote is unchanged: `Maverick-Remote-v0.6.1.apk`

Installed launchers offer this version by themselves.

### Launcher
- **Neon theme** (Settings → Appearance → Home screen → Neon): chamfered gunmetal panels with neon corner brackets (cyan / magenta) and neon line icons for TV, Cinema and Music. On focus a panel grows quickly, its brackets flicker on, and a neon ring and an equaliser appear around the icon. The menu is centred on the whole screen.
- **Neon dock**: a metal bar with pointed ends and neon brackets that opens from the centre in a quarter of a second; items appear from the centre outwards, and the focused one gets a neon ring.
- **Cyber neon background**: dark graphite with a fine grid and soft cyan and magenta glows. Choosing the Neon theme turns it on; it can be changed in Background color.
- Top bar buttons, settings tiles and the section circle follow the Neon theme too.

## Remote v0.6.1 – 2026-12-17

Fixes and a roomier layout for the phone remote.

### Downloads
- `Maverick-Remote-v0.6.1.apk` – phone remote (Android 8.0+)
- The TV launcher is unchanged: `Maverick-Launcher-v0.5.2.apk`

Installed remotes offer this version by themselves.

### Remote
- **Back after typing**: Back that hides the phone keyboard now also closes the typing bar and returns to the full remote.
- **Bigger touchpad**: the D-pad circle is as large as the space allows and centred between Back / Home and the media keys.
- **Longer volume slider**: it now reaches down to the media keys.

## Remote v0.6.0 – 2026-12-16

A tidier phone remote with media keys and typing on the TV.

### Downloads
- `Maverick-Remote-v0.6.0.apk` – phone remote (Android 8.0+)
- The TV launcher is unchanged: `Maverick-Launcher-v0.5.2.apk`

Installed remotes offer this version by themselves.

### Remote
- **New layout**: Back / Home, the touchpad and the volume slider sit right under the TV / Cinema / Music bubbles.
- **Media keys**: previous / play-pause / next row above Search.
- **Type on the TV**: the keyboard button (where play/pause used to be) opens the phone keyboard; letters appear in whatever field is focused on the TV, deleting deletes there too, Enter sends Enter.
- **Updates**: the remote also checks for a new version when you come back to it (at most once an hour, handy when it is the phone's home screen), and *⋮ → Check for updates* checks right away.

## v0.5.3 – 2026-12-17

A debug log to track down problems on any TV.

### Downloads
- `Maverick-Launcher-v0.5.3.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- The phone remote is unchanged: `Maverick-Remote-v0.5.0.apk`

Installed launchers offer this version by themselves.

### Launcher
- **Diagnostics** (*Settings → General → Diagnostics → Debug logging*, off by default). While it is on, Maverick keeps a log on the TV, also across restarts:
  - a header with the device state (Maverick version, model, Android version, current home screen, Home button service, other launchers and accessibility services, network ADB, retail mode);
  - launcher setup steps and results, ADB commands with their answers, the Home button service taking over, other launchers' services being switched off, update checks and failed installs, sound output changes, phone remote connections, apps that fail to open, on-screen messages;
  - warnings and errors from Maverick's own system log, and the full error of a crash.
- The log (up to ~3 MB, oldest part dropped) can be opened on a phone on the same Wi-Fi by scanning a QR code, saved to the Download folder, pulled with ADB, or deleted. Maverick writes no passwords, Wi-Fi names or IP addresses into it.

## v0.5.2 – 2026-12-16

Maverick takes over the Home button on any TV, the way other custom launchers do.

### Downloads
- `Maverick-Launcher-v0.5.2.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- The phone remote is unchanged: `Maverick-Remote-v0.5.0.apk`

Installed launchers offer this version by themselves.

### Launcher
- **The Home button service works with any launcher**: *Skip system launcher* used to know only five stock launchers (Google TV, Android TV, Amazon…). Now it recognizes every other home screen on the TV, including TV makers' own launchers (TCL, Xiaomi, Philips…) and retail-mode launchers, the same way Projectivy and similar launchers take over Google TV.
  - setup wizards are never skipped;
  - a launcher you open yourself from *Settings → General → Launcher → Switch launcher* (or by *Restore previous setup*) is left alone for 30 s.
- **First-start offer**: when Maverick isn't the home screen yet and the Home button service is off, Maverick asks once *Make Maverick your home screen?*. *Yes, set it up* runs the default-launcher step (Home role, or the Home button service if the TV doesn't allow it) and opens *Settings → General → Launcher* with the result. It shows before the phone-remote QR.

## v0.5.1 – 2026-12-16

Bug fixes for TVs without root, the dock and the home screen.

### Downloads
- `Maverick-Launcher-v0.5.1.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- The phone remote is unchanged: `Maverick-Remote-v0.5.0.apk`

Installed launchers offer this version by themselves.

### Launcher
- **Making Maverick the default launcher works on more TVs** (*Settings → General → Launcher → Default launcher*):
  - the system "choose a home app" window now really opens (before, it closed by itself, so the button seemed to do nothing);
  - with ADB, Maverick tries the Home role and then `set-home-activity`; if the TV refuses both (e.g. Google TV without root), it takes over the **Home button** with its own accessibility service instead;
  - without ADB, and when the TV has no "home app" choice, the accessibility settings open so you can turn on *Maverick Home button*.
- **System launcher (Start / Remove)** and **Other launchers' services** always give an answer now:
  - when network debugging is off, they say so right away instead of waiting up to a minute;
  - without ADB they open the right system screen (app info / accessibility settings) so you can do the step yourself;
  - *Start* when the stock home screen is already running says so; the buttons are no longer coloured as if one were selected.
- **Retail (store demo) mode** and debugging blocked by a device policy are detected and explained in *Settings → General → Launcher*.
- Long actions in that page can no longer stay on "Working…" forever (90 s limit).
- **Dock only on the home screen**: other screens (All apps, Music, Cinema, Settings) have no dock, so it can't trap focus there any more.
- The dock option **Off** was removed: the dock is either on demand or always open (a saved "Off" becomes "On demand").
- **Home screen bubbles**: the liquid flow between bubbles was removed; bubbles still wobble when they get focus.

## v0.5.0 – 2026-12-16

Clock styles, a cleaner top bar and easier menu navigation with the remote.

### Downloads
- `Maverick-Launcher-v0.5.0.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- `Maverick-Remote-v0.5.0.apk` – phone remote (Android phone, 8.0+)

Installed v0.4.0 apps offer this version by themselves.

### Launcher
- **Clock styles** (*Settings → Appearance → Clock*), with a live preview:
  - *Glass* (frosted glass, as before), *Dot matrix*, *Thin*, *Outline*, *Bold* and *Digital* (seven-segment);
  - four sizes: Small, Medium, Large, Extra large;
  - the chosen style is used on every screen.
- **Hide the QR button**: *Settings → Appearance → Top bar → Phone remote (QR)*.
- **Left goes back in menus**: when focus can't move further left, the Left key works as Back (not on the home screen or in search, where Left moves the text cursor). Holding the key goes back only one screen.
- **Focus is remembered when going back**:
  - Settings returns to the tile you opened (e.g. *Appearance*), and each settings page returns to the category you were in;
  - the home screen returns to the settings gear or the QR button if you left from there;
  - Cinema returns to the search button after a search.
- The dock handle under the home screen now shows **three dots** instead of an arrow.
- Messages such as *"… is not installed on this device"* now follow the interface language.

### Phone remote "Maverick Remote"
- The app is now called **Maverick Remote** on English phones (still *Maverick daljinski* on Serbian ones).
- Checks for updates in the renamed repository (**Maverick System**).

## v0.4.0 – 2026-12-15

Automatic updates for the launcher and the phone remote, sound settings, and a launcher that keeps its place after a reboot.

### Downloads
- `Maverick-Launcher-v0.4.0.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- `Maverick-Remote-v0.4.0.apk` – phone remote (Android phone, 8.0+)

From this version on, both apps offer new versions by themselves; install this one manually once.

### Launcher
- **Updates**:
  - Maverick checks [`releases/latest.json`](latest.json) in this repository (at most every 6 hours, or *Settings → General → Update → Check*).
  - A new version shows a dialog on the home screen: *Update* or *Later*.
  - The update downloads and installs by itself through the TV's local ADB, and the launcher restarts. Without ADB, Android's installer asks for confirmation.
- **Sound** (*Settings → General → Sound*):
  - volume;
  - sound output: System (unchanged), Automatic (HDMI if a TV is connected, else analog) or a fixed device (HDMI 0/1/2, analog, USB);
  - mixer at maximum (unmutes Master / PCM / HDMI-S/PDIF);
  - test tone.
  The output is set again about 20 s after every start, so a separate audio app is no longer needed on Android-x86 boxes.
- **Phone remote QR opens by itself** about 10 s after start when no phone is connected, and closes when one connects.
- **Other launchers can't take Home back**: while Maverick is the default, accessibility services of other launchers are switched off again whenever they reappear (also after a reboot), and those launchers lose the permission they used to turn them back on. *Revert* gives it back.
- Flutter apps no longer crash at start on older Intel GPUs (Broadwell/Haswell): Maverick opens them with Impeller turned off.
- Google TV based ROMs: Google's launcher is never turned off any more (that caused a black screen at boot).
- Fixed: a crash at start caused by the size of the translation table.

### Phone remote "Maverick Remote"
- **Updates from inside the app**: when a newer version exists, a bar at the top offers *Update*; Android asks you to confirm the install (the first time it also asks to allow installs from Maverick Remote). ✕ hides that version.
- Can be the phone's **home app** (a phone used only as a remote): it starts right after the phone boots, Back on the main screen does nothing and the navigation bar is hidden.

## v0.3.0 – 2026-12-15

New phone-remote layout with a touchpad, music search with radio, more YouTube content in Cinema, and 10 fun interface languages.

### Downloads
- `Maverick-Launcher-v0.3.0.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- `Maverick-Daljinski-v0.3.0.apk` – phone remote (Android phone, 8.0+)

Install the new launcher and the new remote together: the music search needs both.

### Phone remote "Maverick Remote"
- New layout: the header shows the TV name and an **Optimize** button, with ⋮ (scan again / disconnect) next to it.
- **Section bubbles** TV / CINEMA / MUSIC open those screens on the TV directly:
  - Cinema opens *Movies / Series / Tube*;
  - Music opens *History / Playlists / Genres*.
- **Touchpad D-pad**: one big glass bubble.
  - Swipe to move. Keep the finger down after a swipe to repeat the move.
  - Tap = OK. Hold still = long OK.
  - The bubble leans with your finger and wobbles. An arrow flies in the swipe direction, and a tap sends a ripple from the touch point.
- Volume: a thin line whose thumb grows while you drag it and springs back with a wobble.
- Bubble-style Back / Home buttons, jelly wobble on every tap. Menu and previous/next buttons were removed.
- Search has three scopes: **Cinema | Tube | Music**.
  - Results now show on the phone too, with poster, year · genre and the source app.
  - Tap a result to play it on the TV.
  - Scrolling hides the keyboard.
- **Music search** finds songs and albums from your music apps, **internet radio stations** (radio-browser.info, free) and a "play in <app>" shortcut for each music app.

### Launcher
- **10 fun languages** in *Settings → Language*: Pirate, Yoda, Klingon, Medieval, Robot, Caveman, Swedish Chef, Leetspeak, Valley Girl and Shakespeare. Long labels shrink automatically so they always fit inside bubbles and circles.
- **Cinema → Tube** has more shelves:
  - *New*;
  - *Continue watching*, which now also lists videos started from Maverick;
  - *Recommended*, videos related to what is in *New*;
  - two *More like: …* shelves based on what you watched last.
  The related videos come from YouTube's public web data, with no account or API key.
- The *Opens in* row was removed from the Tube tab. The YouTube app is chosen in *Settings → Apps → Default apps*.
- **Music**:
  - History keeps what you played earlier and always shows *now playing* + at least 4 items (filled with genre/playlist picks until there is enough history). The column scrolls, and bubble edges are no longer cut off.
  - Choosing a song first tries to start it in the background through the music app's media service, without opening the app. If the app does not allow that (e.g. Spotify), it opens and Maverick comes back to Music as soon as the sound starts.
  - **Radio** from the phone search plays inside the launcher. The remote's Play/Pause key controls it.

## v0.2.0 – 2026-12-15

First release of the **phone remote** and a large round of visual work on the launcher.

### Downloads
- `Maverick-Launcher-v0.2.0.apk` – TV launcher (Android TV / Google TV, Android 8.0+)
- `Maverick-Daljinski-v0.2.0.apk` – phone remote (Android phone, 8.0+)

### New: phone remote "Maverick Remote"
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
- First version of the launcher: bubbles / slide bar / big bubble themes, Cinema (Movies, Series, Tube), search, music, dock, profiles, PIN lock, icon packs, auto-optimization.
