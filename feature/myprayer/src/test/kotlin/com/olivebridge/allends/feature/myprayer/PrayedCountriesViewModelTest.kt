package com.olivebridge.allends.feature.myprayer

import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.ContinentProgress
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.FakeCountryRepository
import com.olivebridge.allends.core.domain.FakePrayerRecordRepository
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.TOTAL_COUNTRY_COUNT
import com.olivebridge.allends.feature.myprayer.PrayedCountriesUiState.Remaining
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PrayedCountriesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val today = LocalDate.of(2026, 12, 28)
    private val records = FakePrayerRecordRepository()
    private val countries = FakeCountryRepository()
    private val asia = listOf("KR", "JP").map { CountrySummary(it, Continent.ASIA) }
    private val viewModel by lazy { PrayedCountriesViewModel(records, countries) }
    private val state get() = checkNotNull(viewModel.state.value)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        backgroundScope.launch { viewModel.state.collect {} }
        block()
    }

    private fun TestScope.load() {
        viewModel.load()
        runCurrent()
    }

    @Test
    fun `저장된 나라 목록에서 남은 나라를 구하고 서버를 부르지 않는다`() = test {
        records.add(PrayerRecord("KR", today))
        countries.savedList = asia
        load()
        assertEquals(Remaining.Loaded(listOf(ContinentProgress(Continent.ASIA, 2, listOf("JP")))), state.remaining)
        assertEquals(1, state.remainingCount)
        assertEquals(0, countries.listRequests)
    }

    @Test
    fun `저장된 목록이 없으면 받는 동안 기다리고 서버의 목록을 쓴다`() = test {
        val reply = CompletableDeferred<Unit>()
        countries.beforeReply = { reply.await() }
        countries.serverList = asia
        load()
        assertEquals(Remaining.Loading, state.remaining)
        reply.complete(Unit)
        runCurrent()
        assertEquals(listOf(2, 2), listOf(state.remainingCount, state.countryCount))
    }

    @Test
    fun `목록을 받지 못해도 기도한 나라는 보이고 다시 시도하면 받는다`() = test {
        records.add(PrayerRecord("KR", today))
        load()
        assertEquals(Remaining.Failed, state.remaining)
        assertEquals(listOf("KR"), state.countries.map { it.iso2 })
        assertEquals(TOTAL_COUNTRY_COUNT - 1, state.remainingCount)
        countries.serverList = asia
        load()
        assertEquals(1, state.remainingCount)
    }

    @Test
    fun `국가 상세에서 기도하면 남은 나라에서 바로 빠진다`() = test {
        countries.savedList = asia
        load()
        records.add(PrayerRecord("JP", today))
        runCurrent()
        assertEquals(1, state.remainingCount)
    }
}
