# 架构说明

## 1. 分层结构

```
ui/         MainScreen.kt（Compose 图源/分类 Chips、图库、设置）、MainViewModel.kt
wallpaper/  WallpaperActions.kt（换壁纸业务编排）、WallpaperApplier.kt（裁剪与写入、缓存）
work/       ExactAlarmScheduler / ExactAlarmReceiver / ScheduleRestoreReceiver
            WorkScheduler / DailyWallpaperWorker / SchedulePlanner
data/       WallpaperItem.kt（统一模型与分类）、WallpaperSource.kt（源接口与路由）
            ImageDownloader.kt（BingRepository）、NasaApodRepository.kt
            UnsplashCatalogRepository.kt、ImageHttp.kt、SettingsRepository.kt
```

## 2. 关键抽象（1.2.0 引入）

| 接口 | 作用 | 默认实现 |
| :--- | :--- | :--- |
| `WallpaperSource` | `fetchPool(settings, limit)` / `download(item)` | `SourceRouter`（按 `settings.selectedSource` 分发） |
| `AppSettingsStore` | `current()` / `recordApplied()` | `SettingsRepository`（DataStore） |
| `CacheStore` | `fileForKey()` / `findOtherCachedFile()` | `DefaultCacheStore` → `WallpaperCache` |
| `WallpaperApplyEngine` | `applyFromBytes()` / `applyFromFile()` | `WallpaperApplier` |

`WallpaperActions` 仅依赖这四个接口，可用纯 JVM Fake 实现做回归测试（见 `WallpaperActionsOfflineTest`）。

## 3. 添加新图源的步骤

1. 在 `SourceId` 增加枚举项与 `prefValue`，在 `WallpaperCategories.categoriesFor()` 增加细节分类（如需要）。
2. 新增 `XxxRepository`，产出 `WallpaperItem`，`key` 必须以 `"${source.prefValue}:"` 开头。
3. 在 `SourceRouter.fetchPool()` 与 `download()` 中接入。
4. UI 增加图源标签与分类标签（中英文 `strings.xml`），`NOTICE` 与关于页补版权说明。
5. 补纯函数解析/分类单元测试与端到端行为测试。
