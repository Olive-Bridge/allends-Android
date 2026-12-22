package com.olivebridge.allends.core.domain

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReminderSettingsTest {
    private fun times(vararg texts: String) = texts.map(LocalTime::parse)

    private fun settings(vararg texts: String) = ReminderSettings(true, times(*texts))

    @Test
    fun `처음에는 켜져 있고 오전 9시, 낮 12시, 오후 9시다`() {
        assertEquals(settings("09:00", "12:00", "21:00"), ReminderSettings.DEFAULT)
    }

    @Test
    fun `이른 순서로 놓고 중복은 하나만 남기고 넘치면 늦은 시각을 버린다`() {
        val changed = settings().withTimes(times("12:00", "09:00", "09:00", "11:00", "10:00"))
        assertEquals(times("09:00", "10:00", "11:00"), changed.times)
        assertThrows(IllegalArgumentException::class.java) { settings("12:00", "09:00") }
    }

    @Test
    fun `지금 시각을 분까지만 더한다`() {
        assertEquals(settings("14:37", "21:00"), settings("21:00").addingTime(LocalTime.parse("14:37:25")))
    }

    @Test
    fun `이미 있는 시각이면 1시간씩 미루고 자정을 넘으면 0시부터 센다`() {
        assertEquals(settings("14:00", "15:00", "16:00"), settings("14:00", "15:00").addingTime(LocalTime.of(14, 0)))
        assertEquals(settings("00:30", "23:30"), settings("23:30").addingTime(LocalTime.of(23, 30)))
    }

    @Test
    fun `3개가 차 있으면 더하지 않는다`() {
        assertEquals(ReminderSettings.DEFAULT, ReminderSettings.DEFAULT.addingTime(LocalTime.of(8, 0)))
    }

    @Test
    fun `시각을 바꾸면 이른 순서로 다시 놓고 다른 알림과 같으면 그대로 둔다`() {
        val settings = settings("09:00", "12:00")
        assertEquals(settings("12:00", "13:00"), settings.replacingTime(LocalTime.of(9, 0), LocalTime.of(13, 0)))
        assertEquals(settings, settings.replacingTime(LocalTime.of(9, 0), LocalTime.of(12, 0)))
    }
}
