package com.olivebridge.allends.feature.world

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppLanguage.ENGLISH
import com.olivebridge.allends.core.domain.AppLanguage.KOREAN
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.FakeCountryRepository
import com.olivebridge.allends.core.domain.FakePinnedCountryRepository
import com.olivebridge.allends.core.domain.FakePrayerRecordRepository
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.countryDetail
import com.olivebridge.allends.feature.world.CountryDetailUiState.Content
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
class CountryDetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var now = Instant.parse("2026-12-22T12:00:00Z")
    private val countries = FakeCountryRepository()
    private val records = FakePrayerRecordRepository()
    private val pinned = FakePinnedCountryRepository("JP", "MM")
    private val viewModel by lazy {
        CountryDetailViewModel("KR", countries, records, pinned, DateProvider({ now }, { ZoneOffset.UTC }))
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

    private val state get() = viewModel.state.value
    private val body get() = (state.content as Content.Loaded).detail.content?.body

    @Test
    fun `저장본을 먼저 보이고 서버 값으로 바꾼다`() = test {
        countries.saved["KR" to KOREAN] = countryDetail("KR", body = "저장본")
        countries.server["KR" to KOREAN] = countryDetail("KR", body = "서버")
        val reply = CompletableDeferred<Unit>()
        countries.beforeReply = reply::await
        load()
        assertEquals("저장본", body)
        reply.complete(Unit)
        runCurrent()
        assertEquals("서버", body)
    }

    @Test
    fun `서버가 실패하면 저장본을 두고 저장본도 없으면 실패다`() = test {
        load()
        assertEquals(Content.Failed, state.content)
        countries.saved["KR" to KOREAN] = countryDetail("KR", body = "저장본")
        load()
        assertEquals("저장본", body)
    }

    @Test
    fun `없는 나라는 연결 실패와 구분하고 저장본이 있으면 그대로 둔다`() = test {
        countries.detailError = FetchError.NOT_FOUND
        load()
        assertEquals(Content.NotFound, state.content)
        countries.saved["KR" to KOREAN] = countryDetail("KR", body = "저장본")
        load()
        assertEquals("저장본", body)
    }

    @Test
    fun `언어가 바뀐 뒤 받지 못하면 앞 언어를 두지 않는다`() = test {
        countries.server["KR" to KOREAN] = countryDetail("KR")
        load()
        load(ENGLISH)
        assertEquals(Content.Failed, state.content)
        assertEquals(listOf("KR" to KOREAN, "KR" to ENGLISH), countries.requests)
    }

    @Test
    fun `기도하면 오늘 날짜로 남고 다음 날에는 다시 기도할 수 있다`() = test {
        assertTrue(viewModel.pray() && viewModel.pray())
        runCurrent()
        assertTrue(state.isPrayed)
        assertEquals(setOf(PrayerRecord("KR", LocalDate.parse("2026-12-22"))), records.records.value)
        now = now.plusSeconds(86_400)
        viewModel.refreshDay()
        runCurrent()
        assertFalse(state.isPrayed)
    }

    @Test
    fun `저장하지 못하면 알리고 기도하지 않은 상태로 둔다`() = test {
        records.canSave = false
        assertFalse(viewModel.pray())
        runCurrent()
        assertFalse(state.isPrayed)
    }

    @Test
    fun `고정하면 맨 뒤에 붙고 풀면 다른 나라의 순서는 그대로다`() = test {
        viewModel.togglePin()
        runCurrent()
        assertTrue(state.isPinned)
        assertEquals(listOf("JP", "MM", "KR"), pinned.pinned.value)
        viewModel.togglePin()
        runCurrent()
        assertFalse(state.isPinned)
        assertEquals(listOf("JP", "MM"), pinned.pinned.value)
    }
}
