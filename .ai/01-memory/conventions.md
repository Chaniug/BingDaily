# 项目约束与工作流

## 1. 硬性约束

1. GitHub IP 写入 hosts 并永久保存（已完成，见 `environment.md`）；拉取优先 SSH，失败可改用 CDN 加速地址。
2. 开发前阅读本 `.ai` 目录；推送后及时补充记忆、文档与接力文档。
3. 开发分支为 `main`；**不要擅自合入 `rele`**。
4. 本地只做小测试与静态检查；**APK 出包交给 GitHub Actions**，本地可跑轻量检查与语法核对。
5. `.ai` 文档分篇分章节，避免单文件过长。
6. 等待 GitHub Actions 期间用于整理文档与项目。
7. 最大化开发效率，并行推进互不依赖的工作。

## 2. 发版方式

- push `main` → `ci.yml` 跑 `assembleDebug` / `testDebugUnitTest` / `lintDebug`。
- 打 tag `vX.Y.Z` 并 push → `release.yml` 跑单测、构建签名 Release APK、创建 GitHub Release（含自动更新说明与 SHA-256）。
- 也可在 Actions 手动触发 `Build APK / Release`（`workflow_dispatch`）只产出 Artifact。
- 版本号在 `app/build.gradle.kts` 中同步更新 `versionCode` 与 `versionName`。

## 3. 代码与设计约定

- **每日必应壁纸始终保持一个完整分类，不做细分**；细节分类只作用于 NASA / Unsplash。
- 图源必须免 Key、国内直连且速度快；新增图源先做实测再接入。
- 保持「零后台驻留」设计：精确闹钟窗口内直跑，仅在失败/超时/关机错过时使用一次性补偿任务。
- `WallpaperCache` 的 key 统一带图源前缀（`bing:` / `nasa:` / `unsplash:`），防止跨源撞文件名与判重。
- 所有图片版权与署名在应用内与 `NOTICE` 中说明；仓库与安装包不内置任何壁纸图。
