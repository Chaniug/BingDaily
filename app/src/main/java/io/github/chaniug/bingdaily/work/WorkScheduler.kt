package io.github.chaniug.bingdaily.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.time.Duration
import java.util.concurrent.TimeUnit

object WorkScheduler {
    const val UNIQUE_DAILY_WORK: String = "bing_daily_wallpaper"
    private const val CATCH_UP_WORK: String = "bing_daily_catchup_once"

    fun applySchedule(context: Context, enabled: Boolean, hour: Int, minute: Int, wifiOnly: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(UNIQUE_DAILY_WORK)
            return
        }
        val delayMs = SchedulePlanner.delayUntilNextRunMillis(
            now = java.time.Instant.now(),
            zone = java.time.ZoneId.systemDefault(),
            hour = hour,
            minute = minute,
        )
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<DailyWallpaperWorker>(
            Duration.ofMillis(SchedulePlanner.PERIOD_MILLIS).toMinutes(),
            TimeUnit.MINUTES,
        )
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .build()

        wm.enqueueUniquePeriodicWork(
            UNIQUE_DAILY_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    /** 安排一次近期补偿任务（比如应用启动时检查，交给系统在网络可用时执行） */
    fun enqueueCatchUpOnce(context: Context, wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<DailyWallpaperWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(DailyWallpaperWorker.KEY_FORCE to false))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            CATCH_UP_WORK,
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
