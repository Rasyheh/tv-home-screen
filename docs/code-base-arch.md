# Cozy Home: code base and architecture

How the code fits together, as of **0.7.0 (versionCode 8)**, `main` at `51b4bff`.
Spec and copy live in `docs/HANDOFF.md`; the design source of truth is `docs/design/cozy-home-hifi.html`
(plus the v2 mocks in `docs/design/`). This file is the map, not the territory: when in doubt, the code's KDoc wins.

---

## 1. The big picture

```mermaid
flowchart LR
    subgraph prayer[":prayer (pure Kotlin/JVM)"]
        PTC[PrayerTimesCalculator]
        PA[PrayerAlerts / AlertText / AdhanFiles]
        DL[DayLook]
        CD[Countdown]
    end
    subgraph app[":app (Android, Compose for TV)"]
        MA[MainActivity] --> HS[HomeScreen]
        HS --> TB[TopBar + prayer strip]
        HS --> PF[PhotoFrame]
        HS --> ROWS[HomeRows / AllAppsPage]
        HS --> SET[SettingsSheet / InputsPanel]
        AS[AlertScheduler] --> AR[AlarmReceiver] --> SVC[AlertService] --> OV[AlertOverlay + PrayerCard]
        SVC --> AP[AdhanPlayer]
        DS[(DataStore: settings, home_layout)]
    end
    TB --> PTC
    AS --> PA
    HS --> DL
    HS <--> DS
    AS --> DS
    USB[(USB: CozyPhotos)] --> PF
    SD[(/sdcard/CozyHome/*.mp3)] --> AP
```

Two modules, one rule: **the UI never calculates prayer times.** `:prayer` does the maths and is unit-tested on
the JVM (fast on Windows); `:app` only asks it and draws the answers.

| Module | Kind | Depends on | Why separate |
|---|---|---|---|
| `:prayer` | Kotlin/JVM library, no Android | adhan-java | Tests run in seconds without an emulator; the maths can't accidentally touch UI. |
| `:app` | Android application | `:prayer`, AndroidX, Compose, TV Material, DataStore | The launcher itself. |

---

## 2. Repo layout

```
tv-home-screen/
├── app/                      the launcher (package com.rabuaysheh.tvcozyui)
│   ├── src/main/java/com/rabuaysheh/tvcozyui/
│   │   ├── MainActivity.kt   entry point, Home intent, stayOpaque()
│   │   ├── home/             the home screen: top bar, rows, photo frame, All apps, Inputs, clocks
│   │   ├── alert/            prayer alarm → overlay card → Adhan
│   │   ├── photos/           USB scan, decode, captions, slideshow maths
│   │   ├── rows/             layout model, app/input catalog, tile images
│   │   ├── settings/         the Settings sheet
│   │   ├── data/             DataStore stores (settings, layout)
│   │   └── ui/theme, ui/components   colours, type, sizes, focus, glass, panels, toasts
│   ├── src/main/res/         fonts (Nunito, Tajawal), launcher icon + TV banner, theme
│   └── src/test/             JVM unit tests for the pure parts of :app
├── prayer/                   Umm al-Qura engine + tests (and the official 2026 calendar CSV)
├── docs/                     HANDOFF, PLAN, SIGNING, runbook, design mocks, licences, this file
├── tv-logs/                  TV snapshots, CHANGELOG of every TV change, speed runs (v2/)
└── gradle/libs.versions.toml every dependency version, pinned
```

---

## 3. `:prayer`: the prayer engine

`prayer/src/main/kotlin/com/rabuaysheh/tvcozyui/prayer/`

| File | What it holds |
|---|---|
| `PrayerTimesCalculator.kt` | `Riyadh` (24.7136, 46.6753, `Asia/Riyadh` set explicitly; the TV's zone is never trusted) and `PrayerTimesCalculator`: `timesFor(date)`, `nextPrayer(now)`, `isRamadan(date)`. |
| `Prayer.kt` | `Prayer` enum (Arabic + English names), `PrayerTime`, `DayPrayers` (five times + sunrise), `NextPrayer`. |
| `PrayerAlerts.kt` | `PrayerAlerts.nextAlert()` (first *enabled* prayer after now, up to a week ahead), `latest()` (for the test alert), `isTooLate()` (10-minute limit: no catch-up alerts after standby). `AlertText` builds the card's two lines (Friday Dhuhr → الجمعة / Jumu'ah). `AdhanFiles.pick()` chooses `adhan_fajr.mp3` or `adhan.mp3` (one file → used for all; none → no button). |
| `Countdown.kt` | `بعد ١ س ٢٠ د` with Arabic-Indic digits, rounded **up** to the minute so it never says 0 early. |
| `DayLook.kt` | v2: `HouseMood` (six moods, Morning starts at sunrise), `Look` (DAY/NIGHT), `LookSetting` (AUTO/ALWAYS_DAY/ALWAYS_NIGHT). `moodAt()`, `lookAt()` (night from Maghrib to sunrise), `tag()`. |

