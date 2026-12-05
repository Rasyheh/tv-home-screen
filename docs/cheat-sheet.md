# ADB cheat sheet (Cozy Home)

Every `adb` command used on this project, grouped by what it's for. Mined from `tv-logs/CHANGELOG.md`,
`tv-logs/README.md`, `docs/fail-safe-runbook.md`, `README.md`, `docs/PLAN.md`, `docs/HANDOFF.md` and the git history.

- **Shell:** PowerShell on the Windows PC, from `G:\Code\tv-home-screen`.
- **TV:** `192.168.1.108:5555`. **Our package:** `com.rabuaysheh.tvcozyui`.
- **Changes TV?** ✅ read-only, ⚠️ changes the TV (ask first, log it in `tv-logs/CHANGELOG.md` with its undo).
- ➕ = a handy companion command that isn't in the logs; everything else was actually used on this project.
- `adb shell <cmd>` runs `<cmd>` on the TV. Anything after `adb shell` is Android's shell, not PowerShell,
  so `grep` works inside quotes there; on the PC side use `findstr` or `Select-String`.

> **TV stuck? Type this (in this order):**
> ```powershell
> adb connect 192.168.1.108:5555
> adb shell pm enable com.google.android.apps.tv.launcherx
> adb shell pm enable com.google.android.tungsten.setupwraith
> adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
> ```
> Google TV first, then Recovery, or Recovery grabs Home. No PC? See `docs/fail-safe-runbook.md` §3 (remote only).

---

