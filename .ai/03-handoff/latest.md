# 最新接力状态（2027-01-01）

## 1. 当前版本

- `main` HEAD：`a0aa72a`
- 正式 Release：**`v1.2.0`**（versionCode 3），tag 指向 `a0aa72a`
- Release 地址：https://github.com/Chaniug/BingDaily/releases/tag/v1.2.0
- APK：`BingDaily-v1.2.0.apk`，16.69 MB，SHA-256 `419e1c913a92c73410b835ba526e3f11aec22934395666d4f266f644d00cf3f6`
- CI（53079373723）：`assembleDebug` / `testDebugUnitTest` / `lintDebug` 全部通过
- Release workflow（53079583249）：单测、签名出包、Artifact 上传、GitHub Release 发布全部成功

## 2. 本轮已完成

1. **离线缓存 Bug 修复**：断网到点不再把「今天」标记为已换，缓存仅临时展示并始终返回 `RetryLater`；补偿任务改 `REPLACE`；回前台补一次日期补偿。回归测试 `WallpaperActionsOfflineTest` 已覆盖。
2. **国内免费高速多图源**：必应中国区（完整分类不动）+ NASA APOD 新接口（天文细节分类）+ Unsplash 精选 24 张（摄影细节分类）。实测数据见 `02-docs/data-sources.md`。
3. **架构与 UI**：统一 `WallpaperItem` / `WallpaperSource` 抽象与源前缀缓存 key；今日页图源与细节分类 Chips；设置页状态卡片；中英文文案、`NOTICE`、README、CHANGELOG 同步。
4. **.ai 文档体系**：按记忆 / 文档 / 接力分篇建立并持续更新。

## 3. 下一步（如需继续）

- 真机验证 v1.2.0 的「00:15 断网 → 7 点联网自动补换」场景及 NASA / Unsplash 分类切换体验。
- 若需要更多图源，优先考虑「用户自填 Key 的 Pexels / Pixabay」，并先实测国内连通性。
- 未触碰 `rele` 分支；合入时机由用户明确指示。

## 4. 注意事项

- 本地无 Android SDK，编译与出包一律以 GitHub Actions 为准。
- 首次升级到 1.2.0 后，因缓存 key 加图源前缀，已下载过的必应图会重新下载一次，属预期行为。
