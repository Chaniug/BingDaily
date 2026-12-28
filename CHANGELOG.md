# Changelog

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/) 规范。

## [1.1.0] - 2026-12-28

### ✨ 新增

- 全新重设计应用图标「双生叠境」：青蓝与紫罗兰两枚半透明玻璃圆对称交叠、透镜区域自然混色，矢量原生绘制，包含独立背景层、前景层与 Material You 双环单色剪影层，四周安全留白充足。
- 新增「回到今日最新壁纸」一键按钮：浏览或换用往日旧图后，一键切回并应用必应当日第 1 张。
- 设置页新增「后台准点与省电白名单」状态卡片：实时显示精确闹钟权限与电池白名单状态并一键跳转授权。
- 新增开机完成与应用覆盖更新后自动恢复定时调度（`ScheduleRestoreReceiver`）。

### ⚡ 变更

- 定时调度升级为「精确闹钟窗口内直跑」：到点在系统唤醒窗口内直接完成下载与换壁纸，移除周期轮询、平时零后台驻留；仅超时或网络失败时才落入一次性 WorkManager 补偿任务。
- 应用位置默认值改为「仅桌面」（不破坏用户原有锁屏壁纸）。
- 必应接口显式锁定 `mkt=zh-CN&setlang=zh-Hans`，稳定获取中文标题与 `ZH-CN` 竖版壁纸。
- 升级构建链至 Gradle 9.9.4 / AGP 9.5.3 / Kotlin 2.5.0，`compileSdk` 与 `targetSdk` 升级至 37（兼容 Android 17，含自适应图标 `<monochrome>` 适配）。

### 🐛 修复

- 修复到点闹钟可能被「今天已手动换过壁纸」日期判重提前跳过的问题：区分闹钟准点触发（仅受总开关控制）与补漏/重试任务（保留日期判重）。
- 修复无精确闹钟权限场景下的异常风险：检查权限并自动降级唤醒，按钮跳转增加国产 ROM 兼容兜底。

### 📝 工程与文档

- 全面翻新 README（新增图标 Banner、徽章、真机截图、折叠说明）与英文版 `README_EN.md` 同步，补充国产 ROM 定时设置指南。
- `LICENSE` 恢复标准 MIT 模板以便 GitHub 正确识别许可，图片版权附加声明移入 `NOTICE`。
- 升级 Release 自动生成说明模板（更新亮点 + 安装提示 + SHA-256 校验值），CI `setup-java` 升级至 v5。

## [1.0.0] - 2026-12-27

- Initial open-source release (MIT License).
- Fetch Bing daily images from `cn.bing.com` archive API (pages `idx=0` and `idx=8`, up to 16 days merged and deduplicated).
- Native portrait wallpaper support via `_1080x1920.jpg` with automatic `_UHD.jpg` fallback.
- Pixel-exact center crop to device screen ratio with adjustable vertical framing bias.
- Static wallpaper mode (`WallpaperManager.setStream`) with Home / Lock / Both target options.
- Daily scheduled task plus catch-up and offline cached-image fallback.
- 16-day gallery, random pick, Material 3 dynamic color theme, Chinese and English localization.
