# Cozy Home v2 — Handoff to Claude Code

Summary of the v2 design chat (2026-12-01 → 2026-12-03), for building v2 in the Claude Code project.
Copy this file to `docs/V2-HANDOFF.md` in the repo, next to `HANDOFF.md` and `PLAN.md` (both already updated for v2 — see `PLAN.md` → *v2 — next release*).

> **Note (Claude Code, 2026-12-03):** in this repo, the release already called "v2" (0.7.0, glass day/night,
> photo + house cards, All apps) is merged and on the TV. This handoff is built on top of it as **0.8.0**
> (name to be confirmed by Rasheed). `PLAN.md` does not have a "v2 — next release" section yet; it gets one
> once the plan below is approved. Answers to "Still to confirm" are at the end.

## Designs

v2 design canvas: https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83

| Board | Link | What it shows |
|---|---|---|
| Lo-fi wireframe | https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83#artboard-Lofi | Layout + numbered notes ①–⑤ |
| **Hi-fi home screen** | https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83#artboard-Main | The v2 home — the main reference |
| How photos fit | https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83#artboard-PhotoFit | Landscape crop, portrait blur-fill, what the cards cover |
| Photo mode | https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83#artboard-PhotoMode | Idle screen: full photo, clock + next prayer, photo label |
| Settings (interactive) | https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83#artboard-Settings | Photo mode time, photos, per-prayer auto Adhan, accent |

v1 design (unchanged alert card): https://claude.ai/artifact/VcjXXAbZsFAByyqVmif4FC

## What v2 changes

### 1. Adhan plays automatically ⭐ (the main fix)
- Today at prayer time only the card shows; the Adhan doesn't start. **v2: it starts by itself.**
- Pause what's playing first (transient audio focus + `KEYCODE_MEDIA_PAUSE`), then play.
- **Same v1 alert card** — no redesign. It opens directly in its v1 **"Adhan playing"** state; **Dismiss** stops the Adhan and closes the card. 30 s auto-hide starts after the Adhan ends.
- **Per-prayer switch** in Settings — "Play Adhan automatically" for Fajr, Dhuhr, Asr, Maghrib, Isha — **all on by default**. Switched off → card opens in the normal state with the **Play short Adhan** button.
- **Separate Fajr Adhan:** `files/adhan_fajr.mp3`; if missing, fall back to `adhan_short.mp3`. No Adhan file at all → card only.
- Keep: no alert/Adhan while the screen is off.

### 2. Home screen
- **Family photo = full-screen background** (replaces the v1 photo-frame slider). Dark fades top and bottom for legibility.
- **Prayer row** where the slider was (300 px tall at 1080p), right to left Fajr → Isha. The **current prayer grows into the hero card in its own place** (≈600 px wide): "Now · الآن", big Arabic name, time, countdown to the next prayer. Earlier prayers faded (≈55%); the next one tagged "Next". The hero moves along the row through the day.
- **Top bar:** greeting (left), clock + Inputs + Settings (right). The v1 one-line prayer strip is **removed**.
- **Glass cards** — Inputs/Settings buttons, prayer cards, "Around the house" tiles, "+" tiles: dark see-through tint (`rgba(35,27,22,~0.42)`), thin light edge. **No live blur** (2 GB TV): make a **pre-blurred copy of each photo once** and show it behind the cards.
- **App tiles** (Watch together, Kids corner) keep solid banners/tints; focus = accent ring + scale 1.08.
- **Photo label, bottom-right**, larger than v1: photo icon · "Family moments" · **photo date** (bold) · slideshow dots.

### 3. Photos
- Downscale every photo to 1920×1080 on load; keep only 2 in memory (crossfade).
- **Landscape:** fill and crop, anchored on the **top third** (faces). **Portrait:** whole photo centred, sides filled with a blurred, darker copy.
- **Photo date:** EXIF `DateTimeOriginal`; if none (WhatsApp, screenshots) → **the file's date**. Push photos with `adb push -a` so file dates survive.

### 4. Photo mode
- After the idle time **chosen in Settings** (Off / 1 / 2 / 5 / 10 / 30 min; build starts on 1 min) with no remote press, the cards fade.
- Stays on screen: the photo, a small glass card bottom-left (clock + next prayer + countdown), the photo label bottom-right, and a brief "Press any button to go back home" hint at the top that fades.
- Any button → back to home.

### 5. Settings additions
- Photo mode: start after Off / 1 / 2 / 5 / 10 / 30 min; show clock and next prayer on/off.
- Photos: change every 5 / 10 / 15 / 30 min; show photo date on the label on/off.
- Prayer alerts: per-prayer alert toggles; **Play Adhan automatically, per prayer**.
- Look: accent colour (amber `#F2B66D`, coral `#E8957A`, sage `#9CC5A1`, sky `#A8C4E0`).

## Decisions log

| Question | Answer |
|---|---|
| Adhan starts automatically? | **Yes** |
| Auto Adhan switch | **Per prayer**, all on by default |
| Alert card | **Same v1 card**, opened in its "Adhan playing" state |
| Fajr Adhan | **Separate** file |
| Photo with no date inside | **File's date** |
| Photo-mode wait | **As chosen in Settings** |
| Glass effect | **Fake glass** (tint + pre-blurred photo), no live blur |
| Prayer section layout | Row of 5, **current prayer = hero in its own place** |
| Top prayer strip | **Removed** |
| Photo label | **Bottom-right**, larger, with date |

## Still to confirm in Claude Code (before coding)
1. **Where the repo is** on the Windows PC (plan said `C:\Projects\cozy-home`).
2. **v1 status** — which PLAN phases are done (is v1 built and on the TV?). v2 builds on v1.
3. Older open items in `HANDOFF.md` §6 (app list, Adhan voice + Fajr Adhan pick, stay paused vs resume, TV IP, kids profile).

### Answers (Claude Code, from the repo and project notes)
1. `G:\Code\tv-home-screen` (GitHub `Rasyheh/tv-home-screen`, private).
2. Phases 1–8 and 10 done; Phase 9 (debloat) skipped. 0.7.0 (versionCode 8) is installed and is the TV's Home.
3. Starting apps: Haydra, YouTube, Shahid, PS5 (HDMI 2). Adhan: Sheikh Ibrahim Al-Madani, `adhan_fajr.mp3` (Fajr) + `adhan.mp3` (others) in `/sdcard/CozyHome/`, played in full. After the Adhan: resume (Play is sent only if we sent Pause). TV at 192.168.1.108:5555. Kids profile: still open.

## Kickoff prompt for Claude Code

```
Read CLAUDE.md, docs/HANDOFF.md, docs/PLAN.md and docs/V2-HANDOFF.md.
We're building Cozy Home v2. Designs: https://claude.ai/artifact/EvtJYdsTC2BwwXpH1DMs83
First tell me which PLAN phases are already done in this repo, then propose a v2 plan in small steps,
starting with V2-1 (Adhan plays automatically, per-prayer switch, separate Fajr Adhan, same v1 card).
Follow the TV safety rules in CLAUDE.md: plan first, ask before any command that changes the TV,
and log every TV change with its undo in tv-logs/CHANGELOG.md.
```
