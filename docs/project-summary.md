# Cozy Home: what we built (summary)

A from-scratch family launcher for Rasheed's TCL Google TV (Android TV OS 11, 32-bit, ~450 MB free RAM),
written in Kotlin + Jetpack Compose for TV. Built 2026-11-25 → 2026-11-29 (Riyadh time), 12 pull requests,
zero system apps uninstalled, and every TV change logged with its undo in `tv-logs/CHANGELOG.md`.

**Now on the TV:** Cozy Home **0.7.0** (versionCode 8), and it **is the Home screen**.

## What it does
- **Prayer times for Riyadh**, offline, Umm al-Qura, with the Ramadan Isha rule (+30 min). Right-to-left strip,
  next-prayer pill with an Arabic-Indic countdown (`بعد ١ س ٢٠ د`).
- **Prayer alert card** in the top-right corner over any app or HDMI input: **Play Adhan** (Sheikh Ibrahim
  Al-Madani; pauses the show, resumes it only if we paused it) and **Dismiss**. Friday Dhuhr says الجمعة.
- **Family moments:** photos from the USB drive's `CozyPhotos` folder, a new one every 5 minutes, caption from
  the file name, plus a little house card whose sky follows the prayer time.
- **Three app rows** (Watch together, Kids corner, Around the house) you rearrange with the remote,
  an **Inputs** popover, an **All apps** page with a letter strip, and a **Settings** sheet.
- **Glass Day / Glass Night** look: day from sunrise, night from Maghrib (or pinned in Settings), with
  "Preview the day" to watch all six moods in 15 seconds.

## Phase by phase
| PR | Phase | Version | What happened |
|---|---|---|---|
| #1 | 1. Connect and back up | — | Read-only snapshot of the TV into `tv-logs/` (packages, Home, memory, inputs, USB). Nothing changed. |
| #2 | 2. Scaffold | 0.1.0 (1) | Gradle + version catalog, `:prayer` and `:app`, release signing outside the repo, first install. |
| #3 | 3. Prayer engine | — | Umm al-Qura via adhan-java's solar maths, **rounded up** like the official calendar, Ramadan Isha, tests against the whole 2026 calendar. |
| #4 | 4. Home screen UI | 0.2.0 (2) | Hi-fi layout 1:1 (top bar, prayer strip, photo frame, rows), safe area, focus ring. Side-by-side screenshots. |
| #5 | 5. App rows | 0.3.0 (3) | Real apps and inputs, move/remove/add with hold-OK, DataStore layout, Inputs popover, PS5 on HDMI 2. Survived a reboot. |
| #6 | 6. Prayer alert + Adhan | 0.4.0 (4) | Exact alarms, overlay card, foreground service, Adhan from `/sdcard/CozyHome/`, pause/resume logic. Tested over YouTube and HDMI 2. |
| #7 | 7. Family photos | 0.5.0 (5) | USB scan, small RGB_565 decode with EXIF rotation, captions, 5-minute slideshow, media-indexer rescan. |
| #8 | Docs | — | Known issues written down (Kids corner safe line, memory hour). |
| #9 | 8. Make it Home | 0.6.0 (6) | HOME category + `set-home-activity`, then disabled Google TV **and** Google's Recovery Home (plan F2). Fail-safe runbook. Standby + reboot passed. |
| #10 | 10. Finish | 0.6.0 | README (build, install, undo, licences). Phase 9 deferred. |
| #11 | Hotfix | 0.6.1 (7) | Home left the previous app frozen on screen. Fix: `setTranslucent(false)` (`stayOpaque()`) on resume/focus. |
| #12 | v2 | 0.7.0 (8) | Glass day/night, photo + house cards, All apps page, Kids corner fix. Speed tuned from 95% janky frames to ~2%; shadows made centred and very subtle. |

**Skipped:** Phase 9 (optional debloat with CleanYourTV as reference). Nothing from it was run.

## Lessons the TV taught us
- TCL always opens Google TV on Home, whatever Home you pick. Only disabling it (and its Recovery sidekick) works.
- Order matters when undoing: enable Google TV **first**, then Recovery.
- TCL blocks `adb push` into an app's own folder, so the Adhan lives in `/sdcard/CozyHome/`.
- Android 11 hides USB files the media indexer hasn't seen yet: rescan after it finishes.
- Glass drawn with paths = slideshow. Plain rounded shapes = smooth.
- A translucent Home shows a frozen ghost of the last app. Stay opaque.

## Still open
1. Turn **network debugging off** on the TV (port 5555 is unencrypted).
2. Rasheed to check Home from the **PS5 input**.
3. Optional: re-run the memory hour with Cozy Home in front.
4. Phase 9 debloat, whenever you feel brave.

More: `docs/cheat-sheet.md` (every adb command), `docs/code-base-arch.md` (how the code fits together),
`docs/fail-safe-runbook.md` (getting Google TV back).
