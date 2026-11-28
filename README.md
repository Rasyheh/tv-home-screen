# Cozy Home

A cozy family home screen for a TCL Google TV, built from scratch in Kotlin and Jetpack Compose for TV.

- **Prayer times for Riyadh**, offline, Umm al-Qura method (Isha +30 min in Ramadan), in a right-to-left strip with a countdown to the next prayer.
- **Prayer alert:** a small card in the top-right corner over any app or HDMI input, with **Play Adhan** (pauses your show, resumes it afterwards) and **Dismiss**.
- **Family photo frame:** photos from a USB drive, a new one every 5 minutes, captions taken from the file names.
- **Three app rows** (Watch together, Kids corner, Around the house) you rearrange with the remote, plus an **Inputs** panel and a **Settings** panel.

It replaces the stock Google TV Home. Everything can be undone (see [Undo everything](#undo-everything)).

| | |
|---|---|
| Device | TCL Google TV, Android TV OS 11 (API 30), 32-bit, ~2 GB RAM |
| Package | `com.rabuaysheh.tvcozyui` |
| Modules | `:prayer` (pure Kotlin, prayer maths + tests), `:app` (the launcher) |
| Design | `docs/design/cozy-home-hifi.html` is the source of truth |
| Docs | `docs/HANDOFF.md` (spec), `docs/PLAN.md` (phases, known issues), `docs/project-summary.md` (what we built), `docs/cheat-sheet.md` (every adb command), `docs/code-base-arch.md` (code and architecture) |

## Build (Windows, PowerShell)

Needs JDK 17+ (Android Studio's bundled runtime is fine) and the Android SDK.

```powershell
.\gradlew.bat test assembleRelease
```

The APK lands in `app\build\outputs\apk\release\app-release.apk`. Signing uses a keystore kept **outside the repo**; set it up once with `docs/SIGNING.md`. Always install release-signed builds: a debug-signed install blocks later release updates.

## Install on the TV

Every TV change is logged in `tv-logs/CHANGELOG.md` with its undo. Back up first (see `tv-logs/phase8-before/` for the snapshot we took).

1. On the TV: Developer options › turn on **Network debugging**. Then connect:
   ```powershell
   adb connect <TV_IP>:5555
   ```
2. Install (or update) the app:
   ```powershell
   adb install -r app\build\outputs\apk\release\app-release.apk
   ```
3. Let the prayer card draw over other apps:
   ```powershell
   adb shell appops set com.rabuaysheh.tvcozyui SYSTEM_ALERT_WINDOW allow
   ```
4. Let the app read (never write) the Adhan files and the USB photos:
   ```powershell
   adb shell pm grant com.rabuaysheh.tvcozyui android.permission.READ_EXTERNAL_STORAGE
   ```
5. **Adhan audio** (not in the repo, you supply it): copy two MP3s to the TV. With only one file, it is used for all prayers. No files means no Play Adhan button.
   ```powershell
   adb push "docs\adhan\Adhan - Fajar.mp3" /sdcard/CozyHome/adhan_fajr.mp3
   ```
   ```powershell
   adb push "docs\adhan\Adhan - Normal.mp3" /sdcard/CozyHome/adhan.mp3
   ```
6. **Photos:** on a USB drive, make a folder `CozyPhotos` at the root and copy JPG/PNG/WebP files in. The file name becomes the caption (`trip-awesome-jordan.jpg` → "Trip Awesome Jordan"). Plug it into the TV. Photos never go to GitHub.
7. **Make it Home.** TCL's firmware always opens Google TV on the Home key, so Cozy Home only becomes Home when Google TV and Google's Recovery Home are disabled (disabled, not uninstalled):
   ```powershell
   adb shell cmd package set-home-activity com.rabuaysheh.tvcozyui/.MainActivity
   ```
   ```powershell
   adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx
   ```
   ```powershell
   adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith
   ```
   Press Home straight away. If anything other than Cozy Home appears, undo at once (next section).
8. Turn **Network debugging** off when you're done (port 5555 is unencrypted).

### Permissions the app uses
| Permission | Why |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Show the prayer card over other apps and HDMI |
| `FOREGROUND_SERVICE` (+ media playback type) | Keep the card and the Adhan alive while they're up |
| `RECEIVE_BOOT_COMPLETED` | Reschedule the prayer alerts after a restart |
| `READ_EXTERNAL_STORAGE` | Read the Adhan MP3s and the USB photos (read-only) |
| `<queries>` block | List the installed TV apps for the rows (no `QUERY_ALL_PACKAGES`) |

## Undo everything

Full detail, including a **remote-only** way with no PC: `docs/fail-safe-runbook.md`. Every change ever made is in `tv-logs/CHANGELOG.md`.

The TV can never end up on a black screen: Android keeps a last-resort Home inside TV Settings, which we never touch.

With ADB connected, run these **in this order** (Google TV first, otherwise Google's Recovery screen takes over Home):

```powershell
adb shell pm enable com.google.android.apps.tv.launcherx
```
```powershell
adb shell pm enable com.google.android.tungsten.setupwraith
```
```powershell
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
```

Then, to remove Cozy Home itself:

```powershell
adb shell appops set com.rabuaysheh.tvcozyui SYSTEM_ALERT_WINDOW default
```
```powershell
adb shell pm revoke com.rabuaysheh.tvcozyui android.permission.READ_EXTERNAL_STORAGE
```
```powershell
adb shell rm -r /sdcard/CozyHome
```
```powershell
adb uninstall com.rabuaysheh.tvcozyui
```

Uninstalling also deletes the saved layout and settings. Older APKs to roll back to are kept in `%USERPROFILE%\CozyHomeBackups\` (not in the repo).

## Known issues

Kept in one place: the **Known issues** list in `docs/PLAN.md`.

## Credits and licenses

- **Fonts:** [Nunito](https://fonts.google.com/specimen/Nunito) and [Tajawal](https://fonts.google.com/specimen/Tajawal), both under the SIL Open Font License 1.1. License texts: `docs/licenses/Nunito-OFL.txt`, `docs/licenses/Tajawal-OFL.txt`.
- **Prayer times:** [adhan-java](https://github.com/batoulapps/adhan-java) (MIT), with our own Ramadan Isha rule, checked against the official Umm al-Qura calendar.
- **Adhan audio:** not included. Supplied by the owner for personal use and kept out of the repo (`*.mp3` is gitignored).
- The optional debloat step (Phase 9, using CleanYourTV as a reference) has not been done, so nothing from it is used here.

Private family project, not for distribution.