**Two deliberate differences from adhan-java's own `PrayerTimes`:**
1. **Round up, not to nearest.** We take adhan's raw `SolarTime` values and `ceil` each to the minute, like the
   official calendar. Rounding to nearest made about half the days a minute early. Checked against all 365 days of 2026
   (`FullYearTest`): every prayer within 1 minute.
2. **Ramadan Isha.** Umm al-Qura uses Maghrib + 90 min, **+120 in Ramadan**. adhan's method is fixed at 90, so we add 30 when
   `HijrahDate` (the JDK's Umm al-Qura calendar) says month 9. `MainActivity.logHijriCheck()` logs that the TV's `HijrahDate`
   agrees with the JVM's.

Fajr 18.5°, Asr single shadow, Isha interval 90: all from adhan's `UMM_AL_QURA` parameters.

---

## 4. `:app`, package by package

### 4.1 `MainActivity.kt`: the front door
- `ComponentActivity`, `launchMode="singleTask"`, landscape. Manifest gives it **two** intent filters: `LEANBACK_LAUNCHER`
  (shows as an app) and `HOME` + `DEFAULT` (can be the Home app).
- `onCreate`: reads `SettingsStore` and waits for the first value (a few ms), showing a plain night background meanwhile
  so the accent doesn't flash. Then `CozyTheme(look, accent) { HomeScreen(...) }`.
- `onNewIntent`: a Home press that reaches the running Cozy Home bumps `homePresses`; `HomeScreen` uses it to close any
  open panel and put focus back on the first tile.
- `onResume`: `stayOpaque()` and `AlertScheduler.reschedule()` (opening Home is a good moment to make sure the next alarm is set).
- **`stayOpaque()`** → `setTranslucent(false)`, also called from `onWindowFocusChanged(true)`. **The 0.6.1 home-freeze fix: keep it.**
  Something on this TCL build flags Cozy Home as translucent at runtime. Android 11 always layers Home under other apps, so a
  translucent Home left the paused app (YouTube, Hydra) drawn on top, frozen. Opaque = the system hides what's behind.

### 4.2 `home/`: the home screen
| File | Role |
|---|---|
| `HomeScreen.kt` | The whole screen on the hi-fi's 1920×1080 grid. Owns the layout state (edits show at once, saves in the background), the catalog, toasts, which panel is open, Back handling (Back on Home does nothing: there's nowhere to go), the Home-press reset, `PackageChanges` (reloads when apps are installed/removed), tile image prefetch, and "Preview the day". |
| `TopBar.kt` | 96 px bar: greeting, prayer strip (right to left, الفجر on the right, next-prayer pill overflowing the bar), clock, and the round **All apps / Inputs / Settings** buttons (Settings sits on the right safe line, so it grows leftwards). |
| `HomeFormat.kt` | Pure, tested: greeting (before 12:00 = morning), 12-hour clock with Latin digits, `PrayerStrip` slots (PAST / NEXT / UPCOMING). |
| `HomeRows.kt` | `AppRow` (a `LazyRow` per row + "+" tile), `AppTile`, `TileStyle` (big / pill / small), `RowFocus` (per-tile `FocusRequester`s + positions, so Down picks the nearest tile), `rowShrink()` (shrink evenly to fit, else scroll), `bleedHorizontally` (lets focus rings draw past the row's edge), and the v2 Kids corner fix (scrolled rows clipped at the safe line). |
| `AllAppsPage.kt` | v2: every TV app as a big tile, 5 per row (1612 px centred in the 1728 safe width), a letter strip that jumps to the first app with that letter (`letterOf`, `allAppsOrder`: A–Z then `#`). OK opens; hold OK adds to a row. Its banner cache lives only while the page is open. |
| `InputsPanel.kt` | The Inputs popover: Home ("On now"), each HDMI/AV input and Live TV. OK switches; hold OK adds the input to Around the house. |
| `PhotoFrame.kt` | v2 "Family moments": photo card (1133 px) + house card (567 px). Photo whole, never cropped, ≤ 760 px wide, caption 40 px after it, page dots. House card: vector scene per `HouseMood`, drawn once into an offscreen layer, 1 s crossfade on mood change. Neither card is focusable. |
| `RiyadhClock.kt` | `rememberRiyadhNow()`: "now" in Riyadh, ticks **once a minute** (just after the boundary), refreshes on resume, stops while hidden. |
| `LookClock.kt` | `DayPreview` + `rememberLookNow()`: the time the look and house follow (a pretend time during "Preview the day", else real). Strip, clock and alerts always use real time. |

### 4.3 `rows/`: what's on Home
| File | Role |
|---|---|
| `HomeLayout.kt` | `RowId` (WATCH, KIDS, HOUSE), `TileKey` (`app:<package>` or `input:<TV input id>`), `HomeLayout` (ordered keys per row + custom names; `moveLeft/Right`, `moveTo`, `remove`, `add`; uninstalled apps stay in the list but are hidden, and moves skip them). `STARTING` = Hydra, YouTube, Shahid, PS5 (HDMI 2 = `…/HW1413744384`, named "PS5"). `LayoutCodec` turns it into plain strings for DataStore. |
| `Catalog.kt` | Reads the TV: apps from `queryIntentActivities(LEANBACK_LAUNCHER)` (visible thanks to the manifest's `<queries>` block, no `QUERY_ALL_PACKAGES`), inputs from `TvInputManager` (passthrough + the real tuner as "Live TV"; app-made inputs dropped). `open()` launches an app or builds a `TvContract` passthrough/channel URI for an input. `banner()` / `icon()` render at tile size. |
| `TileImages.kt` | In-memory cache of banners (320×180 ≈ 230 KB) and icons (64×64 ≈ 16 KB), cleared when apps change. |
| `Monogram.kt` | The badge letter for apps without an icon. |

### 4.4 `alert/`: prayer alarm → card → Adhan
```
AlertScheduler.schedule()            exactly one exact alarm: the next enabled prayer
   └─ AlarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP)
        └─ AlarmReceiver (not exported)
             ├─ reschedules the next one first
             └─ if screen on + may draw overlays + not >10 min late
                  └─ AlertService (foreground, type mediaPlayback, lives only while the card is up)
                       ├─ AlertOverlay: TYPE_APPLICATION_OVERLAY window hosting a ComposeView
                       │    └─ PrayerCard: Arabic title, English line, Play Adhan, Dismiss, 30 s timer bar
                       └─ AdhanPlayer (on Play Adhan)
RescheduleReceiver: BOOT_COMPLETED, TIME_SET, TIMEZONE_CHANGED, MY_PACKAGE_REPLACED → reschedule
```
| File | Notes |
|---|---|
| `AlertScheduler.kt` | Called after each alert, on boot/clock/zone change/update, on every Home resume and on any Settings change. `scheduleTest()` = the real path, 10 s from now. Android 11 needs no exact-alarm permission. |
| `AlertReceivers.kt` | `AlarmReceiver` and `RescheduleReceiver`, both using `goAsync()` + a coroutine so DataStore reads stay off the main thread. |
| `AlertService.kt` | Starts foreground at once, reads settings, finds the Adhan in `/sdcard/CozyHome/`, shows the card in dark glass with the gold accent (it sits over video, day or night). `finish()` on Dismiss, Back, the 30 s timer or the Adhan ending. |
| `AlertOverlay.kt` | The window. Brings its own `LifecycleOwner` and `SavedStateRegistryOwner` (a service has neither, and ComposeView needs both). Focusable so the remote can press buttons; removing it hands focus back. |
| `PrayerCard.kt` | The hi-fi `.alert`: 660 px, radius 34, 3 px accent ring, slides in from the right, outer edge on the 96 px safe lines. Equalizer bars while playing. |
| `AdhanPlayer.kt` | 1) transient audio focus (pauses most players); 2) if music is *still* active after 600 ms, send Media Pause and count it as ours **only if the sound really stopped** (the IPTV app keeps a silent track running); 3) play the file in full; 4) release focus and send Media Play **only if we sent Pause**, so a paused show stays paused. |

