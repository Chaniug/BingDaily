<p align="center">
  <img src="docs/banner.png" alt="BingDaily Banner" width="860" />
</p>

<p align="center">
  <a href="https://github.com/Chaniug/BingDaily/actions/workflows/ci.yml"><img src="https://github.com/Chaniug/BingDaily/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" /></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B-brightgreen.svg" alt="Platform: Android 8.0+" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-7F52FF.svg" alt="Jetpack Compose" /></a>
  <a href="https://github.com/Chaniug/BingDaily/releases"><img src="https://img.shields.io/github/v/release/Chaniug/BingDaily?label=Release&color=0284C7" alt="Release" /></a>
</p>

<p align="center">
  <a href="README.md">简体中文</a> · <b>English</b>
</p>

<p align="center">
  A clean, battery-friendly, open-source Android app that sets Bing's official <b>native portrait</b> wallpapers automatically, with optional NASA Astronomy and Unsplash Picks sources.<br/>
  Keyless &amp; fast in mainland China · Home screen by default · Zero background polling · No ads, no tracking
</p>

<p align="center">
  <a href="https://github.com/Chaniug/BingDaily/releases/latest"><img src="https://img.shields.io/badge/Download%20APK-GitHub%20Releases-1f883d?style=for-the-badge&logo=android&logoColor=white" alt="Download APK" /></a>
</p>

## ✨ Screenshots

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/today.jpg" alt="Today screen" width="260" /><br/>
      <sub><b>Today · Native portrait feed</b><br/>Titles, random pick & back-to-today shortcut</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/settings.jpg" alt="Settings screen" width="260" /><br/>
      <sub><b>Settings · Home screen by default</b><br/>Material You theme, exact alarm & battery controls</sub>
    </td>
  </tr>
</table>

## 🌟 Highlights

| Feature | Details |
| :--- | :--- |
| 📱 **True native portrait** | Fetches Bing's `_1080x1920.jpg` portrait compositions instead of cropping landscape photos; pixel-exact fit for tall screens with vertical framing bias |
| ⏰ **On-time, zero polling** | Runs directly inside the exact-alarm wake-up window; no periodic background tasks, no resident service, no sound or notification spam |
| 🖼️ **Home screen first** | Defaults to **Home screen only** so your personal lock screen wallpaper is never overwritten |
| 🌏 **Chinese market feed** | Locks `mkt=zh-CN` via `cn.bing.com` for consistent `ZH-CN` images and Chinese descriptions |
| 🛰️ **Multiple sources & categories** | Three keyless, China-reachable sources: Bing Daily, NASA APOD, and Unsplash Picks. **Bing Daily stays as one complete collection**; fine-grained categories apply only to the other sources, and auto change follows the active selection |
| 🖼️ **16-day gallery + quick reset** | Browse the last 16 days and apply selectively; one tap on "Back to today's latest" restores the newest image of the active source |
| 🔒 **Minimal & private** | MIT licensed, no photo/gallery permissions, static wallpaper API (`setStream`), offline rotation from cached originals |

## ⬇️ Download

Grab the latest `BingDaily-vX.Y.Z.apk` from [**GitHub Releases**](https://github.com/Chaniug/BingDaily/releases/latest).

- **Android 8.0 (API 26)+** required.
- Official Releases signed with the project's release key can be updated in place. Mixing them with a local Debug-signed build requires uninstalling first due to signature mismatch.

<details>
<summary><b>🔍 How native portrait images work</b></summary>

Bing's standard homepage endpoint serves landscape images by default. Verified behavior:

1. Metadata: `https://cn.bing.com/HPImageArchive.aspx?format=js&idx=0&n=8&mkt=zh-CN&setlang=zh-Hans` (max `n=8` per page; `idx=0` + `idx=8` merged into a 16-day gallery).
2. Portrait URL: append `_1080x1920.jpg` to `urlbase` to get an official portrait composition (`_1440x2560` etc. do not exist).
3. Fallbacks: falls back to `_UHD.jpg` if a portrait is missing, and falls back to private cached images (up to 40) when offline.

</details>

<details>
<summary><b>🔐 Permissions & OEM background settings (Honor / Xiaomi / etc.)</b></summary>

5 permissions declared: `INTERNET`, `ACCESS_NETWORK_STATE`, `SET_WALLPAPER`, `SCHEDULE_EXACT_ALARM`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. No gallery/storage access and no persistent foreground notification.

**OEM tip (verified on Honor MagicOS)**: OEM "Auto manage" battery modes may perform a full `Force Stop` in the background, which **cancels scheduled alarms**. To ensure daily delivery:

1. In system **App launch management / Startup manager**, switch this app to **Manual management** and enable **Auto-start** and **Run in background**.
2. Enable **Exact alarm** and set battery usage to **Unrestricted** from the app's Settings card.

Swiping the app away from recents is totally fine afterwards (the alarm wakes it up cold). Avoid manually tapping **Force Stop** in system app info, which revokes alarm scheduling until you reopen the app.

</details>

<details>
<summary><b>🛠️ Build, CI & Signing</b></summary>

Stack: Kotlin 2.5.0 · AGP 9.5.3 · Gradle 9.9.4 · Compose Material 3. Requires **JDK 17–25** and Android SDK **Platform 37**.

```bash
./gradlew :app:assembleRelease :app:testDebugUnitTest :app:lintDebug
```

- `ci.yml` runs `assembleDebug`, `testDebugUnitTest`, and `lintDebug` on every push/PR.
- `release.yml` builds signed release APKs via manual workflow dispatch or `v*` tags, publishing a GitHub Release with changelog highlights and SHA-256 checksums.
- Signing secrets (optional, falls back to debug signing): `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.

</details>

## 📜 License & Copyright

- Source code is released under the [MIT License](LICENSE) (see [NOTICE](NOTICE)).
- Wallpaper images come from Microsoft Bing, NASA APOD (photographer credits displayed in-app), and Unsplash (Unsplash License). They are **not** covered by MIT and are for personal wallpaper use only — see [NOTICE](NOTICE). No images are bundled in this repo or APK. Unofficial project, not affiliated with Microsoft.
