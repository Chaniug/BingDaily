package io.github.chaniug.bingdaily

import io.github.chaniug.bingdaily.work.SchedulePlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

class SchedulePlannerTest {
    private val utc = ZoneId.of("UTC")

    @Test
    fun beforeTargetTimeRunsLaterToday() {
        val now = Instant.parse("2026-12-27T06:00:00Z")
        val delay = SchedulePlanner.delayUntilNextRunMillis(now, utc, hour = 7, minute = 0)
        assertEquals(60L * 60 * 1000, delay)
    }

    @Test
    fun afterTargetTimeRollsToTomorrow() {
        val now = Instant.parse("2026-12-27T08:00:00Z")
        val delay = SchedulePlanner.delayUntilNextRunMillis(now, utc, hour = 7, minute = 0)
        assertEquals(23L * 60 * 60 * 1000, delay)
    }

    @Test
    fun acrossMidnightCalculatesRemainingHours() {
        val now = Instant.parse("2026-12-27T23:30:00Z")
        val delay = SchedulePlanner.delayUntilNextRunMillis(now, utc, hour = 7, minute = 30)
        assertEquals(8L * 60 * 60 * 1000, delay)
    }

    @Test
    fun compensatesOnlyWhenMissedAndPastTargetTime() {
        val targetH = 7
        val targetM = 0
        assertTrue(
            SchedulePlanner.shouldCompensateToday(
                lastAppliedDate = "2026-12-26",
                today = "2026-12-27",
                nowLocalTime = LocalTime.of(12, 0),
                targetHour = targetH,
                targetMinute = targetM,
            )
        )
        // 今天已经换过 -> 不重复换
        assertFalse(
            SchedulePlanner.shouldCompensateToday(
                lastAppliedDate = "2026-12-27",
                today = "2026-12-27",
                nowLocalTime = LocalTime.of(12, 0),
                targetHour = targetH,
                targetMinute = targetM,
            )
        )
        // 还没到今天的设定时间 -> 不抢跑
        assertFalse(
            SchedulePlanner.shouldCompensateToday(
                lastAppliedDate = "2026-12-26",
                today = "2026-12-27",
                nowLocalTime = LocalTime.of(6, 0),
                targetHour = targetH,
                targetMinute = targetM,
            )
        )
    }

    @Test
    fun formatTimePadsZeros() {
        assertEquals("07:05", SchedulePlanner.formatTime(7, 5))
        assertEquals("23:59", SchedulePlanner.formatTime(23, 59))
    }

    @Test
    fun exactlyAtTargetTimeIsAllowedToCompensate() {
        assertTrue(
            SchedulePlanner.shouldCompensateToday(
                lastAppliedDate = "2026-12-26",
                today = "2026-12-27",
                nowLocalTime = LocalTime.of(7, 0),
                targetHour = 7,
                targetMinute = 0,
            )
        )
    }
}
