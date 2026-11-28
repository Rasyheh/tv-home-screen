# TV change log

Every command that changes the TV: date, command, reason, exact undo.

| Date (Riyadh) | Command | Reason | Undo |
|---|---|---|---|
| 2026-11-26 | Phase 1 backup: read-only `adb shell` commands only (getprop, pm list, resolve-activity, query-activities, dumpsys, wm size/density, sm list-volumes, ls). See `README.md`. | Baseline before any change | None needed: **no change made to the TV** |
| 2026-11-28 14:15 | `adb install app\build\outputs\apk\release\app-release.apk` (Cozy Home 0.1.0, signed with the release key, cert SHA-256 `ac817035…fda0a3`) | Phase 2: first install of our own app (no permissions, no HOME category). Home still the stock launcherx. | `adb uninstall com.rabuaysheh.tvcozyui` |
