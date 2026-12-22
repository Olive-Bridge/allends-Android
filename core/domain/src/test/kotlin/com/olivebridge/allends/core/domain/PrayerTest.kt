package com.olivebridge.allends.core.domain

import com.olivebridge.allends.core.domain.PrayerDayStatus.BEFORE_START
import com.olivebridge.allends.core.domain.PrayerDayStatus.NOT_PRAYED
import com.olivebridge.allends.core.domain.PrayerDayStatus.PRAYED
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerTest {
    private fun records(vararg days: String) = days.mapTo(mutableSetOf()) { PrayerRecord("KR", LocalDate.parse(it)) }

    private fun summary(records: Set<PrayerRecord>, today: String) = prayerSummary(records, LocalDate.parse(today))

    @Test
    fun `기록이 없으면 모두 0 이고 오늘만 기도 전이다`() {
        val today = LocalDate.parse("2026-11-29")
        assertEquals(
            PrayerSummary(0, List(6) { BEFORE_START } + NOT_PRAYED, today, 0, 0, 0),
            prayerSummary(emptySet(), today),
        )
    }

    @Test
    fun `오늘만 기도했으면 연속 1일이고 앞은 시작 전이다`() {
        val result = summary(records("2026-11-29"), "2026-11-29")
        assertEquals(1, result.streakDays)
        assertEquals(List(6) { BEFORE_START } + PRAYED, result.recentDays)
    }

    @Test
    fun `어제까지 이어졌으면 오늘 기도하기 전에도 연속 기록이 남는다`() {
        val result = summary(records("2026-11-26", "2026-11-27", "2026-11-28"), "2026-11-29")
        assertEquals(3, result.streakDays)
        assertEquals(listOf(PRAYED, PRAYED, PRAYED, NOT_PRAYED), result.recentDays.takeLast(4))
    }

    @Test
    fun `그저께에서 끊겼으면 연속 기록은 0 이다`() {
        assertEquals(0, summary(records("2026-11-27"), "2026-11-29").streakDays)
    }

    @Test
    fun `첫 기록 뒤에 빠진 날만 기도하지 않은 날이다`() {
        assertEquals(
            listOf(BEFORE_START, BEFORE_START, PRAYED, NOT_PRAYED, PRAYED, NOT_PRAYED, NOT_PRAYED),
            summary(records("2026-11-25", "2026-11-27"), "2026-11-29").recentDays,
        )
    }

    @Test
    fun `같은 날 여러 나라를 기도하면 하루로 센다`() {
        val today = LocalDate.parse("2026-11-29")
        val result = prayerSummary(setOf("KR", "JP", "MM").mapTo(mutableSetOf()) { PrayerRecord(it, today) }, today)
        assertEquals(listOf(1, 1, 3, 3), with(result) { listOf(streakDays, totalDays, totalCount, prayedCountryCount) })
    }

    @Test
    fun `월말과 윤일을 넘어 이어진 기록을 센다`() {
        assertEquals(2, summary(records("2026-11-30", "2026-12-01"), "2026-12-01").streakDays)
        assertEquals(3, summary(records("2028-02-28", "2028-02-29", "2028-03-01"), "2028-03-01").streakDays)
    }

    @Test
    fun `기도한 나라는 마지막 날이 늦은 순이고 같으면 코드 순이다`() {
        val last = LocalDate.parse("2026-11-29")
        val records = records("2026-11-20", "2026-11-28") + PrayerRecord("MM", last) + PrayerRecord("JP", last)
        assertEquals(
            listOf(
                PrayedCountry("JP", 1, last),
                PrayedCountry("MM", 1, last),
                PrayedCountry("KR", 2, LocalDate.parse("2026-11-28")),
            ),
            prayedCountries(records),
        )
    }
}
