# TV change log

Every command that changes the TV: date, command, reason, exact undo.

| Date (Riyadh) | Command | Reason | Undo |
|---|---|---|---|
| 2026-11-26 | Phase 1 backup: read-only `adb shell` commands only (getprop, pm list, resolve-activity, query-activities, dumpsys, wm size/density, sm list-volumes, ls). See `README.md`. | Baseline before any change | None needed: **no change made to the TV** |
| 2026-11-28 14:15 | `adb install app\build\outputs\apk\release\app-release.apk` (Cozy Home 0.1.0, signed with the release key, cert SHA-256 `ac817035…fda0a3`) | Phase 2: first install of our own app (no permissions, no HOME category). Home still the stock launcherx. | `adb uninstall com.rabuaysheh.tvcozyui` |
| 2026-11-28 15:19 | `adb install -r app\build\outputs\apk\release\app-release.apk` (Cozy Home 0.2.0, Phase 4 home screen UI, same release key) | Phase 4: home screen UI on the TV for the side-by-side check. No permissions, no HOME category. | `adb install -r -d %USERPROFILE%\CozyHomeBackups\cozyhome-0.1.0.apk` (0.1.0 APK copied off the TV before the install) |
| 2026-11-28 15:19 | `adb shell screencap -p /sdcard/cozy_shot.png`, pulled, then `adb shell rm /sdcard/cozy_shot.png` | Temporary screenshot file for the side-by-side check | Already removed; nothing left on the TV |
| 2026-11-28 15:25 | `adb install -r app\build\outputs\apk\release\app-release.apk` (0.2.0 rebuild: side-by-side fixes) | Phase 4: fixes from the first TV screenshot | Same as above: reinstall the 0.1.0 backup with `install -r -d` |
| 2026-11-28 15:28 | `adb install -r app\build\outputs\apk\release\app-release.apk` (0.2.0 rebuild: clean base text style) | Phase 4: fix from the second TV screenshot | Same as above: reinstall the 0.1.0 backup with `install -r -d` |
| 2026-11-28 15:33 | `adb install -r app\build\outputs\apk\release\app-release.apk` (0.2.0 rebuild: everything inside the safe area), then `adb shell input keyevent` D-pad presses to move focus to each edge for screenshots | Phase 4: alignment fix Rasheed asked for | Same as above: reinstall the 0.1.0 backup with `install -r -d`. Key presses change nothing. |
| 2026-11-28 15:36 | `adb install -r app\build\outputs\apk\release\app-release.apk` twice (0.2.0 rebuilds: right-aligned Around the house, then a fix for its overshoot), plus D-pad `input keyevent` presses for edge screenshots | Phase 4: alignment Rasheed asked for | Same as above: reinstall the 0.1.0 backup with `install -r -d`. Key presses change nothing. |
