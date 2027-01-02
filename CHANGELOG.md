# Changelog

本项目遵循 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.0.0/) 规范。

## [1.2.2] - 2027-01-02

### 🎨 界面

- **动态取色主题**：整套界面配色从当前壁纸实时提取（Palette 色板），每天壁纸更新后界面自动换上壁纸的色调；画廊里选中历史图也会即时切换到对应色调；取色结果持久化，冷启动直接进入上次色调，无闪变；取色失败自动回退系统主题。
- 今日页排版精修：图源 Chip 选中态改为实心主色并加粗，分类行增加「分类 · 图源」前缀标题形成两级层级；壁纸大图加高至 360dp，标题与版权覆盖在图卡底部渐变遮罩上；「回到今日 / 刷新」收进画廊标题行，按钮区只保留两个主按钮；画廊缩略图放大至 92×162。

### 🐛 修复

- 补声明 `RECEIVE_BOOT_COMPLETED` 权限：修复手机重启后每日自动更换闹钟不恢复的问题（此前开机广播被系统静默丢弃，需打开 App 才会重排）。

## [1.2.1] - 2027-01-01

### 🖼️ 画质

- **Unsplash 图源高清化**：下载分辨率从 1080×1920（q85）提升至 1440×3168（q88，约 1.15 倍超采样），主流长屏手机裁切后为纯缩小，彻底消除 16%~44% 放大发糊；预览小图同步提升至 900px。
- **NASA 图库低清过滤**：APOD 档案原图分辨率参差，现通过 HTTP Range 请求仅拉取图片头部解析像素尺寸（支持 JPEG/PNG/WebP），自动剔除最短边不足 1080px 的老图；探测失败时保守保留，避免图库为空。

### 📦 体积

- Release 构建启用 R8 全量混淆与资源收缩，并将语言资源裁剪至中英文：安装包体积从 **16.65 MB 降至 2.21 MB（-87%）**，GitHub Actions 出包同步生效。

## [1.2.0] - 2027-01-01

### ✨ 新增

- 新增两个免 Key、国内直连高速图源：**NASA 天文每日一图**（APOD 新接口，含星云深空 / 行星月球 / 流星彗星 / 火箭航天 / 地球景观细节分类）与 **Unsplash 精选摄影**（24 张实测精选、按日期轮换，含山川湖泊 / 森林秘境 / 星空宇宙 / 城市建筑 / 动物植物 / 海洋海岸细节分类）。
- 今日页新增「图源与分类」选择栏：切换图源即切换自动换壁纸来源；**「每日必应壁纸」始终保持一个完整分类，不做任何细分**，细节分类仅作用于其他图源。
- 所有图源缓存 key 统一加图源前缀，避免多源文件名与判重冲突；NASA 摄影师署名与 Unsplash 许可说明在图库与 `NOTICE` 中展示。

### 🐛 修复

- 修复断网到点时旧缓存兜底把「今天」误标为已换壁纸，导致 7 点联网后永久漏换当日真图的问题：缓存图仅作临时展示，不再写入 `lastAppliedDate`，且始终返回 `RetryLater` 触发联网补偿。
- 一次性补偿任务策略由 `KEEP` 改为 `REPLACE`，避免旧挂起任务占坑；回到 App 前台也会执行联网后的日期补偿。

### 📝 工程与文档

- 抽象统一 `WallpaperItem` / `WallpaperSource` / `AppSettingsStore` / `CacheStore` / `WallpaperApplyEngine`，对数据层与关键行为补充纯 JVM 单元测试。
- 更新中英文文案、`NOTICE` 版权说明与 README 图源介绍；版本升至 `1.2.0`（versionCode 3）。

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
