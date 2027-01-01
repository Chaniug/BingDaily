package io.github.chaniug.bingdaily.wallpaper

import android.content.Context
import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.AppSettingsStore
import io.github.chaniug.bingdaily.data.CacheStore
import io.github.chaniug.bingdaily.data.DefaultCacheStore
import io.github.chaniug.bingdaily.data.SettingsRepository
import io.github.chaniug.bingdaily.data.SourceRouter
import io.github.chaniug.bingdaily.data.WallpaperItem
import io.github.chaniug.bingdaily.data.WallpaperSource
import io.github.chaniug.bingdaily.work.SchedulePlanner
import java.io.File
import java.io.IOException
import java.time.LocalTime
import java.time.ZoneId

sealed class AutoTaskResult {
    data object Success : AutoTaskResult()
    data object SkippedAlreadyApplied : AutoTaskResult()
    data object RetryLater : AutoTaskResult()
}

enum class AutoRunMode {
    /** 精确闹钟到点触发：只要自动开关开启就换，不被「今天手动换过壁纸」拦截 */
    SCHEDULED_ALARM,

    /** 补漏 / 失败重试 / 开 App 补偿：今天已换过或未到设定时间则跳过，避免重复覆盖 */
    CATCH_UP,

    /** 显式强制执行：不检查开关与日期 */
    FORCE,
}

class WallpaperActions(
    private val settingsRepo: AppSettingsStore,
    private val source: WallpaperSource,
    private val applier: WallpaperApplyEngine,
    private val cacheStore: CacheStore,
    private val todayProvider: () -> String = { SchedulePlanner.todayString() },
    private val nowProvider: () -> LocalTime = { LocalTime.now(ZoneId.systemDefault()) },
) {
    companion object {
        fun fromContext(context: Context): WallpaperActions = WallpaperActions(
            settingsRepo = SettingsRepository(context),
            source = SourceRouter(),
            applier = WallpaperApplier(context),
            cacheStore = DefaultCacheStore(context),
        )
    }

    suspend fun applySpecific(item: WallpaperItem) {
        applyItem(item, settingsRepo.current(), todayProvider())
    }

    /** 一键回到当前图源的最新（必应则为今日第 1 张）并立即设为壁纸 */
    suspend fun applyTodayLatest(): WallpaperItem {
        val settings = settingsRepo.current()
        val latest = source.fetchPool(settings, limit = 1).firstOrNull()
            ?: throw IOException("No wallpaper available")
        applyItem(latest, settings, todayProvider())
        return latest
    }

    /** 随机换一张；网络不可用时自动回退到本地已缓存的原图，保证离线也能换。返回应用后的标识。 */
    suspend fun randomAndApply(avoidKey: String? = null): String {
        val settings = settingsRepo.current()
        val exclude = avoidKey ?: settings.lastAppliedKey
        val pool = runCatching { source.fetchPool(settings, limit = 16) }.getOrDefault(emptyList())
        val candidates = pool.filter { it.key != exclude }.ifEmpty { pool }
        val chosen = candidates.randomOrNull()
        if (chosen != null) {
            applyItem(chosen, settings, todayProvider())
            return chosen.key
        }

        val cached = cacheStore.findOtherCachedFile(exclude)
            ?: throw IOException("Offline and no cached wallpaper available")
        applier.applyFromFile(cached, settings.target, settings.verticalBias)
        return cached.nameWithoutExtension
    }

    suspend fun runAutoTask(mode: AutoRunMode): AutoTaskResult {
        val settings = settingsRepo.current()
        val today = todayProvider()

        when (mode) {
            AutoRunMode.SCHEDULED_ALARM -> {
                if (!settings.autoChangeEnabled) return AutoTaskResult.SkippedAlreadyApplied
            }
            AutoRunMode.CATCH_UP -> {
                if (settings.lastAppliedDate == today) return AutoTaskResult.SkippedAlreadyApplied
                if (!settings.autoChangeEnabled) return AutoTaskResult.SkippedAlreadyApplied
                if (!SchedulePlanner.shouldCompensateToday(
                        lastAppliedDate = settings.lastAppliedDate,
                        today = today,
                        nowLocalTime = nowProvider(),
                        targetHour = settings.hour,
                        targetMinute = settings.minute,
                    )
                ) {
                    return AutoTaskResult.SkippedAlreadyApplied
                }
            }
            AutoRunMode.FORCE -> Unit
        }

        return try {
            val pool = source.fetchPool(settings, limit = 16)
            val chosen = if (settings.randomMode) {
                pool.filter { it.key != settings.lastAppliedKey }.ifEmpty { pool }.randomOrNull()
            } else {
                pool.firstOrNull()
            } ?: return AutoTaskResult.RetryLater

            applyItem(chosen, settings, today)
            AutoTaskResult.Success
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // 离线缓存兜底只作临时展示：绝不写入 lastAppliedDate，否则当日联网后
            // 会被 CATCH_UP / shouldCompensateToday 误判为「今天已换」而永久漏换真图。
            if (settings.autoChangeEnabled) {
                cacheStore.findOtherCachedFile(settings.lastAppliedKey)?.let { cached ->
                    runCatching {
                        applier.applyFromFile(cached, settings.target, settings.verticalBias)
                    }
                }
            }
            // 必须返回 RetryLater，让精确闹钟接收器排上带网络约束的一次性补偿任务
            AutoTaskResult.RetryLater
        }
    }

    /** 打开应用时的日期补偿检查：若今天还没换且已过设定时间，补换今日壁纸 */
    suspend fun runStartupCatchUpIfNeeded(): Boolean {
        val settings = settingsRepo.current()
        if (!settings.autoChangeEnabled) return false
        val need = SchedulePlanner.shouldCompensateToday(
            lastAppliedDate = settings.lastAppliedDate,
            today = todayProvider(),
            nowLocalTime = nowProvider(),
            targetHour = settings.hour,
            targetMinute = settings.minute,
        )
        if (!need) return false
        return runAutoTask(AutoRunMode.CATCH_UP) is AutoTaskResult.Success
    }

    private suspend fun applyItem(item: WallpaperItem, settings: AppSettings, date: String) {
        val cachedFile = cacheStore.fileForKey(item.key)
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            applier.applyFromFile(cachedFile, settings.target, settings.verticalBias)
        } else {
            val downloaded = source.download(item)
            applier.applyFromBytes(item.key, downloaded.bytes, settings)
        }
        settingsRepo.recordApplied(item.key, date)
    }
}
