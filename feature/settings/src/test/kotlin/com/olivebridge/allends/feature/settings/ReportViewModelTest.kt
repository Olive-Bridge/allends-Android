package com.olivebridge.allends.feature.settings

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.FakeCountryRepository
import com.olivebridge.allends.core.domain.FakeReportRepository
import com.olivebridge.allends.core.domain.ReportCategory
import com.olivebridge.allends.core.domain.ReportError
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val start = Instant.parse("2026-12-22T12:00:00Z")
    private var clockShift = 0L
    private val now = { start.plusMillis(dispatcher.scheduler.currentTime + clockShift) }
    private val reports = FakeReportRepository(now)
    private val countries = FakeCountryRepository()
    private val viewModel by lazy { ReportViewModel(reports, countries, DateProvider(now, { ZoneOffset.UTC })) }
    private val results = mutableListOf<ReportError?>()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        backgroundScope.launch { viewModel.results.collect { results += it } }
        viewModel.refresh()
        runCurrent()
        block()
    }

    private fun write(text: String) = viewModel.body.setTextAndPlaceCursorAtEnd(text)

    private fun fill() {
        viewModel.select(ReportCategory.APP_PROBLEM)
        write("열 글자가 넘는 내용입니다")
    }

    private fun TestScope.submit() {
        viewModel.submit(AppLanguage.KOREAN)
        runCurrent()
    }

    @Test
    fun `종류를 고르고 10자에서 1000자를 써야 보낼 수 있다`() = test {
        write("가".repeat(10))
        assertFalse(viewModel.canSubmit)
        viewModel.select(ReportCategory.APP_PROBLEM)
        val expected = mapOf(9 to false, 10 to true, 1000 to true, 1001 to false)
        val actual = expected.mapValues { (length, _) ->
            write("가".repeat(length))
            viewModel.canSubmit
        }
        assertEquals(expected, actual)
        assertEquals(-1, viewModel.remainingLength)
    }

    @Test
    fun `쓰기 시작했는데 10자가 안 되면 짧다고 알린다`() = test {
        val expected = mapOf("   " to false, "가" to true, "가".repeat(9) to true, "가".repeat(10) to false)
        val actual = expected.mapValues { (text, _) ->
            write(text)
            viewModel.isBodyTooShort
        }
        assertEquals(expected, actual)
    }

    @Test
    fun `잘못된 정보만 나라와 함께 보내고 앱 문제로 바꾸면 나라를 지운다`() = test {
        fill()
        viewModel.select(ReportCategory.WRONG_INFO)
        viewModel.iso2 = "KR"
        submit()
        assertEquals("KR", reports.sent.single().iso2)
        viewModel.select(ReportCategory.APP_PROBLEM)
        assertNull(viewModel.iso2)
    }

    @Test
    fun `보내면 알리고 1분 동안 다시 보낼 수 없다`() = test {
        fill()
        assertTrue(viewModel.hasUnsentInput)
        submit()
        assertEquals(listOf<ReportError?>(null), results)
        assertFalse(viewModel.hasUnsentInput)
        assertTrue(viewModel.isCoolingDown)
        submit()
        advanceTimeBy(59_999)
        assertFalse(viewModel.canSubmit)
        advanceTimeBy(2)
        assertTrue(viewModel.canSubmit)
        assertEquals(1, reports.sent.size)
    }

    @Test
    fun `보낸 시각이 지금보다 미래면 막지 않는다`() = test {
        reports.sentAt = now()
        clockShift = -5_000
        viewModel.refresh()
        runCurrent()
        assertFalse(viewModel.isCoolingDown)
    }

    @Test
    fun `보내는 중에 다시 눌러도 한 번만 보낸다`() = test {
        val reply = CompletableDeferred<Unit>()
        reports.beforeReply = reply::await
        fill()
        submit()
        assertTrue(viewModel.isSending)
        submit()
        reply.complete(Unit)
        runCurrent()
        assertFalse(viewModel.isSending)
        assertEquals(1, reports.sent.size)
    }

    @Test
    fun `실패하면 쓴 내용을 두고 매번 이유를 알리며 바로 다시 보낼 수 있다`() = test {
        reports.error = ReportError.NETWORK
        fill()
        submit()
        submit()
        assertEquals(listOf<ReportError?>(ReportError.NETWORK, ReportError.NETWORK), results)
        assertTrue(viewModel.hasUnsentInput && viewModel.canSubmit)
    }

    @Test
    fun `저장된 나라 목록에서 고르고 없을 때만 받는다`() = test {
        assertEquals(emptyList<String>(), viewModel.countries)
        countries.serverList = listOf(CountrySummary("JP", null))
        viewModel.refresh()
        runCurrent()
        assertEquals(listOf("JP"), viewModel.countries)
        countries.savedList = listOf(CountrySummary("KR", null))
        viewModel.refresh()
        runCurrent()
        assertEquals(listOf("KR"), viewModel.countries)
        assertEquals(2, countries.listRequests)
    }
}