## Contents
1. [Connect and disconnect](#1-connect-and-disconnect)
2. [Read-only snapshots](#2-read-only-snapshots-backups-before-changes)
3. [Back up and pull files](#3-back-up-and-pull-files)
4. [Install, update and undo](#4-install-update-and-undo)
5. [Make Cozy Home the Home app](#5-make-cozy-home-the-home-app)
6. [Permissions](#6-permissions)
7. [Adhan MP3s](#7-adhan-mp3s)
8. [Open apps, inputs and screens](#8-open-apps-inputs-and-screens)
9. [Remote control from the PC (key events)](#9-remote-control-from-the-pc-key-events)
10. [Screenshots](#10-screenshots)
11. [Speed and memory](#11-speed-and-memory)
12. [Logs](#12-logs)
13. [Power and reboot](#13-power-and-reboot)
14. [Things we never do](#14-things-we-never-do)

---

## 1. Connect and disconnect

On the TV first: Settings › System › Developer options › **Network debugging** on.

| Command | What it does | Changes TV? |
|---|---|---|
| `adb connect 192.168.1.108:5555` | Opens an ADB link over Wi-Fi. The TV asks "Allow network debugging?" the first time: accept. | ✅ |
| ➕ `adb devices` | Lists connected devices. `device` = good, `unauthorized` = accept the prompt on the TV, `offline` = reconnect. | ✅ |
| ➕ `adb disconnect 192.168.1.108:5555` | Closes the link from the PC side. | ✅ |

**Parameters:** `192.168.1.108` is the TV's IP, `5555` the ADB port.

**When done:** turn Network debugging **off** on the TV. Port 5555 is unencrypted and anyone on the Wi-Fi
could connect. (In standby the TV drops its network, so ADB disconnects by itself; reconnect after waking it.)

---

## 2. Read-only snapshots (backups before changes)

Taken in Phase 1 (`tv-logs/`) and again before Phase 8 (`tv-logs/phase8-before/`). Redirect to a file with `> tv-logs\name.txt`
(text output is fine in PowerShell; see §10 for why images are different).

| Command | What it does | Changes TV? |
|---|---|---|
| `adb shell getprop` | Every system property: model, Android version, build, CPU ABI (`armeabi-v7a`, 32-bit). Saved as `getprop.txt`. | ✅ |
| ➕ `adb shell getprop ro.build.version.release` | One property only (here: Android version `11`). | ✅ |
| `adb shell pm list packages -f` | Every installed package. `-f` adds the APK path (`package:/path/base.apk=name`). | ✅ |
| `adb shell pm list packages -d` | Only **disabled** packages (`-d`). Compare before and after any disable. | ✅ |
| ➕ `adb shell pm list packages -s` / `-3` | System only (`-s`) / third-party only (`-3`). | ✅ |
| `adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME` | Which app opens on Home **right now**. `-a` = intent action, `-c` = category, `--brief` = just priority + component. | ✅ |
| `adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME` | **All** Home candidates and their priority (found Google TV 2, Recovery 1, FallbackHome). | ✅ |
| `adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.LEANBACK_LAUNCHER` | Every app that shows on a TV home screen (22 of them). Same list Cozy Home's rows use. | ✅ |
| `adb shell dumpsys package preferred-xml` | The saved "preferred activities" (which app is the chosen Home), as XML. | ✅ |
| `adb shell "dumpsys package com.rabuaysheh.tvcozyui \| grep version"` | Installed versionCode / versionName of Cozy Home. The quotes keep `grep` on the TV side. | ✅ |
| `adb shell dumpsys meminfo` | Memory per process (PSS). Add a package to see one app: `dumpsys meminfo com.rabuaysheh.tvcozyui`. | ✅ |
| `adb shell cat /proc/meminfo` | Kernel memory totals: `MemTotal` 2 GB, `MemAvailable` ~450 MB idle. | ✅ |
| `adb shell wm size` / `adb shell wm density` | Screen 1920×1080, density 320 (so 1 hi-fi px = 0.5 dp). Without a value these only **read**. | ✅ |
| `adb shell dumpsys tv_input` | TV inputs and their ids/states (HDMI 2 = `…/HW1413744384`, the PS5). | ✅ |
| `adb shell sm list-volumes` | Storage volumes. With the USB drive: `public:8,1 mounted AE95-B479`. | ✅ |
| `adb shell ls -la /storage` | What's under `/storage` (the USB drive shows as `/storage/AE95-B479`). | ✅ |
| `adb shell ls -la /storage/AE95-B479/CozyPhotos` | Lists the photo folder on the USB drive. | ✅ |

---

## 3. Back up and pull files

`adb pull <on-TV path> <PC path>` copies **from** the TV. Read-only on the TV side.

| Command | What it does | Changes TV? |
|---|---|---|
| `adb shell pm path com.rabuaysheh.tvcozyui` | Prints where the installed APK lives, e.g. `package:/data/app/~~…/base.apk`. | ✅ |
| `adb pull /data/app/~~…/base.apk "$env:USERPROFILE\CozyHomeBackups\cozyhome-0.6.1.apk"` | Saves the installed APK to the PC **before every update**, so we can roll back. Paste the path from `pm path` without `package:`. | ✅ |
| `adb pull /sdcard/cozy_shot.png .` | Copies a screenshot to the current PC folder (see §10). | ✅ |
| `adb pull /storage/AE95-B479/CozyPhotos/<file>.jpg .` | Copied the 3 test photos to the PC to debug Phase 7 decoding. | ✅ |

Backups so far in `%USERPROFILE%\CozyHomeBackups\`: `cozyhome-0.1.0.apk` … `cozyhome-0.6.1.apk`.

---

## 4. Install, update and undo

Build first: `.\gradlew.bat test assembleRelease`. Always install the **release-signed** APK: a debug-signed install
blocks later release updates (different signature).

| Command | What it does | Changes TV? |
|---|---|---|
| `adb install app\build\outputs\apk\release\app-release.apk` | First install (Phase 2, 0.1.0). | ⚠️ |
| `adb install -r app\build\outputs\apk\release\app-release.apk` | **Update** in place, keeping settings and layout. `-r` = replace existing app. Used ~30 times. | ⚠️ |
| `adb install -r -d "$env:USERPROFILE\CozyHomeBackups\cozyhome-0.5.0.apk"` | **Undo** an update: reinstall an older backup. `-d` = allow a lower versionCode (downgrade). | ⚠️ |
| `adb uninstall com.rabuaysheh.tvcozyui` | Removes **our own app** and its saved layout/settings. Last resort if a downgrade is refused. | ⚠️ |
| `adb shell am force-stop <package>` | Closes an app completely (used to close Red Ball 4 after a test). | ⚠️ (harmless) |

**Downgrades can be refused** on this TV. Since 0.6.1 the documented undo is "rebuild `main` with a *higher*
versionCode and `install -r` it" (e.g. v2 undo = v1 code rebuilt as versionCode 9).

> `adb uninstall` is **only ever** for `com.rabuaysheh.tvcozyui`. Never a system app (rule 1 in `CLAUDE.md`).

---

## 5. Make Cozy Home the Home app

Phase 8. Full story in `docs/fail-safe-runbook.md`. Disabling deletes nothing: the apps and their data stay, ready to come back.

| Command | What it does | Undo | Changes TV? |
|---|---|---|---|
| `adb shell cmd package set-home-activity com.rabuaysheh.tvcozyui/.MainActivity` | Sets the preferred Home. Argument is `<package>/<activity>`; the leading `.` means "inside that package". On TCL this alone isn't enough: the Home key still opened Google TV. | `adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity` | ⚠️ |
| `adb shell pm disable-user --user 0 com.google.android.apps.tv.launcherx` | Turns Google TV off for the main user. `--user 0` = the TV's only user. | `adb shell pm enable com.google.android.apps.tv.launcherx` | ⚠️ |
| `adb shell pm disable-user --user 0 com.google.android.tungsten.setupwraith` | Turns off Google's Recovery Home, which otherwise grabs Home when Google TV is off. | `adb shell pm enable com.google.android.tungsten.setupwraith` | ⚠️ |
| `adb shell pm enable <package>` | Turns a disabled app back on. **Order: launcherx first, then setupwraith.** | `pm disable-user …` | ⚠️ |

After any of these: press Home straight away (`adb shell input keyevent KEYCODE_HOME`) and check what appears.

---

## 6. Permissions

Each explained in `README.md` § Permissions. Only these two needed ADB; the others are granted at install.

| Command | What it does | Undo | Changes TV? |
|---|---|---|---|
| `adb shell appops set com.rabuaysheh.tvcozyui SYSTEM_ALERT_WINDOW allow` | Lets the prayer card draw over other apps and HDMI. `appops set <pkg> <op> <mode>`; modes: `allow`, `deny`, `ignore`, `default`. | `adb shell appops set com.rabuaysheh.tvcozyui SYSTEM_ALERT_WINDOW default` | ⚠️ |
| ➕ `adb shell appops get com.rabuaysheh.tvcozyui SYSTEM_ALERT_WINDOW` | Reads the current mode. | — | ✅ |
| `adb shell pm grant com.rabuaysheh.tvcozyui android.permission.READ_EXTERNAL_STORAGE` | Read-only storage: the Adhan MP3s and the USB photos. Permission must be in the manifest to be grantable. | `adb shell pm revoke com.rabuaysheh.tvcozyui android.permission.READ_EXTERNAL_STORAGE` | ⚠️ |

---

## 7. Adhan MP3s

`adb push <PC file> <TV path>` copies **to** the TV. Swap the Adhan any time without a rebuild.

| Command | What it does | Undo | Changes TV? |
|---|---|---|---|
| `adb push "docs\adhan\Adhan - Fajar.mp3" /sdcard/CozyHome/adhan_fajr.mp3` | Fajr Adhan. Quotes because the PC name has spaces. Creates the folder if needed. | `adb shell rm /sdcard/CozyHome/adhan_fajr.mp3` | ⚠️ |
| `adb push "docs\adhan\Adhan - Normal.mp3" /sdcard/CozyHome/adhan.mp3` | Adhan for Dhuhr, Asr, Maghrib, Isha (and Fajr too if only this one exists). | `adb shell rm /sdcard/CozyHome/adhan.mp3` | ⚠️ |
| ➕ `adb shell ls -la /sdcard/CozyHome` | Checks both files are there. | — | ✅ |
| `adb shell rm -r /sdcard/CozyHome` | Removes **our** Adhan folder (full undo). `-r` = folder and contents. | push again | ⚠️ |

**Didn't work:** `adb push … /sdcard/Android/data/com.rabuaysheh.tvcozyui/files/` → *Permission denied*.
TCL blocks ADB from app folders, which is why the files live in `/sdcard/CozyHome/` (and why the app needs READ_EXTERNAL_STORAGE).

---

## 8. Open apps, inputs and screens

| Command | What it does | Changes TV? |
|---|---|---|
| `adb shell am start -n com.rabuaysheh.tvcozyui/.MainActivity` | Opens Cozy Home. `-n` = exact component `<pkg>/<activity>`. | ⚠️ (harmless) |
| `adb shell am start -a android.intent.action.MAIN -c android.intent.category.HOME` | Sends the **Home** intent, like the Home key but through the system. Shows which Home really wins. | ⚠️ (harmless) |
| `adb shell monkey -p com.google.android.youtube.tv -c android.intent.category.LEANBACK_LAUNCHER 1` | Launches an app by package without knowing its activity. `-p` = package, `-c` = category, `1` = one event (the launch). Used for YouTube and Hydra. | ⚠️ (harmless) |
| `adb shell am start -a android.intent.action.VIEW -d "https://www.youtube.com/watch?v=<VIDEO_ID>"` | Opens a video in YouTube (we used Big Buck Bunny for the Adhan pause/resume test). `-a` = action, `-d` = data URI. | ⚠️ (harmless) |
| `adb shell am start -a android.intent.action.VIEW -d "content://android.media.tv/passthrough/com.tcl.tvinput%2F.passthroughinput.TvPassThroughService%2FHW1413744384"` | Switches to **HDMI 2 (PS5)**. The input id is URL-encoded (`/` → `%2F`); same URI the PS5 tile builds. | ⚠️ (harmless) |
| `adb shell am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:com.google.android.apps.tv.launcherx` | Opens Google TV's app-info page (to confirm the **Enable** button exists for the remote-only undo). | ✅ (just a screen) |

---

## 9. Remote control from the PC (key events)

`adb shell input keyevent <KEY> [<KEY> …]` presses remote buttons. Several keys in one call run in order.
Key names work with or without the `KEYCODE_` prefix. Pressing keys changes nothing permanent, but **don't press keys
while someone is watching** (a stray OK once flipped a Settings switch, and once changed the accent colour).

| Key | Code | Used for |
|---|---|---|
| `KEYCODE_HOME` | 3 | Home button: the main test after every Phase 8 change |
| `KEYCODE_BACK` | 4 | Back (on Cozy Home it stays put, by design) |
| `KEYCODE_DPAD_UP` / `DOWN` / `LEFT` / `RIGHT` | 19 / 20 / 21 / 22 | Move focus (focus order, safe-area edge checks, speed tests) |
| `KEYCODE_DPAD_CENTER` | 23 | OK |
| `KEYCODE_MENU` | 82 | Opens the tile menu (same as holding OK) |
| `KEYCODE_SETTINGS` | 176 | adb only: opens TV Settings. The remote's real Settings key sends 4077, which needs Google TV and does nothing now |
| `KEYCODE_TV_INPUT` | 178 | TCL quick panel / source menu |
| `KEYCODE_APP_SWITCH` | 187 | Recents |
| `KEYCODE_WAKEUP` | 224 | Wakes the screen without toggling (safe, unlike POWER) |
| `KEYCODE_POWER` | 26 | Standby (Phase 8 standby test). The TV then drops Wi-Fi, so ADB disconnects. |

➕ Hold OK for the tile menu: `adb shell input keyevent --longpress KEYCODE_DPAD_CENTER`.

Many presses for a speed test (PowerShell loop):
```powershell
1..15 | ForEach-Object { adb shell input keyevent KEYCODE_DPAD_RIGHT KEYCODE_DPAD_RIGHT KEYCODE_DPAD_LEFT KEYCODE_DPAD_LEFT }
```

---

## 10. Screenshots

| Command | What it does | Changes TV? |
|---|---|---|
| `adb shell screencap -p /sdcard/cozy_shot.png` | Saves a PNG on the TV (`-p` = PNG). | ⚠️ (temp file) |
| `adb pull /sdcard/cozy_shot.png .` | Copies it to the PC. | ✅ |
| `adb shell rm /sdcard/cozy_shot.png` | Deletes the temp file, so nothing is left on the TV. | ⚠️ (cleanup) |
| `adb exec-out screencap -p > shot.png` | One-step version from the plan. **Don't use it in Windows PowerShell 5.1**: `>` re-encodes the bytes and corrupts the PNG. That's why we always used the three-step version. (`cmd /c "adb exec-out screencap -p > shot.png"` works.) | ✅ |

---

## 11. Speed and memory

Judge on a **release** build, never debug.

| Command | What it does | Changes TV? |
|---|---|---|
| `adb shell dumpsys gfxinfo com.rabuaysheh.tvcozyui reset` | Zeroes the frame counters for our app. Then do the test presses (§9). | ✅ (counters only) |
| `adb shell dumpsys gfxinfo com.rabuaysheh.tvcozyui > tv-logs\v2\gfx-run.txt` | Frame stats since the reset: *Total frames*, *Janky frames (%)*, 50/90/95/99th percentiles. v2 went 95.37% → 2.01% janky. | ✅ |
| `adb shell dumpsys meminfo com.rabuaysheh.tvcozyui` | Our app's memory. Look at *TOTAL PSS*: v1 ~84 MB, v2 82–103 MB in front, ~41–47 MB in the background. | ✅ |
| `adb shell "dumpsys activity activities \| grep mOccludesParent"` | Home-freeze check (0.6.1): `mOccludesParent=true` means Cozy Home is opaque and the app behind is hidden. | ✅ |

---

## 12. Logs

Our log tags: `CozyHome` (app, Hijri check, inputs) and `CozyAlert` (alarms, card, Adhan). We log at Warn level because the TCL
build drops Info lines.

| Command | What it does | Changes TV? |
|---|---|---|
| `adb logcat -d -s CozyHome CozyAlert` | Dumps (`-d`, then exits) only our tags (`-s` = silence everything else). Shows e.g. `Next prayer alert: FAJR at …`. | ✅ |
| ➕ `adb logcat -s CozyAlert` | Same, but live (Ctrl+C to stop). Good while testing an alert. | ✅ |
| ➕ `adb logcat -c` | Clears the log buffer before a test. | ✅ (log only) |

---

## 13. Power and reboot

| Command | What it does | Changes TV? |
|---|---|---|
| `adb reboot` | Restarts the TV. Used to prove the layout (Phase 5) and Home + prayer alarm (Phase 8) survive a restart. Reconnect after boot. | ⚠️ |
| `adb shell input keyevent KEYCODE_POWER` | Standby (see §9). Wake it with the real remote. | ⚠️ |

---

## 14. Things we never do

- `adb uninstall` or `pm uninstall` on **any** system package. Disable with `pm disable-user --user 0` instead.
- Touch input/HDMI, remote/Bluetooth, quick panel, updater, Play Services, network or settings packages (list in `CLAUDE.md`).
- `settings put …`, `pm grant` of anything not in the expected list, `WRITE_SECURE_SETTINGS`, accessibility services.
- Run third-party debloat scripts. Read them, then show each command first.
- Leave Network debugging on.

Every change ever made, with its exact undo: `tv-logs/CHANGELOG.md`.
