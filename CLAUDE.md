# CLAUDE.md — Cozy Home (from-scratch launcher for a TCL Google TV)

## What this is
A cozy family home screen for Rasheed's TCL Google TV, **built from scratch** in Kotlin + Jetpack Compose for TV.
It shows offline Riyadh prayer times (Umm al-Qura), a small corner prayer alert with an optional full Adhan, a family photo frame, and three customizable app rows.
Full context and design spec: `docs/HANDOFF.md`. Build steps: `docs/PLAN.md`.
Design: `docs/design/cozy-home-hifi.html` is the **source of truth** (1920×1080, open it in a browser). `docs/design/Cozy Family TV Launcher lo-fi.html` is the earlier sketch; hi-fi wins where they differ.

## How Rasheed works
- **Plan first, then implement.** Show the plan for each phase and wait for a go-ahead.
- **Always ask when unsure.** Never guess on anything that touches the TV.
- Keep answers short and clear; a bit of humour is welcome.

## Stack
- **Kotlin + Jetpack Compose for TV** (`androidx.tv:tv-material`), standard Compose foundation lists (`LazyRow`/`LazyColumn`).
- Gradle Kotlin DSL with a version catalog (`gradle/libs.versions.toml`); **pin every version**, no `+` or dynamic versions.
- `minSdk 30`, `targetSdk 34`, `compileSdk` latest stable. Must run on **Android TV OS 11 (API 30)** — that's the only device.
- Modules: `:prayer` (pure Kotlin/JVM, no Android) and `:app`.
- Prayer times: adhan-java (or its Kotlin port), method **Umm al-Qura**, city **Riyadh** (24.7136, 46.6753), zone **Asia/Riyadh** set explicitly. Ramadan Isha rule handled by us (see HANDOFF §5).
- Storage: Jetpack DataStore. No database unless asked.
- **Ask before adding any library** beyond: AndroidX core/activity/lifecycle, Compose + Compose for TV, DataStore, Coroutines, adhan, and test libraries. The TV has ~2 GB RAM; keep the APK and memory small.
- Build: JDK 17+ (Android Studio's bundled runtime is fine). Package name: **`com.rabuaysheh.tvcozyui`**.

## Git rules
- Repo: Rasheed's own **private** `tv-home-screen` (no upstream), at `G:\Code\tv-home-screen`. `main` stays buildable.
- One branch/PR per phase; small commits, one feature each.
- Never commit: family photos, keystores, `local.properties`, passwords, tokens.
- Release keystore lives outside the repo and is backed up — losing it means the launcher can't be updated in place.

## Environment
- Build and ADB host: **Windows home-lab PC**. Give commands in **PowerShell** syntax (`.\gradlew.bat …`).
- TV: TCL Google TV, Android TV OS 11, build RP1A.200622.001, IP `[TV_IP]`.
- Connect: `adb connect [TV_IP]:5555`. Turn network debugging off when done (port 5555 is unencrypted).

## TV safety rules (non-negotiable)
1. **Never uninstall** system packages. Use `pm disable-user --user 0 <pkg>` only.
2. **Ask before every command that changes the TV** (install, disable, set-home, appops, `pm grant`, settings, `adb push`). Read-only commands (`pm list`, `dumpsys`, `getprop`, `cmd package resolve-activity`) are fine.
3. **Explain every permission before adding or granting it.** Expected set: `SYSTEM_ALERT_WINDOW` (prayer card over other apps), `RECEIVE_BOOT_COMPLETED` (reschedule alerts), `FOREGROUND_SERVICE` (+ type, while the card/Adhan is up), `QUERY_ALL_PACKAGES` *or* a `<queries>` block (list TV apps — prefer `<queries>`), `READ_EXTERNAL_STORAGE` (read-only, to show photos from the USB drive). Anything else: ask first. No `RECORD_AUDIO`, no accessibility service, no `WRITE_SECURE_SETTINGS`, no write access to storage.
4. **Back up first:** save `pm list packages -f`, `pm list packages -d`, and the current Home activity to `tv-logs/` before any change.
5. **Log everything** in `tv-logs/CHANGELOG.md`: date, command, reason, exact undo command.
6. **Small batches:** at most 5 packages per batch; test the remote, inputs and casting after each.
7. **Never touch:** input/HDMI (`com.tcl.tv`, `com.tcl.tvinput`), remote/Bluetooth (`com.tcl.tcl_bt_rcu_service`, `com.tcl.autopair`, `com.google.android.tv.remote.service`), quick panel (`com.tcl.suspension`), system updater, Google Play Services, network, settings.
8. Disabling the stock launcher (`com.google.android.apps.tv.launcherx`) only with explicit approval, after Cozy Home is installed and tested as Home.
9. Don't run third-party scripts (e.g. CleanYourTV's) — read them and use them as reference only; show any command before running it.
10. Don't type or store passwords, Google account details, or tokens.

## Code conventions
- Everything D-pad navigable, with the hi-fi's focus state (5 px accent ring, scale 1.08, soft shadow). Test focus order with the real remote.
- Match the hi-fi's sizes, colors and copy exactly (HANDOFF §4 lists them); ask before changing any of it.
- Arabic text RTL in its own composables; overall layout LTR (English UI with Arabic touches). Prayer strip runs right-to-left; countdown uses Arabic-Indic digits (`بعد ١ س ٢٠ د`), times use Latin digits.
- Downscale bitmaps to their display size; no blur, video or heavy shadows; clock ticks per minute, not per second.
- Judge performance on a **release** build, not debug.
- Prayer logic lives in `:prayer` with unit tests; UI never calculates times itself.
- Unit-test prayer times for Riyadh against the official Umm al-Qura calendar (incl. Ramadan days).

## Done means
- Builds on Windows (`.\gradlew.bat test assembleRelease`); installs and runs on the TV; Home button opens it.
- Prayer times match Umm al-Qura for Riyadh on 7 checked days (Ramadan Isha rule handled).
- Alert card shows over YouTube and an HDMI input; Play Adhan pauses playback and playback resumes after it; Dismiss works.
- Photos show from the USB drive with captions from file names; unplugging shows the placeholder.
- `tv-logs/CHANGELOG.md` lists every TV change with its undo.
