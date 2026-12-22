package com.olivebridge.allends.core.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NextReminderTest {
    private val today = LocalDate.parse("2026-12-22")
    private val settings = ReminderSettings.DEFAULT

    private fun next(
        now: String,
        prayed: Set<LocalDate> = emptySet(),
        settings: ReminderSettings = this.settings,
        zone: String = "Asia/Seoul",
    ) = nextReminder(settings, prayed, ZonedDateTime.parse("$now[$zone]"))?.toString()

    @Test
    fun `오늘 남은 시각 가운데 가장 이른 것이다`() {
        assertEquals("2026-12-22T09:00+09:00[Asia/Seoul]", next("2026-12-22T00:00+09:00"))
        assertEquals("2026-12-22T12:00+09:00[Asia/Seoul]", next("2026-12-22T09:00+09:00"))
    }

    @Test
    fun `오늘 시각이 모두 지났거나 오늘 기도했으면 내일 첫 시각이다`() {
        val tomorrow = "2026-12-23T09:00+09:00[Asia/Seoul]"
        assertEquals(tomorrow, next("2026-12-22T21:00+09:00"))
        assertEquals(tomorrow, next("2026-12-22T08:00+09:00", setOf(today)))
    }

    @Test
    fun `어제 기도한 것은 오늘 알림을 막지 않는다`() {
        assertEquals("2026-12-22T09:00+09:00[Asia/Seoul]", next("2026-12-22T08:00+09:00", setOf(today.minusDays(1))))
    }

    @Test
    fun `꺼져 있거나 시각이 없으면 울리지 않는다`() {
        assertNull(next("2026-12-22T08:00+09:00", settings = settings.copy(isEnabled = false)))
        assertNull(next("2026-12-22T08:00+09:00", settings = settings.withTimes(emptyList())))
    }

    @Test
    fun `서머타임으로 없어진 시각은 뒤로 밀린다`() {
        val early = settings.withTimes(listOf(LocalTime.of(2, 30)))
        assertEquals(
            "2026-03-08T03:30-04:00[America/New_York]",
            next("2026-03-08T01:00-05:00", settings = early, zone = "America/New_York"),
        )
    }

    @Test
    fun `울릴 때 껐거나 기도했으면 띄우지 않는다`() {
        val yesterday = today.minusDays(1)
        assertTrue(shouldRemind(settings, emptySet(), today, today))
        assertFalse(shouldRemind(settings.copy(isEnabled = false), emptySet(), today, today))
        assertFalse(shouldRemind(settings, setOf(today), today, today))
        // 어젯밤 알림이 자정을 넘겨 왔다.
        assertFalse(shouldRemind(settings, setOf(yesterday), yesterday, today))
    }
}