### 4.5 `photos/`: the family frame
| File | Role |
|---|---|
| `PhotoScanner.kt` | Finds `CozyPhotos` (any case) at the root of a mounted removable volume; lists jpg/jpeg/png/webp/heic/heif, skipping `._x.jpg`, `.DS_Store` and friends. Returns `NoPermission`, `NoDrive`, `Empty` or `Ready`. Read-only. |
| `PhotoDecoder.kt` | Decodes straight to box size: bounds-only pass, power-of-two `inSampleSize`, **RGB_565**, then one filtered draw that applies EXIF rotation and scales to fit. A 12 MP photo costs ~0.3 MB, not 48 MB. Also reads the EXIF date (else file date). |
| `PhotoCaption.kt` | `trip-awesome-jordan.jpg` → "Trip Awesome Jordan" (dashes/underscores → spaces, first letters up, rest as typed). Camera names (`IMG_1234`, `PXL_…`, `Screenshot…`) get no title. Arabic detection for RTL. |
| `Slideshow.kt` | Which photo, from the clock alone: today's order is the sorted names shuffled with the date as seed, slot = 5-minute block of the day. No timer, no saved position: a restart lands on the same photo. |
| `FrameMath.kt` | Photo card geometry in hi-fi px (1133 + 28 + 567 = 1728, 340 tall), fit-whole maths, sample size. |
| `PhotoSlideshowState.kt` | Compose state holder: scans on resume and mount events, **rescans after the media indexer finishes** (Android 11 hides unindexed files), decodes on a background thread, keeps at most two bitmaps (current + crossfading previous). |

