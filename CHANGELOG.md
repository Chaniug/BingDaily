# Changelog

## 1.0.0 (2026-12-27)

- Initial open-source release (MIT License).
- Fetch Bing daily images from `cn.bing.com` archive API (pages `idx=0` and `idx=8`, up to 16 days merged and deduplicated).
- Native portrait wallpaper support via `_1080x1920.jpg` with automatic `_UHD.jpg` fallback.
- Pixel-exact center crop to device screen ratio with adjustable vertical framing bias.
- Static wallpaper mode (`WallpaperManager.setStream`) with Home / Lock / Both target options.
- Daily scheduled WorkManager task aligned to user-defined time of day, plus date-based catch-up on app launch and offline cached-image fallback.
- 16-day gallery with subtle selection motion, quick apply and random pick (excluding current).
- Material 3 dynamic color theme, Chinese and English localization.
