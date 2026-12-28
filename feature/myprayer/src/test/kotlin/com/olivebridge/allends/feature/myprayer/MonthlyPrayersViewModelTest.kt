package com.olivebridge.allends.feature.myprayer

import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.FakePrayerRecordRepository
import com.olivebridge.allends.core.domain.MonthlyPrayer
import com.olivebridge.allends.core.domain.PrayerRecord
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MonthlyPrayersViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `달이 바뀌면 새 달을 맨 앞에 더한다`() = runTest(dispatcher) {
        var now = Instant.parse("2026-12-31T12:00:00Z")
        val records = FakePrayerRecordRepository()
        records.add(PrayerRecord("KR", LocalDate.of(2026, 12, 31)))
        val viewModel = MonthlyPrayersViewModel(records, DateProvider({ now }, { ZoneOffset.UTC }))
        backgroundScope.launch { viewModel.months.collect {} }
        runCurrent()
        val december = MonthlyPrayer(YearMonth.of(2026, 12), 1)
        assertEquals(listOf(december), viewModel.months.value)

        now = now.plusSeconds(86_400)
        viewModel.refresh()
        runCurrent()
        assertEquals(listOf(MonthlyPrayer(YearMonth.of(2027, 1), 0), december), viewModel.months.value)
    }
}