### 4.6 `settings/` and `data/`
- `SettingsSheet.kt`: slides in from the right. Groups: **Look** (accent swatches, Day and night look: Auto / Always day / Always night,
  Preview the day), **Prayer alerts · Riyadh, Umm al-Qura** (one switch per prayer, Play Adhan automatically chips per prayer (0.8.0), Test alert), **Family photos**
  (Photos USB status + rescan), **TV** (System settings, version). Talks to `HomeScreen` through the `SettingsActions` interface.
- `data/SettingsStore.kt`: DataStore `settings`. `CozySettings(accent = 0, alerts = all five, autoAdhan = all five, look = AUTO)` (0.8.0 dropped `adhanButton`).
  Read by the home screen **and** the alarm receivers/service (`current()`).
- `data/LayoutStore.kt`: DataStore `home_layout`. No saved version → `HomeLayout.STARTING`. Each edit writes the whole (tiny) layout.
- Both are app-private Preferences DataStores: they survive reboots and updates, and are wiped by `adb uninstall`.

### 4.7 `ui/`: theme and shared components
| File | Role |
|---|---|
| `theme/Dimens.kt` | **Hi-fi px helpers**: `48.px` (Dp) and `48.tx` (TextUnit), 1920 px = 960 dp on the TV, so 1 px = 0.5 dp. Text ignores font scale so layouts match exactly. `SafeArea` (top 54, sides 96, bottom 48), `Focus` (ring 5 px, scale 1.08, round buttons 1.10), `CozyEasing` = cubic-bezier(.2,.8,.2,1). |
| `theme/Color.kt` | v2 `CozyPalette` × 2: **Glass Night** (accents White, Gold, Aqua, Rose) and **Glass Day** (Terracotta, Teal, Plum, Berry), each with backdrop glows, glass fill/edge, prayer colour. `CozyColors.*` keeps the v1 names but reads the current look. A `lerp` palette covers the ~1 s switch. |
| `theme/Theme.kt` | `CozyTheme(look, accentIndex, animate)`: provides palette, accent and look progress, crossfades colours over the switch, LTR layout, a clean base text style (no Material letter-spacing). |
| `theme/Type.kt` | Nunito (one variable font, named weight instances) and Tajawal (400/500/700/800). OFL licences in `docs/licenses/`. |
| `theme/Icons.kt` | The hi-fi's stroke icons, copied from its SVG paths. |
| `components/CozyFocus.kt` | `Modifier.cozyFocus()`: scale + ring drawn **outside** the shape; `Grow.FROM_START/FROM_END` for items on a safe line so the ring stays inside. `cozyClickable` (OK only, no ripple). No focus shadow (it cost frames). |
| `components/CozyHold.kt` | OK = click on release; **hold OK 600 ms (or Menu key) = tile menu**. `ignoreStrayOk()` so the finger still on OK doesn't pick the first menu item. |
| `components/CozyPanel.kt` | The hi-fi panel: scrim, radius-26 card, pops in, traps focus, Back closes. Used by the tile menu, app picker and Inputs. `MenuItem`, `PanelGroupLabel`. |
| `components/Glass.kt` | `GlassBackdrop` (glows drawn once into a 480×270 bitmap, stretched; crossfade at Maghrib/sunrise), `Modifier.glass()` (see-through fill + one solid 1.5 px edge, **rounded rects only, never paths**), `softShadow`, `subtleShadow` (faint centred halo for panels and the prayer card). |
| `components/CozyToast.kt` | One bottom-centre toast at a time, ~1.8 s. |

