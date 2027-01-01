# 最新接力状态（2027-01-01）

## 1. 当前版本

- `main` HEAD：`4878dae`（`v1.2.0`，versionCode 3）+ 后续编译修复提交
- 上一个正式 Release：`v1.1.0`（`becd0d9`）

## 2. 本轮已完成

1. **离线缓存 Bug 修复**：断网到点不再把「今天」标记为已换，缓存仅临时展示并始终返回 `RetryLater`；补偿任务改 `REPLACE`；回前台补一次日期补偿。回归测试 `WallpaperActionsOfflineTest` 已覆盖。
2. **国内免费高速多图源**：必应中国区（完整分类不动）+ NASA APOD 新接口（天文细节分类）+ Unsplash 精选 24 张（摄影细节分类）。实测数据见 `02-docs/data-sources.md`。
3. **架构与 UI**：统一 `WallpaperItem` / `WallpaperSource` 抽象与源前缀缓存 key；今日页图源与细节分类 Chips；设置页状态卡片；中英文文案、`NOTICE`、README、CHANGELOG 同步。
4. **.ai 文档体系**：按记忆 / 文档 / 接力分篇建立。

## 3. 待办

- 确认 `ci.yml` 三项检查全部通过（assembleDebug / testDebugUnitTest / lintDebug）。
- CI 通过后推送 `v1.2.0` tag 触发 `release.yml` 出签名 APK 并发布 GitHub Release。
- Release 完成后在本文件补记 tag、Release URL 与结果。

## 4. 注意事项

- 未触碰 `rele` 分支。
- 本地无 Android SDK，编译与出包一律以 GitHub Actions 为准。
