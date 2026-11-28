# Cozy Home — Handoff

> **Update 2026-11-26:** the Afnon fork is dropped. Cozy Home is **built from scratch in Kotlin + Jetpack Compose for TV**, in Rasheed's own new repo. The design (§4), decisions (§3) and behaviour spec (§5) all still apply; stack and rules are in `CLAUDE.md`.

A custom, family-friendly home screen (launcher) for Rasheed's TCL Google TV, with Riyadh prayer times and a prayer alert.
This file is the full context from the design chat. Read it once at the start of the project; `CLAUDE.md` holds the working rules and `PLAN.md` the build steps.

Design: `docs/design/cozy-home-hifi.html` (hi-fi, source of truth) and `docs/design/Cozy Family TV Launcher lo-fi.html` (earlier sketch). Older canvas link: https://claude.ai/artifact/VcjXXAbZsFAByyqVmif4FC

---

## 1. Goal

Replace the cluttered Google TV home (ads, trailers, recommendation rows) with a **clean, cozy, family** home screen:

- Big, friendly app tiles the family actually uses, arranged in three rows.
- A family photo slideshow.
- Minimal Islamic prayer times (Umm al-Qura, Riyadh) with a gentle alert at each prayer.
- Everything customizable with the TV remote, no laptop needed after setup.
- Every system change reversible.

## 2. Device facts (from Settings → System → About, 2026-11-25)

| Item | Value |
|---|---|
| Brand | TCL (Google TV) |
| Android TV model | "Smart TV" |
| Android TV OS | **11** (API 30) |
| Security patch | December 5, 2025 |
| Kernel | 4.14.187+ (built Jan 10 2026) |
| Build | RP1A.200622.001 release-keys |
| Product info | V8-R51AT01-LF1V136.020743 |
| TV IP address | `[TV_IP]` (to fill in) |

Admin machine: **Windows home-lab PC** on the same network (runs ADB and builds the APK).

## 3. Decisions made

| Topic | Decision |
|---|---|
| Approach | **Built from scratch**, Kotlin + Jetpack Compose for TV, own private repo (`tv-home-screen`). Afnon fork dropped 2026-11-26; Projectivy ruled out (no prayer times). |
| Look | Warm, dark, cozy. Rounded type. No ads, no recommendation rows. |
| Language | English UI with Arabic greeting; prayer names in Arabic. |
| Prayer method | **Umm al-Qura**, city **Riyadh**, calculated offline. |
| Hijri date | **No.** |
| Prayer alert default | **Notification card only** (auto-hides after 30 s). |
| Short Adhan | **Optional** button on the card. Pressing it **pauses** what's playing, plays the **full** Adhan (unless Dismissed), then **resumes** playback. Recording: Makkah, Sheikh Ibrahim Al-Madani (Fajr); file supplied by Rasheed for personal use. |
| Dismiss | Always available; closes the card. |
| App rows | **Customizable** from the remote: long-press to Move / Remove, "+" tile to add, choose the row. |
| Photos | A folder on a **USB drive** plugged into the TV; caption from each file name. |
| ADB / build host | Windows home-lab PC; private repo at `G:\Code\tv-home-screen`. |
| Package name | `com.rabuaysheh.tvcozyui` |
| Design | Hi-fi is the source of truth; Settings and Inputs mocked in `docs/design/cozy-home-settings-inputs.html`. |
| System changes | `pm disable-user` only, never uninstall. Small batches, logged with undo commands. |

## 4. Design spec

**Source of truth: `docs/design/cozy-home-hifi.html`** (1920×1080, interactive: arrows move, Enter opens, hold Enter or press M for the tile menu, P previews the prayer alert, Esc goes back). Open it in a browser next to the TV build and match it.
`docs/design/Cozy Family TV Launcher lo-fi.html` is the earlier 1280×720 sketch (home + alert); where the two differ, **hi-fi wins**. All sizes below are at 1920×1080.

Safe area: **54 px top, 96 px left/right, 48 px bottom** (≈5% overscan margin).

