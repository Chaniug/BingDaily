package io.github.chaniug.bingdaily.wallpaper

import android.content.Context
import io.github.chaniug.bingdaily.data.AppSettings
import io.github.chaniug.bingdaily.data.BingImage
import io.github.chaniug.bingdaily.data.BingRepository
import io.github.chaniug.bingdaily.data.SettingsRepository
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
    private val context: Context,
    private val settingsRepo: SettingsRepository = SettingsRepository(context),
    private val bingRepo: BingRepository = BingRepository(),
    private val applier: WallpaperApplier = WallpaperApplier(context),
) {
    suspend fun applySpecific(image: BingImage) {
        applyImage(image, settingsRepo.current(), SchedulePlanner.todayString())
    }

    /** 一键回到今日最新：拉取必应今日第 1 张并立即设为壁纸 */
    suspend fun applyTodayLatest(): BingImage {
        val todayImage = bingRepo.fetchRecent(1).firstOrNull()
            ?: throw IOException("No Bing image available for today")
        applySpecific(todayImage)
        return todayImage
    }

    /** 随机换一张；网络不可用时自动回退到本地已缓存的原图，保证离线也能换。返回应用后的标识。 */
    suspend fun randomAndApply(avoidKey: String? = null): String {
        val settings = settingsRepo.current()
        val exclude = avoidKey ?: settings.lastAppliedKey
        val pool = runCatching { bingRepo.fetchRecent(16) }.getOrDefault(emptyList())
        val candidates = pool.filter { it.key != exclude }.ifEmpty { pool }
        val chosen = candidates.randomOrNull()
        if (chosen != null) {
            applyImage(chosen, settings, SchedulePlanner.todayString())
            return chosen.key
        }

        val cached = WallpaperCache.findOtherCachedFile(context, exclude)
            ?: throw IOException("Offline and no cached wallpaper available")
        applier.applyFromFile(cached, settings.target, settings.verticalBias)
        return cached.nameWithoutExtension
    }

    suspend fun runAutoTask(mode: AutoRunMode): AutoTaskResult {
        val settings = settingsRepo.current()
        val today = SchedulePlanner.todayString()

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
                        nowLocalTime = LocalTime.now(ZoneId.systemDefault()),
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
            val pool = bingRepo.fetchRecent(16)
            val chosen = if (settings.randomMode) {
                pool.filter { it.key != settings.lastAppliedKey }.ifEmpty { pool }.randomOrNull()
            } else {
                pool.firstOrNull()
            } ?: return AutoTaskResult.RetryLater

            applyImage(chosen, settings, today)
            AutoTaskResult.Success
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // 网络失败时尝试用本地缓存换一张，避免当天完全断更
            val cached: File? = WallpaperCache.findOtherCachedFile(context, settings.lastAppliedKey)
            if (cached != null && settings.autoChangeEnabled) {
                try {
                    applier.applyFromFile(cached, settings.target, settings.verticalBias)
                    settingsRepo.recordApplied(cached.nameWithoutExtension, today)
                    AutoTaskResult.Success
                } catch (_: Exception) {
                    AutoTaskResult.RetryLater
                }
            } else {
                AutoTaskResult.RetryLater
            }
        }
    }

    /** 打开应用时的日期补偿检查：若今天还没换且已过设定时间，补换今日壁纸 */
    suspend fun runStartupCatchUpIfNeeded(): Boolean {
        val settings = settingsRepo.current()
        if (!settings.autoChangeEnabled) return false
        val need = SchedulePlanner.shouldCompensateToday(
            lastAppliedDate = settings.lastAppliedDate,
            today = SchedulePlanner.todayString(),
            nowLocalTime = LocalTime.now(ZoneId.systemDefault()),
            targetHour = settings.hour,
            targetMinute = settings.minute,
        )
        if (!need) return false
        return runAutoTask(AutoRunMode.CATCH_UP) is AutoTaskResult.Success
    }

    private suspend fun applyImage(image: BingImage, settings: AppSettings, date: String) {
        val cachedFile = WallpaperCache.fileForKey(context, image.key)
        if (cachedFile.exists() && cachedFile.length() > 0L) {
            applier.applyFromFile(cachedFile, settings.target, settings.verticalBias)
        } else {
            val downloaded = bingRepo.download(image.urlbase)
            applier.applyFromBytes(image.key, downloaded.bytes, settings)
        }
        settingsRepo.recordApplied(image.key, date)
    }
}
