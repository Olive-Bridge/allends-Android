package com.olivebridge.allends.feature.today

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppLanguage.ENGLISH
import com.olivebridge.allends.core.domain.AppLanguage.KOREAN
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.FakeCountryRepository
import com.olivebridge.allends.core.domain.FakePrayerRecordRepository
import com.olivebridge.allends.core.domain.FakeTodayRepository
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.countryDetail
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var now = Instant.parse("2026-12-22T12:00:00Z")
    private val day = LocalDate.parse("2026-12-22")
    private val nextDay = day.plusDays(1)

    private val today = FakeTodayRepository()
    private val countries = FakeCountryRepository()
    private val records = FakePrayerRecordRepository()
    private val viewModel by lazy {
        TodayViewModel(today, countries, records, DateProvider({ now }, { ZoneOffset.UTC }))
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        backgroundScope.launch { viewModel.state.collect {} }
        block()
    }

    private fun TestScope.load(language: AppLanguage = KOREAN) {
        viewModel.load(language)
        runCurrent()
    }

    private fun serve(iso2: String, date: LocalDate = day, language: AppLanguage = KOREAN) {
        today.server[date] = iso2
        countries.server[iso2 to language] = countryDetail(iso2, language, "서버")
    }

    private fun save(iso2: String, date: LocalDate = day, language: AppLanguage = KOREAN) {
        today.saved[date] = iso2
        countries.saved[iso2 to language] = countryDetail(iso2, language, "저장본")
    }

    private val loaded get() = viewModel.state.value as TodayUiState.Loaded
    private val shown get() = loaded.detail.iso2 to loaded.detail.content?.body

    @Test
    fun `서버를 기다리는 동안 저장본을 보이고 받으면 바꾼다`() = test {
        save("KR")
        serve("KR")
        val reply = CompletableDeferred<Unit>()
        today.beforeReply = reply::await
        load()
        assertEquals("KR" to "저장본", shown)
        reply.complete(Unit)
        runCurrent()
        assertEquals("KR" to "서버", shown)
    }

    @Test
    fun `서버의 나라가 저장본과 다르면 서버의 나라로 바꾼다`() = test {
        save("KR")
        serve("JP")
        load()
        assertEquals("JP" to "서버", shown)
    }

    @Test
    fun `서버가 실패하면 저장본을 두고 저장본도 없으면 실패다`() = test {
        load()
        assertEquals(TodayUiState.Failed, viewModel.state.value)
        save("KR")
        load()
        assertEquals("KR" to "저장본", shown)
    }

    @Test
    fun `상세만 실패하면 서버가 고른 나라의 저장본을 쓴다`() = test {
        save("KR")
        today.server[day] = "JP"
        countries.saved["JP" to KOREAN] = countryDetail("JP", body = "저장본")
        load()
        assertEquals("JP" to "저장본", shown)
        // 서버에서 받은 것이 아니므로 바로 다시 불러도 받아 본다.
        load()
        assertEquals(2, today.requests.size)
    }

    @Test
    fun `날짜가 바뀌면 새 나라를 읽고 받지 못해도 어제 나라를 두지 않는다`() = test {
        serve("KR")
        load()
        now = now.plusSeconds(86_400)
        load()
        assertEquals(TodayUiState.Failed, viewModel.state.value)
        serve("JP", nextDay)
        load()
        assertEquals("JP" to nextDay, loaded.detail.iso2 to loaded.date)
    }

    @Test
    fun `언어가 바뀌면 바로 다시 읽고 받지 못해도 앞 언어를 두지 않는다`() = test {
        serve("KR")
        load()
        load(ENGLISH)
        assertEquals(TodayUiState.Failed, viewModel.state.value)
        assertEquals(listOf("KR" to KOREAN, "KR" to ENGLISH), countries.requests)
    }

    @Test
    fun `읽는 중에 언어가 바뀌면 나중 언어의 결과만 쓴다`() = test {
        serve("KR")
        serve("KR", language = ENGLISH)
        val reply = CompletableDeferred<Unit>()
        today.beforeReply = reply::await
        load()
        load(ENGLISH)
        reply.complete(Unit)
        runCurrent()
        assertEquals(ENGLISH, loaded.detail.content?.language)
        assertEquals(listOf("KR" to ENGLISH), countries.requests)
    }

    @Test
    fun `읽는 중이거나 10분 안에 받았으면 다시 부르지 않는다`() = test {
        serve("KR")
        viewModel.load(KOREAN)
        load()
        now = now.plusSeconds(599)
        load()
        assertEquals(1, today.requests.size)
        now = now.plusSeconds(1)
        load()
        assertEquals(2, today.requests.size)
    }

    @Test
    fun `기기 시계를 되돌리면 다시 부른다`() = test {
        serve("KR")
        load()
        now = now.minusSeconds(60)
        load()
        assertEquals(2, today.requests.size)
    }

    @Test
    fun `기도하면 오늘 날짜로 남고 다음 날에는 다시 기도할 수 있다`() = test {
        serve("KR")
        serve("KR", nextDay)
        load()
        assertFalse(loaded.isPrayed)
        assertTrue(viewModel.pray() && viewModel.pray())
        runCurrent()
        assertTrue(loaded.isPrayed)
        assertEquals(setOf(PrayerRecord("KR", day)), records.records.value)
        now = now.plusSeconds(86_400)
        load()
        assertFalse(loaded.isPrayed)
    }

    @Test
    fun `다른 화면에서 기도한 것도 바로 보인다`() = test {
        serve("KR")
        load()
        records.add(PrayerRecord("KR", day))
        runCurrent()
        assertTrue(loaded.isPrayed)
    }

    @Test
    fun `나라가 보이기 전이나 자정이 지난 뒤에는 남기지 않는다`() = test {
        assertTrue(viewModel.pray())
        serve("KR")
        load()
        now = now.plusSeconds(86_400)
        assertTrue(viewModel.pray())
        assertEquals(emptySet<PrayerRecord>(), records.records.value)
    }

    @Test
    fun `저장하지 못하면 알리고 기도하지 않은 상태로 둔다`() = test {
        serve("KR")
        load()
        records.canSave = false
        assertFalse(viewModel.pray())
        runCurrent()
        assertFalse(loaded.isPrayed)
    }
}
