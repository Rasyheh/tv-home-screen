# Fail-safe runbook: getting the stock Google TV Home back

Cozy Home became the Home screen on **2026-11-28** (Phase 8) by disabling two Google apps:

| App | Package | Why it's disabled |
|---|---|---|
| Google TV (the stock Home) | `com.google.android.apps.tv.launcherx` | TCL's firmware always opens it on the Home key, whatever Home app is chosen |
| Google's Recovery Home | `com.google.android.tungsten.setupwraith` | With Google TV off, it grabs Home to "repair" it |

Disabling deletes nothing. Both apps stay installed with their data, ready to switch back on.

**Order matters when undoing:** turn **Google TV back on first**, then the Recovery app. With only Recovery on, it takes over Home again.

---

## 1. Right after a change (Claude, with ADB connected)
Press Home straight away. If anything other than Cozy Home shows up, run the two commands in section 4 within seconds. This already happened once on 2026-11-28: Recovery took Home, and it was undone in under a minute.

## 2. If Cozy Home crashes or misbehaves later
The TV can't end up on a black screen. Android keeps a last-resort Home inside TV Settings (`com.android.tv.settings/.system.FallbackHome`), and we never touch it. Then use section 3 or 4.

## 3. With the remote only (no PC)
1. Press **Home** to open Cozy Home, then its **Settings** gear (top right) › **System settings**. This opens Android TV Settings. (The remote's own Settings key does nothing while Google TV is disabled: it asks for Google TV's quick-settings panel. Checked 2026-12-05.)
2. **Apps** › **See all apps** › **Show system apps**.
3. Open **Google TV** and choose **Enable**. Do this one first. The Enable button is there, checked 2026-11-28.
4. Go back, find Google's Recovery/setup app (package `com.google.android.tungsten.setupwraith`) and choose **Enable**.
5. Press Home. Google TV is back.

If Cozy Home itself won't open: use section 4 (PC).

## 4. With the PC (PowerShell)
Turn on network debugging on the TV first, then:

```powershell
adb connect 192.168.1.108:5555
```
```powershell
adb shell pm enable com.google.android.apps.tv.launcherx
```
```powershell
adb shell pm enable com.google.android.tungsten.setupwraith
```
```powershell
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
```

Optional: remove Cozy Home completely (our own app only, never a system app):

```powershell
adb uninstall com.rabuaysheh.tvcozyui
```

Turn network debugging off again when done (port 5555 is unencrypted).

## 5. Ultimate fallback
A factory reset turns both apps back on, because a user-level disable doesn't survive it. It also wipes the TV's setup and sign-ins, so you should never need it: sections 3 and 4 always work.

---

## What stays working without Google TV
- **Inputs:** the remote's input key opens TCL's own source menu (`com.tcl.sourcemenu`), not Google TV. Cozy Home's Inputs button and the PS5 tile work too.
- **Settings:** Cozy Home's Settings gear › System settings. The remote's Settings key does **not** work (it needs Google TV's panel).
- **Apps:** all apps open from Cozy Home's rows. Use the "+" tile to add any app.

## What goes away while Google TV is disabled
- Google TV's own screens: the "For you" tab, profile switcher and its top-bar Settings gear.
- The rest is tested in Phase 8 (casting, Google account screens, Assistant). See the results in `tv-logs/CHANGELOG.md`.

Every TV change and its undo is listed in `tv-logs/CHANGELOG.md`.
