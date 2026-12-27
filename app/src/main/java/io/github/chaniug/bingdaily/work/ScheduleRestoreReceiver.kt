package io.github.chaniug.bingdaily.work

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.chaniug.bingdaily.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 开机完成 / 应用覆盖更新后自动恢复定时任务（精确闹钟与周期巡检），
 * 避免重装或重启后必须手动开关一次「每日自动更换」才恢复调度。
 */
class ScheduleRestoreReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val appContext = context.applicationContext
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(8_000L) {
                    val settings = SettingsRepository(appContext).current()
                    WorkScheduler.applySchedule(
                        context = appContext,
                        enabled = settings.autoChangeEnabled,
                        hour = settings.hour,
                        minute = settings.minute,
                        wifiOnly = settings.wifiOnly,
                    )
                }
            } catch (_: Exception) {
                // 恢复失败时由下次启动 App 或周期任务兜底
            } finally {
                pendingResult.finish()
            }
        }
    }
}
