package io.github.chaniug.bingdaily.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object ExactAlarmScheduler {
    const val ACTION_EXACT_ALARM: String = "io.github.chaniug.bingdaily.action.EXACT_ALARM"
    private const val REQUEST_CODE: Int = 1001

    fun canScheduleExact(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return try {
            am.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 安排下一次「每天 hour:minute」的唤醒。
     * 返回 true 表示使用精确闹钟（setExactAndAllowWhileIdle），
     * 返回 false 表示权限未授予或不可用，已降级为非精确唤醒（setAndAllowWhileIdle）。
     */
    fun scheduleNext(context: Context, hour: Int, minute: Int): Boolean {
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        // 直接用目标时刻的精确 epochMilli，避免 now+delay 累加产生毫秒零头（如 06:59:59.999 提前触发）
        val nowInstant = Instant.now()
        val zone = ZoneId.systemDefault()
        var next = LocalDate.now(zone).atTime(LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))).atZone(zone)
        if (!next.toInstant().isAfter(nowInstant)) {
            next = next.plusDays(1)
        }
        val triggerAt = next.toInstant().toEpochMilli()
        val pendingIntent = buildPendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return false

        if (canScheduleExact(context)) {
            try {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
                return true
            } catch (_: SecurityException) {
                // 权限状态切换瞬间部分 ROM 可能抛 SecurityException，落入下方降级分支
            }
        }

        return try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            false
        } catch (_: Exception) {
            false
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(context, PendingIntent.FLAG_NO_CREATE) ?: return
        am.cancel(pi)
        pi.cancel()
    }

    private fun buildPendingIntent(context: Context, flags: Int): PendingIntent? {
        return try {
            val intent = Intent(context, ExactAlarmReceiver::class.java).apply {
                action = ACTION_EXACT_ALARM
            }
            PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                flags or PendingIntent.FLAG_IMMUTABLE,
            )
        } catch (_: Exception) {
            null
        }
    }
}
