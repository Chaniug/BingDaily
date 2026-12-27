package io.github.chaniug.bingdaily.work

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

object SchedulePlanner {
    const val PERIOD_MILLIS: Long = 24L * 60 * 60 * 1000

    /** 计算距离下一个「每天 hour:minute」的毫秒数（严格大于当前时间，避免立刻触发） */
    fun delayUntilNextRunMillis(
        now: Instant,
        zone: ZoneId,
        hour: Int,
        minute: Int,
    ): Long {
        val current = ZonedDateTime.ofInstant(now, zone)
        val targetTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        var next = current.toLocalDate().atTime(targetTime).atZone(zone)
        if (!next.toInstant().isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next).toMillis().coerceAtLeast(1_000L)
    }

    /**
     * 日期补偿判断：今天还没换过壁纸，且当前时间已经超过设定更新时间，则立即补换。
     */
    fun shouldCompensateToday(
        lastAppliedDate: String,
        today: String,
        nowLocalTime: LocalTime,
        targetHour: Int,
        targetMinute: Int,
    ): Boolean {
        if (lastAppliedDate == today) return false
        val target = LocalTime.of(targetHour.coerceIn(0, 23), targetMinute.coerceIn(0, 59))
        return !nowLocalTime.isBefore(target)
    }

    fun formatTime(hour: Int, minute: Int): String =
        "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun todayString(zone: ZoneId = ZoneId.systemDefault()): String =
        LocalDate.now(zone).toString()
}
