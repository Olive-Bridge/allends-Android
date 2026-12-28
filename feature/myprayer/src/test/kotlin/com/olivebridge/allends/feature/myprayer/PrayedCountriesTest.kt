package com.olivebridge.allends.feature.myprayer

import com.olivebridge.allends.core.domain.PrayedCountry
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayedCountriesTest {
    @Test
    fun `횟수순에서 횟수가 같으면 최근에 기도한 나라가 먼저다`() {
        val day = LocalDate.of(2026, 12, 22)
        val state = PrayedCountriesUiState(
            listOf(
                PrayedCountry("KR", 1, day),
                PrayedCountry("JP", 3, day.minusDays(1)),
                PrayedCountry("MM", 1, day.minusDays(2)),
            ),
            countryCount = 197,
            remaining = PrayedCountriesUiState.Remaining.Loading,
        )
        assertEquals(listOf("KR", "JP", "MM"), state.sorted(PrayedCountrySort.RECENT).map { it.iso2 })
        assertEquals(listOf("JP", "KR", "MM"), state.sorted(PrayedCountrySort.COUNT).map { it.iso2 })
    }
}
