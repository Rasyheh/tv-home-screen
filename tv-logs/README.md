# TV backup — Phase 1 (read-only)

Taken 2026-11-26 ~01:00 Riyadh over Wi-Fi ADB (`[TV_IP]:5555`). Nothing was changed on the TV.

## The TV
- TCL, product `G07_4K_GB_NF`, model "Smart TV"
- Android TV OS 11 (API 30), build `RP1A.200622.001`, security patch 2025-12-05
- CPU ABI **armeabi-v7a (32-bit)**
- Display 1920×1080, density 320
- Timezone already `Asia/Riyadh`

## Memory
- 2 GB total, ~450 MB available at idle (`MemAvailable`), ~1.8 GB in use. Tight: keep the launcher lean.

## Home
- Current Home: `com.google.android.apps.tv.launcherx/.home.HomeActivity` (stock Google TV launcher)

## Packages
- 127 packages (`packages-all.txt`, with APK paths)
- Already disabled (4): `au.com.stan.and`, `com.tcl.notereminder`, `tv.wuaki.apptv`, `com.netflix.ninja` (Netflix)

## Launchable TV apps (LEANBACK_LAUNCHER, 22)
Play Store, YouTube, YouTube Music, Prime Video, Play Games, Google TV (videos), Apple TV, Shahid, TCL apps (quick panel, T-Solo, TV/inputs, MultiScreen, dashboard, gallery, guard, partner customizer, media center, waterfall), games (Red Ball 4, Hydra, Hungry Shark, Vector Unit). Full list: `leanback-apps.txt`.

## TV inputs
- 4 HDMI ports (hdmi_port 1–4) plus tuner/AV inputs. No custom labels (e.g. "PS5") readable from `dumpsys tv_input` as shell. See `tv-inputs.txt`.

## USB / photos
- First pass: no USB volume. After plugging the drive in: `public:8,1 mounted AE95-B479`, a SanDisk FAT32 (vfat) drive at `/storage/AE95-B479` (FUSE, readable by the shell user). See `storage-usb.txt`.
- **No `CozyPhotos` folder on the drive yet.** It does have `Pictures/` and `DCIM/`.
- On mount the TV itself created the standard empty folders on the drive (Alarms, Music, Movies, Podcasts, etc., timestamped 00:58). That's Android's behaviour, not ours.
- Direct access to `/mnt/media_rw` is denied for shell (expected). The app will read via `/storage/AE95-B479` with `READ_EXTERNAL_STORAGE`; confirm this works in Phase 6.

## Files
`getprop.txt`, `packages-all.txt`, `packages-disabled.txt`, `home-activity.txt`, `leanback-apps.txt`, `meminfo-dumpsys.txt`, `meminfo-proc.txt`, `display.txt`, `tv-inputs.txt`, `storage-volumes.txt`, `storage-ls.txt`, `storage-usb.txt`
