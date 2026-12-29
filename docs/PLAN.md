# Cozy Home — Plan (built from scratch)

Cozy Home is a new app, written from zero in **Kotlin + Jetpack Compose for TV**, for Rasheed's TCL Google TV (Android TV OS 11, API 30).
No fork, no upstream. Design and behaviour come from `docs/HANDOFF.md`; working rules from `CLAUDE.md`.
Optional debloat reference (Phase 9 only): **CleanYourTV** — https://github.com/Gathin23/cleanyourtv (MIT). We read its lists; we don't run its scripts.

## What we build

| Piece | How | Phase |
|---|---|---|
| Project skeleton | Gradle (Kotlin DSL) + version catalog, `:app` + pure-Kotlin `:prayer` module | 2 |
| Offline prayer times, Umm al-Qura, Riyadh | adhan-java (or adhan Kotlin port) inside `:prayer`, + our Ramadan Isha rule, unit-tested | 3 |
| Cozy look + top bar + prayer strip | Compose for TV, Nunito + Tajawal, tokens from HANDOFF §4 | 4 |
| Three customizable app rows | `LEANBACK_LAUNCHER` query + DataStore | 5 |
| Small corner prayer alert + Adhan | AlarmManager + overlay window + audio focus | 6 |
| Family photo frame | USB drive folder, captions from file names, downscaled crossfade | 7 |
| Home button override | `set-home-activity`, fallback disable stock launcher (ask) | 8 |
| Optional debloat | `pm disable-user`, ≤5 per batch, logged undo | 9 |

Not in scope: Qibla, Quran Radio, screensaver, Hijri display. The Adhan is a freely-licensed recording (CC BY → credited in Settings and the README).

---

## Phase 0 — Set up (Rasheed, ~20 min)

On the Windows home-lab PC:

