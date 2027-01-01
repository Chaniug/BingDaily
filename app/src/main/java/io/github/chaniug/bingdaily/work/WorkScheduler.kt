package io.github.chaniug.bingdaily.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

object WorkScheduler {
    // 保留旧常量名仅用于清理老版本遗留的周期巡检任务，新版不再注册任何周期任务。
    private const val LEGACY_PERIODIC_WORK: String = "bing_daily_wallpaper"
    private const val CATCH_UP_WORK: String = "bing_daily_catchup_once"

    /**
     * 极简调度（零周期轮询、零后台空转）：
     * - 仅注册「每天一次」的精确闹钟（无精确权限时由系统 AlarmManager 降级唤醒）；
     * - 主动取消任何历史遗留的周期 WorkManager 任务；
     * - 开启时仅补入一次一次性检查（今天已换则秒跳过，未到设定时间则不抢跑）；
     *   日常定时执行由闹钟窗口内直接完成，失败/超时才会再次落入一次性任务重试。
     */
    fun applySchedule(context: Context, enabled: Boolean, hour: Int, minute: Int, wifiOnly: Boolean) {
        val wm = WorkManager.getInstance(context)
        // 清理历史周期任务，确保零后台周期轮询
        wm.cancelUniqueWork(LEGACY_PERIODIC_WORK)

        if (!enabled) {
            wm.cancelUniqueWork(CATCH_UP_WORK)
            ExactAlarmScheduler.cancel(context)
            return
        }

        ExactAlarmScheduler.scheduleNext(context, hour, minute)
        enqueueCatchUpOnce(context, wifiOnly)
    }

    /** 一次性补偿/失败重试任务（无周期重复，仅在需要时由系统网络约束调度执行） */
    fun enqueueCatchUpOnce(context: Context, wifiOnly: Boolean) {
        val request = OneTimeWorkRequestBuilder<DailyWallpaperWorker>()
            .setConstraints(networkConstraints(wifiOnly))
            .setInputData(
                workDataOf(
                    DailyWallpaperWorker.KEY_FORCE to false,
                    DailyWallpaperWorker.KEY_ONLY_AFTER_TIME to true,
                ),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            CATCH_UP_WORK,
            // 用 REPLACE 避免旧的挂起/失败补偿任务占坑，确保断网恢复后能重新排上
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun networkConstraints(wifiOnly: Boolean): Constraints =
        Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
}