### Colors
| Token | Hex | Use |
|---|---|---|
| background | `#231B16` | Home screen ground |
| surface | `#33281F` | Round buttons, small tiles, next-prayer pill |
| surface-2 | `#3A2D24` | Alert icon well, ghost button, small-tile badge, focused menu item |
| panel | `#2B211B` | Prayer card, tile menu, app picker, settings panel, toasts |
| photo-bg | `#2A1F18` | Photo frame behind the picture |
| line | `#4A3A2E` | "+" tile ring, panel outline |
| text | `#F6EBDD` | Primary text |
| text-muted | `#C9B8A3` | Row labels, prayer names, Arabic greeting, clock AM/PM |
| text-faint | `#A08C78` | Footnotes, "+" icon |
| accent (default) | `#F2B66D` amber | Focus ring, next prayer, alert border, primary button, photo kicker |
| accent-ink | `#231B16` | Text/icons on an accent fill |
| accent options | `#E8957A` coral, `#9CC5A1` sage, `#A8C4E0` sky | Settings → Accent colour |
| danger | `#F0A08C` | "Remove from home" menu item |
| app tile tints | `#7A3B2E`, `#5A2E33`, `#2F4F5A`, `#3E4A6B`, `#4A5D3A`, `#6B4E2E`, `#5A3D57` | Tile color when an app has no banner; picked by (sum of the name's char codes) mod 7, so each app keeps its color |

Scrim behind menus: `rgba(10,7,5,.55)`. Motion easing: `cubic-bezier(.2,.8,.2,1)`, ~220 ms for focus, 450 ms for the alert slide-in.
Radii: photo frame 28, tiles 20, pill tiles 60 (fully round), menus 26, alert card 34, round buttons/alert buttons fully round.

### Type
- **Nunito** (400/600/700/800/**900**) for Latin text. 900 is used for the English greeting, tile names, titles.
- **Tajawal** (400/500/700/800) for Arabic.
- Both are SIL Open Font License — bundle them in `res/font/` and include the license text.
- Times use tabular (monospaced) digits so the clock doesn't jiggle.

### Home screen layout (top → bottom)
1. **Top bar** (96 px tall)
   - Left: Arabic greeting (Tajawal 26, 500, muted) over English greeting (Nunito 48, 900). صباح الخير / "Good morning, family" before 12:00, مساء الخير / "Good evening, family" after.
   - Centre: five prayers in one line, laid out **right-to-left** (الفجر on the right … العشاء on the left), gap 38. Each: Arabic name (Tajawal 21, muted) over the time (26, 800, 12-hour **without** AM/PM, Latin digits).
     - **Past** prayers fade to 45% opacity.
     - **Next** prayer: pill (surface fill, 3 px accent ring, radius 20, padding 10×22), name in accent, and a countdown line under the time (17, accent, 700) in Arabic-Indic digits: `بعد ٤٢ د`, or with hours `بعد ١ س ٢٠ د`. After Isha the pill moves to tomorrow's Fajr.
   - Right: clock (46, 800, "5:52" + small muted "PM" at 24), then two **round buttons** (76 px, surface): **Inputs** (TV icon) and **Settings** (gear icon).
2. **Family moments** — photo frame, full width, **340 px tall**, radius 28, 30 px below the top bar.
   - Picture fills the frame, still (no Ken Burns zoom — Rasheed's call; the hi-fi's drift is dropped). Plain carousel: soft crossfade to the next photo.
   - Left-to-right dark gradient for legibility; caption bottom-left: kicker **FAMILY MOMENTS** (18, 800, letter-spaced, accent), title (40, 900), subtitle (20, muted).
   - Page dots bottom-right (active dot is a wider pill).
3. **Watch together** — label (24, 800, muted), then **big tiles 300×180**, gap 28, tinted.
4. Bottom, side by side (gap 64), 34 px below:
   - **Kids corner** — **pill tiles 310×120**, tinted.
   - **Around the house** — **small tiles 200×120**, surface fill (not tinted): Photos, Music, HDMI 1…

Tile content when an app has no banner: a monogram badge (first letter, 54 px rounded square, darkened) + the app name (28, 900; 25 on pills; 22 on small tiles).
Each row ends with a **"+" tile**: transparent, 3 px `line` ring, faint plus icon (150 wide on the big row, 120 on the others).

**Focus** (everything): scale 1.08, 5 px accent ring, soft drop shadow (0 22 50 black 55%). Round buttons scale 1.10. D-pad: Down from the top bar goes to Watch together, Down from there to Kids corner; Right from the last Kids tile jumps to Around the house, Left from its first tile jumps back; Up picks the tile nearest horizontally.

### Menus, picker, settings, toasts
- Shown on a dim scrim (black ~55%), in a `panel` card (radius 26, `line` outline), popping in with a short rise. Back closes them.
- **Tile menu** (hold OK ~0.6 s, or the remote's Menu key) anchored under the tile (flips above if no room), titled with the app name: Move left (hidden on the first tile), Move right (hidden on the last), Move to *each other row*, **Remove from home** (danger color). Focused item: surface-2 fill + 3 px accent inset ring.
- **"+" → "Add to this row"** picker: only apps not already on Home. If none left, toast "All apps are already on Home".
- **Settings** (in the mockup): "Accent colour" with four round swatches (64 px), left/right to choose. The full **Settings screen** is mocked in `docs/design/cozy-home-settings-inputs.html`.
- **Inputs**: mocked in `docs/design/cozy-home-settings-inputs.html` — a panel listing the TV inputs with their labels (e.g. "HDMI 2 · PS5").
- **Toasts**: small pill at the bottom centre, ~1.8 s: "Netflix moved to Kids corner", "Shahid removed", "Spotify added", "Sage accent".

### Prayer alert (overlay)
- Card **top-right** (56 px from top, 72 px from right), **660 px wide**, panel color, radius 34, 3 px accent ring, deep shadow, slides in from the right.
- Head: 78 px round icon well (surface-2) with an accent crescent; title in Arabic (Tajawal 34, 800): `حان الآن وقت صلاة العشاء`; subtitle (22, muted): `It's time for Isha · 6:34 PM · Riyadh`.
- Two pill buttons (72 px tall, side by side): **Play Adhan** (accent fill, accent-ink text, play icon) and **Dismiss** (surface-2). Focus starts on Play Adhan; focused button scales 1.04 with a 4 px text-color ring.
- Footer: live countdown "Hides by itself in 30 s" plus a thin accent progress bar that shrinks to zero; card closes at 0.
- While the Adhan plays: the button becomes **"Adhan playing"** with small animated equalizer bars, the auto-hide timer stops, the footer reads "Your show is paused · it resumes after the Adhan", and focus moves to **Dismiss**.
- Back closes the card (same as Dismiss).
- The card names the prayer whose time has just arrived.

### Icons
Simple stroke icons (no emoji), 2 px stroke, round caps: TV/input, settings gear, crescent, play, plus, arrows (move), rows (move to row), trash (remove), app square (picker).

## 5. Behaviour spec

### Prayer times
- Library: **adhan-java** (or its Kotlin port), method Umm al-Qura, in the pure-Kotlin `:prayer` module.
- Riyadh coordinates: 24.7136 N, 46.6753 E. Time zone: Asia/Riyadh.
- Use zone Asia/Riyadh explicitly, not the TV's zone setting.
- Recalculate at midnight and on app start/resume.
- Note: Umm al-Qura sets Isha = Maghrib + 90 min, and **+120 min during Ramadan**. adhan's Umm al-Qura method doesn't switch for Ramadan by itself (confirmed in adhan-java 1.2.1: fixed 90 min, Javadoc says add +30 yourself), so we add the adjustment using the Hijri month from `java.time.chrono.HijrahDate` (Umm al-Qura based).
- The official calendar rounds times **up** to the minute; adhan rounds to nearest. `:prayer` uses adhan's raw solar times and rounds up (checked against all 365 days of 2026, every prayer within 1 minute).
- **Verify** a week of times against the official Umm al-Qura calendar before calling it done.

### Prayer alert
- Schedule the next prayer with `AlarmManager.setExactAndAllowWhileIdle` (no extra permission on Android 11).
- Reschedule after each alarm, on `BOOT_COMPLETED`, and on `SCREEN_ON` (TVs mostly sleep, rarely reboot).
- Show the card as a `TYPE_APPLICATION_OVERLAY` window (needs `SYSTEM_ALERT_WINDOW`, granted once via ADB). The card is a `ComposeView`; give the overlay window its own lifecycle and saved-state owner.
- The card must be focusable so the remote can press its buttons; auto-hide after 30 s and return focus.
- **Play Adhan:**
  1. Request transient audio focus (`AUDIOFOCUS_GAIN_TRANSIENT`), which pauses most players.
  2. Also send `KEYCODE_MEDIA_PAUSE` through `AudioManager.dispatchMediaKeyEvent` as a backup.
  3. Play the Adhan file. The **Dismiss** button stops it at any time.
  4. When it ends or is dismissed: abandon audio focus (players resume) and, only if we sent the pause key, send `KEYCODE_MEDIA_PLAY`. Never un-pause a show that was already paused.
- Don't show an alert while the TV screen is off.
- Settings: alerts on/off per prayer, Adhan button on/off, accent color, Test alert (see the settings-inputs mock).

### Adhan audio
- Files at `/sdcard/Android/data/<package>/files/`: `adhan_fajr.mp3` (Fajr) and `adhan.mp3` (other prayers), copied with `adb push`, replaceable. If only one exists it's used for all. Plays in full unless Dismissed.
- If the file is missing, hide the "Play Adhan" button.

### App rows (customizable)
- List launchable TV apps with `queryIntentActivities` on `CATEGORY_LEANBACK_LAUNCHER` (add a `<queries>` block for Android 11 package visibility).
- Tile shows the app's banner if it has one, else a tinted tile with the app name.
- Long-press OK (or Menu key) → menu: Move left / Move right / Move to <other row> / Remove from home (see §4).
- "+" tile → picker of installed apps → choose row.
- Save layout with Jetpack DataStore.

### Photos
- Source: folder `CozyPhotos`  at the root of a **USB drive** plugged into the TV, found via `StorageManager` volumes; rescan on mount/unmount.
- Needs `READ_EXTERNAL_STORAGE` (read-only, granted once). Fallback if TCL blocks direct reads: the system folder picker.
- Plain slideshow: 1 s crossfade every 5 minutes, no zoom. Each photo sits whole (resize to fit) in a 604×340 16:9 box with 20 px corners, centred between caption and dots, over the night scene; decoded at its size in the box. Subtitle = EXIF date.
- No drive / empty folder → the hi-fi's night-scene placeholder.
- Caption: kicker FAMILY MOMENTS + title from the **file name**: `trip-awesome-jordan.jpeg` → "Trip Awesome Jordan" (drop extension, `-`/`_` → spaces, capitalize every word). Camera-style names (`IMG_2034`) get no title.

### Home button
- Manifest activity with `MAIN` + `HOME` + `DEFAULT` + `LEANBACK_LAUNCHER`.
- Set with `adb shell cmd package set-home-activity <package>/.MainActivity`.
- On some Google TV builds the Home key still opens the stock launcher. Fallback (ask Rasheed first): `pm disable-user --user 0 com.google.android.apps.tv.launcherx` — undo with `pm enable`.

## 6. Open items (ask Rasheed — full list in PLAN.md)

1. ~~Starting apps~~ → Watch together = Haydra (IPTV app), YouTube, Shahid, PS5 (HDMI 2).
2. ~~Adhan~~ → Sheikh Ibrahim Al-Madani, Makkah: Fajr file (1 Rajab 1446) + Asr file for the other four (4 Ramadan 1446). Button "Play Adhan" (renamed from the hi-fi's "Play short Adhan").
3. ~~Stay paused or resume~~ → decided: **resume**.
4. TV IP address and whether network debugging is already on.
5. Kids profile — wanted or not.
6. ~~Package name, private repo~~ → decided (§3).
7. ~~USB folder, caption casing, slow zoom~~ → `CozyPhotos`, Title Case, no zoom.
8. ~~Settings and Inputs design~~ → mocked.
9. Later: TCL debloat list (optional phase, CleanYourTV as reference only).

## 7. Risks

| Risk | Mitigation |
|---|---|
| Google TV update blocks Home override | Test after install; fallback is disabling the stock launcher (reversible). Keep the stock launcher re-enable command handy. |
| Disabling the stock launcher breaks something (setup, account screens) | Disable only after asking; test casting, inputs, settings; undo immediately if anything breaks. |
| Overlay can't take remote focus over some players | Test with YouTube, Netflix, Shahid, HDMI. Fallback: a notification-style card with auto-hide only. |
| Some apps ignore audio focus / pause key | Test per app; document which ones don't pause. |
| Wrong prayer times | Verify against the official Umm al-Qura calendar; Ramadan Isha rule. |
| Low RAM (2 GB class TV) | Keep the app light; downscale photos; no heavy animations. |
| Compose feels sluggish on a low-end TV | Judge on release builds (R8); keep recomposition small; clock per minute; add a baseline profile if needed. |
| Lost signing key | Dedicated release keystore outside the repo, backed up; without it the launcher can't be updated in place. |
| Everything is ours to build (no fork) | Phases are small and tested one at a time; prayer engine first, with tests. |
