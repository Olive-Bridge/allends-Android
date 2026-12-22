package com.olivebridge.allends.core.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class DateProviderTest {
    @Test
    fun `오늘은 기기 시간대를 따른다`() {
        val dates = DateProvider({ Instant.parse("2026-11-28T15:30:00Z") }, { ZoneId.of("Asia/Seoul") })
        assertEquals(LocalDate.parse("2026-11-29"), dates.today())
        assertEquals(LocalDate.parse("2026-11-28"), dates.utcToday())
    }
}
