package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.AppSettingsStore
import io.github.chaniug.bingdaily.data.CacheStore
import io.github.chaniug.bingdaily.data.DownloadedBytes
import io.github.chaniug.bingdaily.data.SourceId
import io.github.chaniug.bingdaily.data.WallpaperCategories
import io.github.chaniug.bingdaily.data.WallpaperItem
import io.github.chaniug.bingdaily.data.WallpaperSource
import io.github.chaniug.bingdaily.data.WallpaperTarget
import io.github.chaniug.bingdaily.wallpaper.AutoRunMode
import io.github.chaniug.bingdaily.wallpaper.AutoTaskResult
import io.github.chaniug.bingdaily.wallpaper.CacheStore
import io.github.chaniug.bingdaily.wallpaper.WallpaperActions
import io.github.chaniug.bingdaily.wallpaper.WallpaperApplyEngine
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.time.LocalTime

/**
 * 回归测试：00:15 断网时使用旧缓存兜底，不能把「今天」标记成已换，
 * 否则早上联网后会被日期判重永久跳过，壁纸一直是旧图。
 */
class WallpaperActionsOfflineTest {

    private class FakeSettings(
        var settings: AppSettings,
        val applied: MutableList<Pair<String, String>> = mutableListOf(),
    ) : AppSettingsStore {
        override suspend fun current(): AppSettings = settings
        override suspend fun recordApplied(key: String, date: String) {
            applied += key to date
            settings = settings.copy(lastAppliedKey = key, lastAppliedDate = date)
        }
    }

    private class FakeSource(
        var online: Boolean,
        var pool: List<WallpaperItem>,
        val downloads: MutableList<String> = mutableListOf(),
    ) : WallpaperSource {
        override suspend fun fetchPool(settings: AppSettings, limit: Int): List<WallpaperItem> {
            if (!online) throw IOException("offline")
            return pool.take(limit)
        }
        override suspend fun download(item: WallpaperItem): DownloadedBytes {
            downloads += item.key
            return DownloadedBytes(byteArrayOf(1, 2, 3), item.previewUrl, false)
        }
    }

    private class FakeApplier(
        val appliedFromCache: MutableList<String> = mutableListOf(),
        val appliedFromBytes: MutableList<String> = mutableListOf(),
    ) : WallpaperApplyEngine {
        override suspend fun applyFromBytes(key: String, rawBytes: ByteArray, settings: AppSettings): File {
            appliedFromBytes += key
            return File("/tmp/$key.jpg")
        }
        override suspend fun applyFromFile(imageFile: File, target: WallpaperTarget, verticalBias: Float) {
            appliedFromCache += imageFile.name
        }
    }

    private class FakeCache(
        private val cachedFile: File?,
        val fileRequests: MutableList<String> = mutableListOf(),
    ) : CacheStore {
        override fun fileForKey(key: String): File {
            fileRequests += key
            return File("/nonexistent/$key.jpg")
        }
        override fun findOtherCachedFile(excludeKey: String): File? = cachedFile
    }

    private fun item(key: String, date: String): WallpaperItem = WallpaperItem(
        source = SourceId.BING,
        key = key,
        date = date,
        title = date,
        previewUrl = "https://img.test/$key.jpg",
        downloadUrls = listOf("https://img.test/$key.jpg"),
    )

    @Test
    fun offlineCacheFallbackMustNotBlockOnlineCatchUp() = runBlocking {
        val settings = FakeSettings(
            AppSettings(autoChangeEnabled = true, hour = 0, minute = 15, lastAppliedDate = "2026-12-31"),
        )
        val source = FakeSource(online = false, pool = listOf(item("bing:today", "20270101")))
        val applier = FakeApplier()
        val cache = FakeCache(File("/cache/old_cached.jpg"))
        val actions = WallpaperActions(
            settingsRepo = settings,
            source = source,
            applier = applier,
            cacheStore = cache,
            todayProvider = { "2027-01-01" },
            nowProvider = { LocalTime.of(7, 0) },
        )

        // 00:15 闹钟响时断网：旧缓存临时展示，但必须返回 RetryLater 且不写 lastAppliedDate
        val alarmOutcome = actions.runAutoTask(AutoRunMode.SCHEDULED_ALARM)
        assertEquals(AutoTaskResult.RetryLater, alarmOutcome)
        assertEquals(1, applier.appliedFromCache.size)
        assertTrue(settings.applied.isEmpty())
        assertEquals("2026-12-31", settings.settings.lastAppliedDate)

        // 7 点恢复联网：补偿任务仍应拉取当日真图
        source.online = true
        val catchUpOutcome = actions.runAutoTask(AutoRunMode.CATCH_UP)
        assertEquals(AutoTaskResult.Success, catchUpOutcome)
        assertEquals(listOf("bing:today"), source.downloads)
        assertEquals(listOf("bing:today" to "2027-01-01"), settings.applied)
        assertFalse(cache.fileRequests.isEmpty())
    }

    @Test
    fun startupCatchUpSkipsWhenAlreadyAppliedToday() = runBlocking {
        val settings = FakeSettings(
            AppSettings(autoChangeEnabled = true, hour = 0, minute = 15, lastAppliedDate = "2027-01-01"),
        )
        val source = FakeSource(online = true, pool = listOf(item("bing:today", "20270101")))
        val actions = WallpaperActions(
            settingsRepo = settings,
            source = source,
            applier = FakeApplier(),
            cacheStore = FakeCache(null),
            todayProvider = { "2027-01-01" },
            nowProvider = { LocalTime.of(7, 0) },
        )
        assertFalse(actions.runStartupCatchUpIfNeeded())
        assertTrue(source.downloads.isEmpty())
    }

    @Test
    fun bingRemainsOneWholeCategoryWhileOthersHaveSubcategories() {
        assertTrue(WallpaperCategories.categoriesFor(SourceId.BING).isEmpty())
        assertTrue(WallpaperCategories.categoriesFor(SourceId.NASA).size > 1)
        assertTrue(WallpaperCategories.categoriesFor(SourceId.UNSPLASH).size > 1)
        assertEquals(WallpaperCategories.ALL, AppSettings().categoryFor(SourceId.BING))
    }
}