---

## 5. Data and control flow, in words

1. **Boot:** `RescheduleReceiver` sets the next prayer alarm. The system starts Cozy Home as Home (Google TV and Recovery are disabled).
2. **Home on screen:** `rememberRiyadhNow()` ticks each minute → `PrayerStrip` asks `:prayer` for today's slots → the top bar redraws.
   `DayLook` picks the look and house mood from the same minute. `PhotoSlideshowState` picks the photo for the 5-minute slot.
3. **Editing rows:** hold OK → tile menu → `HomeLayout.moveLeft(...)` → new layout shown immediately → `LayoutStore.save()` in the background.
4. **Prayer time:** `AlarmReceiver` → `AlertService` → overlay card over whatever is on (app or HDMI) → maybe `AdhanPlayer` → service stops itself.
5. **Home press from an app:** `singleTask` → `onNewIntent` → panels close, focus returns to the first tile; `onResume` → `stayOpaque()` + reschedule.

---

## 6. Manifest and permissions

| Permission | Why | How granted |
|---|---|---|
| `SYSTEM_ALERT_WINDOW` | Prayer card over other apps and HDMI | `adb shell appops set … SYSTEM_ALERT_WINDOW allow` |
| `FOREGROUND_SERVICE` (+ `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, only checked on newer Android) | Keep the card and Adhan alive | Install |
| `RECEIVE_BOOT_COMPLETED` | Reschedule after restart | Install |
| `READ_EXTERNAL_STORAGE` | Read (never write) the Adhan MP3s and USB photos | `adb shell pm grant …` |
| `<queries>` for `LEANBACK_LAUNCHER` | See TV apps, nothing more (instead of `QUERY_ALL_PACKAGES`) | Manifest |

Also: `allowBackup="false"`, `supportsRtl="true"`, leanback and touchscreen `required="false"`, TV banner `@drawable/banner`.
`AlarmReceiver` is not exported; `RescheduleReceiver` is exported but only listens to protected system broadcasts.
No `RECORD_AUDIO`, no accessibility service, no `WRITE_SECURE_SETTINGS`, no storage writes.

---

## 7. Build setup

- **Gradle 9.9.3** wrapper (with SHA-256 check), Kotlin DSL, version catalog `gradle/libs.versions.toml`,
  `org.gradle.caching=true`, `-Xmx2g`.
- **AGP 9** compiles Kotlin itself ("built-in Kotlin"), so `:app` applies only `com.android.application` + the Compose compiler plugin;
  the root `kotlin-jvm` declaration pins the Kotlin version it uses.
- `compileSdk 37`, `minSdk 30`, `targetSdk 34`, Java/JVM 17, `abiFilters += "armeabi-v7a"` (the TV is 32-bit; we ship no native code and this
  stops a library sneaking some in), `localeFilters = en, ar`.
- **Release:** R8 minify + resource shrinking (`proguard-rules.pro` is empty on purpose: Compose/AndroidX ship their own rules).
  Signing reads `cozy.keystore.path` / passwords / alias from `%USERPROFILE%\.gradle\gradle.properties`, **outside the repo**
  (keystore in `D:\Keys\cozyhome\`, see `docs/SIGNING.md`). Without them `assembleRelease` still builds, unsigned.
- Build and test: `.\gradlew.bat test assembleRelease` → `app\build\outputs\apk\release\app-release.apk`.

### Pinned versions (checked 2026-11-28)
| What | Version | Note |
|---|---|---|
| Android Gradle Plugin | 9.5.3 | |
| Kotlin (+ Compose compiler plugin) | 2.4.21 | |
| Compose BOM | 2026.09.00 | 2026.11.01 needs SDK 37.1, so we stay here |
| androidx.tv:tv-material | 1.1.0 | |
| activity-compose | 1.13.0 | |
| core-ktx | 1.19.1 | |
| lifecycle-runtime-compose | 2.11.1 | |
| datastore-preferences | 1.3.0 | |
| adhan (com.batoulapps.adhan) | 1.2.1 | 28 KB, plain Java, MIT |
| JUnit | 4.13.2 | tests only |

Coroutines come in through AndroidX/DataStore (not declared directly). Anything beyond this list needs Rasheed's OK first (`CLAUDE.md`).

---

## 8. Tests

`.\gradlew.bat test` runs **90 JVM tests**, no device needed.

| Module | Test | Checks |
|---|---|---|
| `:prayer` | `OfficialUmmAlQuraTest`, `FullYearTest` | Against the official Umm al-Qura calendar for Riyadh (`umm-al-qura-riyadh-2026.csv`), all of 2026, including Ramadan days |
| | `RamadanIshaTest` | +120 min Isha in Ramadan, +90 outside |
| | `PrayerTimesCalculatorTest`, `NextPrayerTest`, `ZoneSafetyTest` | Times, "next" edge cases (after Isha → tomorrow's Fajr), works whatever the JVM's default zone |
| | `PrayerAlertsTest`, `CountdownTest`, `DayLookTest` | Alarm choice, late limit, card text, Adhan file pick, countdown digits, moods and day/night |
| `:app` | `HomeLayoutTest`, `RowShrinkTest`, `AllAppsTest`, `HomeFormatTest` | Row edits, shrink-to-fit, All apps order, greeting/clock/strip |
| | `PhotoCaptionTest`, `SlideshowTest`, `FrameMathTest` | Captions, slideshow order and dots, photo box maths |

The pure-logic split is deliberate: anything worth testing lives in a plain Kotlin object or class with no Android imports.

---

## 9. Performance rules (learned on the TV)

The TV has ~450 MB free and a modest GPU. Measured with `dumpsys gfxinfo` / `meminfo` (see `docs/cheat-sheet.md` §11, runs in `tv-logs/v2/`).

- **No paths for glass.** ~20 path-drawn cards = 95% janky frames. Rounded rects (native draws) + one solid edge colour = ~2%.
- **No shadows** on tiles, cards, buttons or focus (Rasheed's ask, and cheaper). Panels and the prayer card get only a faint centred halo.
- **No blur, no video**, backdrop is one small pre-drawn bitmap.
- **Downscale bitmaps to display size**, RGB_565 for photos, cache banners at tile size.
- **Clock ticks per minute**, never per second.
- Memory: ~82–103 MB PSS in front, ~41–47 MB in the background.

---

## 10. Gotchas we learned the hard way

| Symptom | Cause | Fix (where) |
|---|---|---|
| Home key still opens Google TV after `set-home-activity` | TCL firmware always starts launcherx | Disable launcherx **and** setupwraith (`docs/fail-safe-runbook.md`) |
| Recovery screen takes Home | setupwraith is a HOME candidate (priority 1) | Disable it too; enable Google TV first when undoing |
| Previous app frozen on screen after Home | Cozy flagged translucent at runtime | `stayOpaque()` in `MainActivity` |
| Home-key broadcast receiver never fires | TCL `APP_AUTO_START: ignore` | Dropped (plan B removed in 0.6.0 final) |
| `adb push` to the app's files folder: Permission denied | TCL blocks ADB from `Android/data` | Adhan in `/sdcard/CozyHome/` + READ_EXTERNAL_STORAGE |
| Empty photo folder on a fresh USB drive | Android 11 hides files the media indexer hasn't seen | Rescan after indexing (`PhotoSlideshowState`) |
| Adhan "resumes" a show that was already paused | Blindly sending Play | Send Play only if *our* Pause stopped the sound (`AdhanPlayer`) |
| IPTV app never pauses | It keeps a background audio track | Pause counted as ours only if music actually stopped |
| Info logs missing | TCL build drops Info level | Log at Warn (`CozyHome`, `CozyAlert` tags) |
| Scrolled Kids corner crossed the left safe line | Row bleed strip showed when scrolled | Clip scrolled rows at the safe line (`HomeRows.kt`, v2) |
| Every HDMI port says "connected" | TCL reports them all that way | Show them all; Rasheed names inputs on the TV |

---

## 11. Where to change things

| I want to… | Look in |
|---|---|
| Add or change a starting app | `rows/HomeLayout.kt` → `STARTING` (only affects a fresh install) |
| Change colours or accents | `ui/theme/Color.kt` (ask first: the hi-fi is the source of truth) |
| Change sizes / safe area / focus look | `ui/theme/Dimens.kt` |
| Change the photo interval | `photos/Slideshow.kt` → `INTERVAL_MINUTES` |
| Change alert timing rules | `prayer/PrayerAlerts.kt` (with a test) |
| Swap the Adhan | No code: `adb push` new MP3s (`docs/cheat-sheet.md` §7) |
| Bump the version | `app/build.gradle.kts` → `versionCode` / `versionName` (always up, never down) |
