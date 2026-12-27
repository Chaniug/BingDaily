# BingDaily

[简体中文](README.md) | English

A tiny, clean, open-source Android app that sets **native portrait Bing daily wallpapers** to your home and/or lock screen automatically.

- **License**: MIT License for code (no ads, no analytics, no tracking SDKs)
- **Minimum SDK**: Android 8.0 (API 26)
- **Stack**: Kotlin, Jetpack Compose Material 3, WorkManager, DataStore, Coil, OkHttp

## How it gets real portrait wallpapers

Bing's well-known daily archive endpoint only lists landscape images (`_1920x1080.jpg`). This project verified the undocumented resolution suffix behavior before implementation:

1. **Metadata**: `https://cn.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8`
   - `n` is capped at 8 per request. Requesting `idx=8&n=8` fetches days 9–16. The app merges both pages into a 16-day gallery.
2. **Native portrait URL**: Appending `_1080x1920.jpg` directly after `urlbase` (e.g. `/th?id=OHR.xxx`) returns **1080×1920 native portrait compositions** (specifically framed for mobile, not a blind center crop of the landscape shot). Verified 16/16 hits over the latest 16 days.
   - Higher native portrait suffixes such as `_1440x2560` or `_2160x3840` were tested and do not exist.
3. **Region parameter note**: Under domestic Chinese network conditions, Bing ignores `mkt`, `cc`, and language cookies for this feed. Rather than shipping a fake market switcher, the app uses the fastest domestic endpoint (`cn.bing.com`) directly. The host is injectable in `BingRepository` for developers.
4. **Exact screen-ratio fitting**: Official portrait images are 16:9 (1080×1920), while modern phones are often 20:9. `CropCalculator` computes a center-crop rectangle from the device's real physical resolution, producing a distortion-free, borderless bitmap. Vertical framing bias is adjustable.
5. **Double fallback**:
   - If a portrait URL ever fails, it automatically falls back to `_UHD.jpg` (3840×2160) cropped locally.
   - Downloaded originals are cached privately (up to 40 files). Offline days can still rotate through cached images.

## Features

- **Static wallpaper mode** (not a running Live Wallpaper): writes via `WallpaperManager.setStream`, so **Material You wallpaper colors update natively** and battery drain is minimal.
- **Target selection**: Home + Lock (default), Home only, or Lock only.
- **Reliable daily scheduling**:
  - WorkManager periodic task aligned to your chosen time of day (default 07:00).
  - **Date-based catch-up**: if a scheduled run is missed because of power-off, airplane mode, or OEM battery killers, opening the app checks `lastAppliedDate` and immediately applies today's wallpaper once.
  - Never re-applies the same wallpaper twice on the same day.
- **16-day gallery**: swipe thumbnails to preview and apply on confirmation to avoid accidental changes.
- **Subtle motion**: thumbnail selection uses only a gentle color transition and 0.94 → 1.0 scale.

## Permissions

Only three permissions are declared by the app itself:
- `INTERNET`
- `ACCESS_NETWORK_STATE`
- `SET_WALLPAPER`

WorkManager and AndroidX automatically merge `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, and a private `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` into the final APK (verified via `aapt2` on the built APK). Wallpaper jobs run in a few seconds without a persistent foreground notification. No photo or storage permissions are needed.

## Build (run each gate separately)

Requires **JDK 17** and Android SDK Platform 35.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

## CI and Releases

- `.github/workflows/ci.yml`: three parallel jobs (`assembleDebug`, `testDebugUnitTest`, `lintDebug`).
- `.github/workflows/release.yml` (`Build APK / Release`): can be triggered either manually (**Actions → Build APK / Release → Run workflow**, download the APK from the run page **Artifacts**) or by pushing a `v*` tag (additionally publishes a permanent GitHub Release via the official `gh` CLI).

Optional signing secrets (`Settings → Secrets and variables → Actions`):
- `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`

Without them, the workflow signs with the debug key so the APK is still directly installable.

## Copyright

- Code is licensed under the [MIT License](LICENSE).
- Wallpaper images are copyrighted by Microsoft and their respective photographers and are **not** covered by MIT. Personal wallpaper use only. No Bing images are bundled in this repository or APK.
- Unofficial project, not affiliated with Microsoft.