1. **Tools:** Android Studio (includes SDK and a JDK 17+ runtime), platform-tools (ADB) on `PATH`, Git, Claude Code.
2. **Local repo (done 2026-11-26):** `G:\Code\tv-home-screen` is the repo, branch `main`, first commit = these docs (`CLAUDE.md` at the root, `docs\PLAN.md`, `docs\HANDOFF.md`, `docs\design\`, `tv-logs\`, `.gitignore`).
3. **GitHub:** create an **empty, private** repo named `tv-home-screen` (no README, no .gitignore, no license), then:
   ```powershell
   cd G:\Code\tv-home-screen
   git remote add origin https://github.com/Rasyheh/tv-home-screen.git
   git push -u origin main
   ```
4. **Add it to the Claude project** (Project settings → repositories).
5. **Photos:** on a USB drive, make a folder `CozyPhotos` at the root, copy family photos in, named like `trip-awesome-jordan.jpg` (the name becomes the caption). Plug it into the TV. Photos never go to GitHub.
6. **TV debugging:** Settings → System → About → click **Android TV OS Build** 7 times → Developer options → turn on **USB debugging** (and **Network debugging** if listed). Put the TV's IP in `CLAUDE.md`.
7. **Start Claude Code** in the repo and paste the kickoff prompt (end of this file).

---

## Phases

Each phase: Claude Code shows its plan → Rasheed approves → build → test → commit. One phase per branch/PR is fine; small commits inside it.

### Phase 1 — Connect and back up (read-only)
- `adb connect [TV_IP]:5555`; accept on the TV.
- Save to `tv-logs/`: `getprop` (model, build), `pm list packages -f`, `pm list packages -d`, current Home activity (`cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME`), `dumpsys meminfo` summary, `wm size` / `wm density`.
- List the launchable TV apps (`LEANBACK_LAUNCHER`) so Rasheed can pick starting rows.
- List TV inputs and their labels (`dumpsys tv_input`) — e.g. is HDMI 2 labelled "PS5"?
- USB check: `sm list-volumes`, `ls /storage/` with the photo drive plugged in.
- Create `tv-logs/CHANGELOG.md`.
- ✅ Nothing changed on the TV.

### Phase 2 — Scaffold the project
- Gradle Kotlin DSL, `gradle/libs.versions.toml` with **pinned** versions (latest stable at scaffold time; list them in the PR).
- `minSdk 30`, `targetSdk 34`, `compileSdk` latest stable. Package `com.rabuaysheh.tvcozyui`.
- Modules:
  - `:prayer` — pure Kotlin/JVM library (no Android), so its tests run fast on Windows.
  - `:app` — Compose for TV (`androidx.tv:tv-material`), standard Compose `LazyRow`/`LazyColumn` for rows.
- `app` packages: `home/`, `rows/`, `alert/`, `photos/`, `settings/`, `data/`, `ui/theme/`.
- Theme tokens (colors, Nunito + Tajawal in `res/font/`) wired, even if screens are placeholders.
- Manifest: `LEANBACK_LAUNCHER` + `banner`, `android.software.leanback` / touchscreen `required="false"`. **No** `HOME` category yet (that's Phase 8).
- Release build with R8 + a **dedicated keystore** kept outside the repo and backed up (a launcher signed with a lost key can't be updated in place).
- `.gitignore`: `local.properties`, `*.jks`/`*.keystore`, build output.
- With approval: install the debug build and open it from the apps list.
- ✅ "Hello, family" screen runs on the TV; `.\gradlew.bat test` and `assembleRelease` pass on Windows.

### Phase 3 — Prayer engine (with tests)
- In `:prayer`: `PrayerTimesCalculator(date, coords, zone)` → five times, next prayer, countdown.
- adhan-java, `CalculationMethod.UMM_AL_QURA`, Riyadh 24.7136 N, 46.6753 E, zone **Asia/Riyadh** set explicitly (don't trust the TV's zone setting).
- **Ramadan rule:** adhan's Umm al-Qura uses Isha = Maghrib + 90 min and does **not** switch for Ramadan by itself (confirm in the library source and note it in the PR). Apply Isha = Maghrib + 120 min when the Hijri month is Ramadan, using `java.time.chrono.HijrahDate` (its calendar is Umm al-Qura based).
- Unit tests: 7 days checked against the official Umm al-Qura calendar for Riyadh, **including at least 2 Ramadan days**, ±1 min tolerance. Also: next-prayer rollover after Isha → tomorrow's Fajr; midnight boundary.
- ✅ `:prayer` tests pass; Rasheed spot-checks the table in the PR.

### Phase 4 — Home screen UI
- Match `docs/design/cozy-home-hifi.html` (sizes and tokens in HANDOFF §4), 1920×1080, safe area 54/96/48:
  - Top bar: Arabic + English greeting by time of day; right-to-left prayer strip with past prayers dimmed and the next-prayer pill with its countdown (`بعد ١ س ٢٠ د`); 12-hour clock; round **Inputs** and **Settings** buttons.
  - Photo frame with the night-scene placeholder and caption, then the three rows (big / pill / small tiles, each ending with "+") with sample tiles.
- Focus: 5 px accent ring, scale 1.08, soft shadow; D-pad paths as in the hi-fi (HANDOFF §4).
- Toast component and the panel/scrim component (used by Phases 5 and 6).
- Side-by-side check: screenshot from the TV (`adb exec-out screencap -p`) next to the hi-fi in a browser.
- Recalculate prayers at midnight and on resume; clock ticks once a minute (not per second).
- Performance: test on a **release** build (Compose debug builds are much slower); no blur, video or heavy shadows.
- ✅ Matches the hi-fi on the TV; remote focus clear everywhere.

### Phase 5 — Three customizable app rows
- Rows: Watch together / Kids corner / Around the house, each ending with a "+" tile.
- Apps from `queryIntentActivities` on `CATEGORY_LEANBACK_LAUNCHER`, with a `<queries>` block for Android 11 package visibility.
- Tile: app banner if present, else tinted tile (HANDOFF palette) with the app name.
- Hold OK (~0.6 s) or Menu key → tile menu as in the hi-fi: Move left / Move right / Move to <each other row> / Remove from home, with toasts. "+" → "Add to this row" picker (only apps not on Home).
- Layout saved with Jetpack DataStore; starting layout from Rasheed's list (open question 1): **Watch together** = Haydra (IPTV app), YouTube, Shahid, PS5 (HDMI 2); Kids corner and Around the house start empty (just "+"). Apps that get uninstalled disappear quietly; missing starting apps are skipped.
- **Inputs screen** as in `docs/design/cozy-home-settings-inputs.html`: right-side panel listing inputs from `TvInputManager` with their custom labels ("HDMI 2 · PS5"), connected/not-connected state, OK switches input. HDMI tiles (e.g. PS5) launch the same way. Verify passthrough launch on the TCL build; fallback to TCL's own input picker if it doesn't work (ask).
- ✅ Layout survives a reboot; everything done with the remote.

### Phase 6 — Prayer alert + Adhan
- `AlarmManager.setExactAndAllowWhileIdle` for the next enabled prayer (no extra permission on API 30). Reschedule after each alarm, on `BOOT_COMPLETED`, `SCREEN_ON`, time/zone change, and app start.
- Alarm → small service shows the **corner card** as a `TYPE_APPLICATION_OVERLAY` window (needs `SYSTEM_ALERT_WINDOW`, granted once via ADB with approval). Card is a `ComposeView` with its own lifecycle/saved-state owner (overlay windows don't get one for free).
- Card exactly as the hi-fi: 660 px, top-right; Arabic title, English subtitle, **Play Adhan** + **Dismiss**; live "Hides by itself in N s" countdown with shrinking bar; Back = Dismiss. Returns focus to the app underneath. Not shown when the screen is off.
- Adhan-playing state: "Adhan playing" with equalizer bars, timer stops, footer "Your show is paused · Dismiss stops the Adhan", focus jumps to Dismiss.
- **Play Adhan:** transient audio focus → `KEYCODE_MEDIA_PAUSE` backup via `AudioManager.dispatchMediaKeyEvent` → play the **full** Adhan: `adhan_fajr.mp3` for Fajr, `adhan.mp3` for the other four (one file used for all if only one exists). It plays to the end unless Dismissed. **After it ends (or on Dismiss): resume** — abandon audio focus (most players resume by themselves) and, only if *we* sent the pause key, send `KEYCODE_MEDIA_PLAY`. Never send Play if the show was already paused before the alert. Button hidden if the file is missing.
- Footer while playing: "Your show is paused · it resumes after the Adhan" (replaces the hi-fi's "Dismiss stops the Adhan").
- **Settings screen** as in `docs/design/cozy-home-settings-inputs.html`: accent colour, alerts on/off per prayer, Adhan button on/off, photos status, **Test alert**, System settings link, credits/version.
- ✅ Tested over YouTube, Netflix/Shahid and an HDMI input; apps that don't pause are listed in the PR.

### Phase 7 — Family photos (from a USB drive)
- Photos live on a **USB drive plugged into the TV**, in one folder at the drive's root named **`CozyPhotos`**. Rasheed fills it on his PC; no `adb push` needed.
- Finding the drive: `StorageManager.storageVolumes` → removable, mounted volumes → `<volume>/CozyPhotos/`. Listen for media mounted/unmounted/eject to rescan when the drive comes and goes.
- Permission: `READ_EXTERNAL_STORAGE` (runtime). On Android 11 it lets us read **image files** on the USB volume by path or via `MediaStore`. Grant once with approval (`pm grant <pkg> android.permission.READ_EXTERNAL_STORAGE`) or via the system prompt with the remote. Read-only: the app never writes to the drive.
- Phase 1 checks first (read-only): `sm list-volumes`, `ls /storage/`, and whether TCL's media scanner indexes the drive. If direct reading is blocked, fallback is the system folder picker (`ACTION_OPEN_DOCUMENT_TREE`) — ask before switching.
- Formats: JPG/JPEG/PNG/WebP (HEIC only if the TV decodes it — test). Apply EXIF rotation. Skip hidden files (`._*`, `.DS_Store`, `Thumbs.db`).
- **Caption from the file name:** `trip-awesome-jordan.jpeg` → **"Trip Awesome Jordan"**: drop the extension, turn `-` and `_` into spaces, collapse repeats, trim, **capitalize every word**. Arabic names work too (shown RTL). Camera-style names (`IMG_2034`, `DSC0012`, `PXL_2025…`, digits only) get no title, just the FAMILY MOMENTS kicker. Pure function in its own file with unit tests.
- **Plain slideshow carousel** (no zoom/Ken Burns): one photo at a time, soft 1 s crossfade to the next every **5 min** (decided 2026-11-28), page dots (one per photo, max 5). Order shuffled once per day; the photo is picked from the 5-minute slot so restarts don't reset it. Subtitle = the photo's EXIF date ("14 March 2025"), none if missing. **Photo box (decided 2026-11-28):** each photo whole, resized to fit (never cropped), in a 604×340 (16:9) box with 20 px corners, centred between the caption (max 576 px wide) and the dots, frame x 798–1402; the night scene stays behind it. Decode at the photo's size in the box; only current + next bitmap in memory. Android 11 hides files the media indexer hasn't seen yet, so rescan after MEDIA_SCANNER_FINISHED, 4 s after a mount, and every slot.
- No drive / empty folder → the hi-fi's night-scene placeholder, with subtitle "Plug in the photos USB" or "Add photos to CozyPhotos".
- ✅ Slideshow runs for an hour from USB with stable memory (`dumpsys meminfo` before/after); unplug → placeholder, re-plug → photos return without restarting.

### Phase 8 — Make it Home
- Add `HOME` + `DEFAULT` categories to the main activity; Back on the home screen does nothing.
- With approval: `adb shell cmd package set-home-activity <pkg>/.MainActivity`; test Home button, wake from standby, reboot.
- If Google TV still takes over: **ask**, then `pm disable-user --user 0 com.google.android.apps.tv.launcherx`; test casting, inputs, settings, account screens. Log undo: `adb shell pm enable com.google.android.apps.tv.launcherx`.
- ✅ Home always lands on Cozy Home; undo logged.

### Phase 9 — Optional debloat (CleanYourTV as reference) — ⏸️ skipped for now (deferred 2026-11-28)
- **Status:** Rasheed decided on 2026-11-28 to skip this phase for now and go straight to Phase 10 and then v2. Nothing was disabled for debloat; the only disabled packages are the two from Phase 8. Pick it up later if wanted, with the rules below.
- Read CleanYourTV's package lists; match them against the Phase 1 package list. Don't run its scripts.
- Propose batches (≤5) with what each package does, risk and undo; Rasheed approves each batch.
- ✅ Approved packages disabled, everything logged, TV fully working.

### Phase 10 — Finish — ✅ done 2026-11-28
- README: what Cozy Home is, how to build/install, how to undo everything (from `tv-logs/CHANGELOG.md`), font licenses (OFL), CleanYourTV credit if used. → `README.md` (no CleanYourTV credit: Phase 9 skipped).
- Turn off network debugging on the TV. → **Deferred until v2 is done**, because v2 needs ADB. Switch it off then (port 5555 is unencrypted).

---

## 0.8.0 — the v2 handoff (photo background, auto Adhan) — started 2026-12-03

Spec: `docs/V2-HANDOFF.md`; designs: https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83. Builds on 0.7.0.
One PR per step; each step's plan is approved by Rasheed before building.

**Decided with Rasheed (2026-12-03):** name 0.8.0 (versionCode 9). Keep the **full** Al-Madani files
(`adhan_fajr.mp3` for Fajr, `adhan.mp3` for the rest; no "short" Adhan). The per-prayer "Play Adhan automatically"
switch replaces "Show Play Adhan"; Test alert follows it. While the Adhan plays the card counts down the Adhan's own
length and closes when it ends (Dismiss stops it early). Glass Day/Night and its setting stay as in 0.7.0, but day
colours get softer (mock options in V2-3). No shadows. From sunrise to Dhuhr the hero stays on Fajr. Photo interval is
a setting: 3 / **5** (default) / 10 / 30 min. Photos stay full colour (ARGB_8888).

- **V2-1 — Adhan plays by itself.** `AdhanPlan` + `AdhanCountdown` in `:prayer` (tested); `autoAdhan` in Settings
  (chips row, left/right + OK); card opens "Adhan playing", focus on Dismiss, footer "Adhan ends in m:ss".
  ✅ when: Test alert over YouTube and HDMI plays the Adhan by itself, the show resumes after it, Dismiss stops it,
  a switched-off prayer shows Play Adhan.
- **V2-2 — Photos:** full-screen decode, landscape top-third crop, portrait blur fill, pre-blurred copy, EXIF/file date.
- **V2-3 — Home layout (0.8.1, versionCode 10, with V2-2):** the photo fills the screen (1 s crossfade, at most
  2 photos held; glowing backdrop when there's none) under the Main board's dark fades. Top bar: greeting, clock,
  All apps (kept), Inputs, Settings; the one-line prayer strip and the 0.7 house card are gone. Prayer row 300 px,
  right to left: the current prayer is the 600 px hero (Now · الآن, name, time, method line, accent ring), earlier
  ones 55%, the next one tagged "Next" with the countdown ("in 42 min" / "in 1 h 20" + `بعد ١ س ٢٠ د`); Fajr stays
  the hero until Dhuhr, Isha after midnight. `PrayerRow` in `:prayer` (tested). Glass = tint over the photo's
  pre-blurred 240×135 copy (a bitmap shader on a rounded rect, no live blur, no paths, no shadows). Day look
  "Light smoke" (DayLooks D), night the hi-fi's dark glass; accents amber / coral / sage / sky in both. Photo label
  bottom-right: icon · Family moments · date · dots. The alert card keeps 0.7's colours.
  ✅ when: on the TV the photo shows behind everything, the hero moves through the day, the Next card counts
  down, focus order and the safe area are unchanged, and an hour of use shows no memory growth or jank (V2-6).
- **V2-4 — Photo mode** after the idle time.
- **V2-5 — Settings:** photo mode time, clock on/off, photo interval, date on/off.
- **V2-6 — Release test on the TV:** an hour of memory + jank, then turn network debugging off.

---

## 0.9.0 — the original 0.7 layout back, with the 0.8 features — 2026-12-04

Mock (source of truth): https://claude.ai/artifact/MBvbstbYPRgxdgXZeJtEcZ, board **Option B** (approved by Rasheed).
versionCode 13. Branch `v09-original-layout`. Not on the TV yet: installing needs Rasheed's separate written OK.

**Kept from 0.8:** auto Adhan per prayer (V2-1); the photo pipeline (sampled decode, EXIF upright, pre-blurred
240×135 copy, EXIF/file date); photo interval 3 / 5 / 10 / 30 min; Tajawal font padding (`arabicSafe`); 0.8 colours
(Light smoke day, dark glass night, accents amber / coral / sage / sky).

**What changed (one commit each):**
1. **0.7 layout back.** Frame row under the top bar: photo card 1133 + prayer box 567, gap 28, 340 tall (36 px
   below the bar, 40 above Watch together, as in the mock). No house card, no one-line prayer strip, no 0.8 hero
   prayer row, no bottom-right photo label. Top bar: greeting left (Arabic + English); right: clock 64 px
   (tabular) with both dates on one line under it, `٢٤ جمادى الآخرة ١٤٤٨ · Fri 4 Dec 2026`, then All apps, Inputs,
   Settings. Centre empty. `DateLine` (pure, tested): Hijri from `java.time.chrono.HijrahChronology` (Umm al-Qura,
   built in), Arabic month names + Arabic-Indic digits; Gregorian in English; Riyadh date, so it changes at Riyadh
   midnight (the clock still ticks per minute).
2. **Prayer box (Option B).** Glass card, padding 16, gap 14. Left: 220 px accent card (accent 20% + 2 px inner
   ring, no shadow), all centred, 1/3 current (`NOW · الآن`, name 28, time 22) : 2/3 next (`NEXT · التالية`, name 48,
   time 34, countdown `بعد ٢١ د` 24 in the accent). Right: 5 rows of 52 px, Fajr top → Isha bottom, time left
   (Latin, tabular), Arabic name right; current = thin accent outline, next = light fill, earlier 55%.
   `PrayerRow.box` / `PrayerBox` in `:prayer` (tested); hero rule unchanged (Fajr until Dhuhr, Isha after midnight).
3. **Photo card + background.** The photo is whole (never cropped), 5 px inside the card (top/left/bottom), corner
   radius 23, no border; caption FAMILY MOMENTS / title from the file name / date, and the dots, as in 0.7.
   Behind everything: the photo's pre-blurred copy stretched over the screen under a 45% dark scrim, 1 s crossfade
   with the slideshow; the glowing look backdrop when there's no photo. The 1920×1080 screen bitmap is gone
   (decode is now ~1 MB per photo); at most 2 photos in memory; no live blur, no shadows.
4. **Focus + safe area.** Every app-row tile (first, middle, last, "+") grows from its centre; Rasheed accepts a
   focused first/last tile crossing the 96 px line. Top-bar round buttons unchanged. Known issue 1 fixed: rows
   scroll in whole tile steps, so Kids corner never leaves a pill half past the left safe line.
5. Version 0.9.0 (code 13) and this section.

**Next: 0.9.1** = photo mode + its settings (below).

---

## 0.9.1 — photo mode, its settings, and aligned prayer chips — 2026-12-04

Approved by Rasheed (2026-12-04 10:57 Riyadh). versionCode 14, branch `v091-photo-mode` (from `v09-original-layout`).
Board: https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83#artboard-PhotoMode, in the 0.9 colours. Rasheed installs it himself.

1. **Settings chips.** "Prayer alerts" is one row of five chips like "Play Adhan automatically" (left/right picks,
   OK switches, accent = on). Every chip in both rows is the same size (equal share of the row, 76 px tall,
   10 px apart) and shows the Arabic name over today's time, centred, so the two rows line up chip over chip.
   An Adhan chip is dimmed when that prayer's alert is off. The five separate alert rows are gone.
2. **Settings.** Photo mode after Off / 1 / 2 / 5 / 10 / 30 min (**default 5**, Rasheed); Show clock and next
   prayer (on); Show photo date (on; also hides the date on the home photo card). `PhotoMode` (pure, tested).
3. **Photo mode.** After the wait with no remote press, nothing open over Home and a USB photo to show, the home
   screen fades out (1 s) and the photo fills the screen sharp: landscape cropped from the top third, portrait
   whole over a blurred, darker fill. Bottom-left glass card: clock, next prayer + countdown. Bottom-right label:
   caption from the file name, date, dots. Top: "Press any button to go back home", fades after ~4 s. Any key
   (volume aside) brings Home back and does nothing else; the Home button too. The slideshow keeps going; the
   alert card still shows over it; pulling the USB drive ends it. The 1920×1080 photo (~8 MB) is decoded only
   while photo mode shows; at most two during the crossfade.
4. Version 0.9.1 (code 14) and this section. Also: a CHANGELOG row for Rasheed's own 0.9.0 install.

✅ when (on the TV): chips line up; photo mode starts after the chosen time, wakes on any key without opening
anything, the alert card shows over it, and memory drops back after leaving it.

---

## 0.9.2 — test notes from 0.9.1, and themes — 2026-12-05

Approved by Rasheed (2026-12-05 10:18 Riyadh, "go"). versionCode 15. Themes mock:
https://claude.ai/artifact/6b3MMV1WU8YVejBr6o49eG. Rasheed builds, installs and opens the PR himself.

1. **Photo mode never crops.** Any photo that isn't 16:9 (within 1%) shows whole, centred, as big as fits, over a
   blurred, darker copy of itself (4:3 and square: fill at the sides; panorama: above and below). Test photos in
   six shapes (red frame + yellow corners) were made for the TV check.
2. **TV screen saver vs photo mode.** While Cozy Home is in front and photo mode is on, the window keeps the
   screen on (no permission, no TV setting) through the wait plus **Photo mode for** 1 h (default, Rasheed) /
   2 h / 4 h / Always; then it lets go, so the TV's own screen saver and sleep timer work again.
3. **Themes.** Settings → **Theme** replaces Accent colour: Earthy brown (unchanged), Sky blue, Forest green,
   Family pink, Petra rose, Amman olive (Rasheed picked both Jordan themes). Each has day and night colours and one
   ring colour; the photo shade and no-photo glows follow it. Same layout and sizes, no shadows.
4. **Prayer card follows the theme** (its night look, prayer colour as accent); 0.7's purple/gold card is gone.
5. Test alert and Preview the day **stay until the final release** (Rasheed).
6. Open: alert not shown over HDMI 2 (PS5) on 2026-12-05 although it was on 2026-11-28; waiting for
   `logcat -d | grep CozyAlert` and `dumpsys window windows` from a prayer time with the PS5 on.

✅ when (on the TV): the six test photos show all four corners; no TV screen saver during photo mode's first hour;
each theme looks like the mock by day and night; the prayer card uses the theme.

---

## Decided (2026-11-25)
- Hi-fi design is the source of truth; lo-fi is history.
- Package name: **`com.rabuaysheh.tvcozyui`**.
- After the Adhan: **resume** playback.
- Photos: from a **USB drive** on the TV, folder `CozyPhotos`; caption from the file name in Title Case; **plain slideshow, no zoom**.
- Starting apps: Watch together = Haydra (IPTV), YouTube, Shahid, PS5 (HDMI 2).
- Adhan: **Makkah or Madinah** recording.
- Repo: **private**, `G:\Code\tv-home-screen` (local git repo created 2026-11-26), GitHub name `tv-home-screen`.
- Settings and Inputs screens: **mocked first** in the hi-fi style → `docs/design/cozy-home-settings-inputs.html`.

## Known issues (fix later)
1. ~~**Kids corner crosses the left safe line when scrolled**~~ → fixed in 0.9.0 (needs a check with the real remote): rows scroll in whole tile steps (`alignedScroll`), so a scrolled row's first visible tile starts exactly on the 96 px line; Kids corner gets a little room after its "+" so even its furthest scroll is a whole step; the clip at the line stays as a safety net. (found 2026-11-28, Phase 7 testing). After the row scrolls (focus moved right past the first tiles), the first visible pill (e.g. Hungry Shark) starts at about x = 58 px, ~40 px left of the 96 px safe line. Comes from the Phase 5 row scrolling (`AppRow` / `RowShrink`), not the photos. Fix: keep scrolled rows clipped/aligned to the safe line, then re-check with the real remote.
2. **Memory hour with Cozy Home in front not done yet.** Phase 7 run: 94–98 MB PSS in front, 41–47 MB flat in the background (TV was on the IPTV app for most of the hour). Re-run a full hour in front when the TV is free.

## Open questions
1. ~~Adhan audio~~ → decided: Sheikh Ibrahim Al-Madani (رحمه الله), Masjid al-Haram, official "شؤون الأئمة والمؤذنين" channel. `adhan_fajr.mp3` = first Fajr adhan, 1 Rajab 1446 (youtube.com/watch?v=cv8qarn65og); `adhan.mp3` = Asr adhan, 4 Ramadan 1446 (youtube.com/watch?v=HEUk-Zgw7QE). Rasheed saves both MP3s himself (personal use, never committed). Button reads **"Play Adhan"**; plays in full unless Dismissed.
2. ~~Photo change interval~~ → decided: every 5 minutes; captions keep each word's rest as typed (`trip-to-USA` → "Trip To USA"); subtitle is the EXIF date.
3. **Kids profile:** wanted or not?
4. TV **IP address**, and is network debugging already on?
5. Should `tv-logs/` be committed (private repo, so proposed yes) or kept local only?
6. Optional: run unit tests on GitHub Actions for each PR?

---

## 0.9.3 — PS5 logo on the PS5 tile — 2026-12-28

- The PS5 (HDMI 2) tile in Watch together now shows a banner like the apps: black PS5 wordmark on white (Rasheed picked option D from the mock).
- Applies to any input named PS5 / PS 5 / PlayStation (5); same on every theme, day and night. Pill and small tiles and the Inputs panel keep the game pad.
- Logo path: Simple Icons "playstation5" (CC0), drawn as a vector, no image file. versionCode 16.
- 2026-12-29 fixes: the dark wedge on the 5 came from a relative "m" after "z" (Android draws it from the last point, not the subpath start). Every subpath now starts with an absolute M.
- 2026-12-29 (pick E): blue PlayStation symbol (#0070D1, 60×50) left of the wordmark (150×33), 14 px gap. Symbol path made absolute-M too. Ships with the calendar line (0.10.3).

---

## Kickoff prompt for Claude Code

```
Read CLAUDE.md, docs/HANDOFF.md and docs/PLAN.md, and open docs/design/cozy-home-hifi.html
(the design source of truth).
This is an empty repo for "Cozy Home", a launcher we're building from scratch in Kotlin +
Jetpack Compose for TV, for my TCL Google TV (Android TV OS 11). Follow the TV safety rules
in CLAUDE.md strictly.
Start with Phase 1 only: show me the read-only ADB commands first and wait for my OK.
Then show me your plan for Phase 2 (scaffold). Do not create the project, install anything
or change anything on the TV until I approve.
```
