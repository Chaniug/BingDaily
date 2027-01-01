package io.github.chaniug.bingdaily.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.chaniug.bingdaily.data.SettingsRepository
import io.github.chaniug.bingdaily.wallpaper.AutoRunMode
import io.github.chaniug.bingdaily.wallpaper.AutoTaskResult
import io.github.chaniug.bingdaily.wallpaper.WallpaperActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 精确闹钟唤醒接收器（极简直跑模式）：
 * 闹钟响起时系统已授予临时后台运行窗口，直接在窗口内完成「下载 + 换壁纸」（正常 1~3 秒），
 * 不再转手塞给 WorkManager 排队（避免写任务库与二次调度延迟），干完即睡、零后台驻留。
 * 仅在超时、慢网或下载失败时，才交给一次性 WorkManager 任务在联网后补跑。
 */
class ExactAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ExactAlarmScheduler.ACTION_EXACT_ALARM) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = SettingsRepository(appContext).current()
                if (settings.autoChangeEnabled) {
                    // 1. 先把下一次闹钟排上，保证调度链条不断
                    ExactAlarmScheduler.scheduleNext(appContext, settings.hour, settings.minute)
                    // 2. 在 8 秒广播预算内直接执行换壁纸（今天已换过会自动跳过）
                    val outcome = withTimeoutOrNull(8_000L) {
                        WallpaperActions.fromContext(appContext).runAutoTask(AutoRunMode.SCHEDULED_ALARM)
                    }
                    // 3. 超时未完成或返回需要重试时，才启用一次性补偿任务兜底
                    if (outcome == null || outcome == AutoTaskResult.RetryLater) {
                        WorkScheduler.enqueueCatchUpOnce(appContext, settings.wifiOnly)
                    }
                }
            } catch (_: Exception) {
                // 兜底失败静默结束，次日闹钟仍会正常触发
            } finally {
                pendingResult.finish()
            }
        }
    }
}
