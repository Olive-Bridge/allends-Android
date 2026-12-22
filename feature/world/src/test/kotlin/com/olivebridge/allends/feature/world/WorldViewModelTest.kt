package com.olivebridge.allends.feature.world

import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.FakeCountryRepository
import com.olivebridge.allends.core.domain.FakePinnedCountryRepository
import com.olivebridge.allends.core.domain.FakeWorldRepository
import com.olivebridge.allends.core.domain.PartOfTotal
import com.olivebridge.allends.core.domain.WorldStats
import com.olivebridge.allends.feature.world.WorldUiState.Content
import java.math.BigDecimal
import java.time.Instant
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
class WorldViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var now = Instant.parse("2026-12-22T12:00:00Z")
    private val world = FakeWorldRepository()
    private val countries = FakeCountryRepository()
    private val pinned = FakePinnedCountryRepository("JP", "MM")
    private val viewModel by lazy { WorldViewModel(world, countries, pinned, { now }) }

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

    private val state get() = viewModel.state.value

    private fun stats(christians: Int): WorldStats {
        val part = PartOfTotal(1, 2, BigDecimal(50))
        return WorldStats(part, part, part, BigDecimal(christians), now)
    }

    private fun summaries(vararg iso2s: String) = iso2s.map { CountrySummary(it, Continent.ASIA) }

    @Test
    fun `저장된 값을 먼저 보이고 서버 값으로 바꾼다`() = test {
        val reply = CompletableDeferred<Unit>()
        world.saved = stats(30)
        world.server = stats(31)
        world.beforeReply = reply::await
        countries.savedList = summaries("KR")
        countries.serverList = summaries("KR", "JP")
        countries.beforeReply = reply::await
        load()
        assertEquals(Content.Loaded(stats(30)), state.stats)
        assertEquals(Content.Loaded(summaries("KR")), state.countries)
        reply.complete(Unit)
        runCurrent()
        assertEquals(Content.Loaded(stats(31)), state.stats)
        assertEquals(Content.Loaded(summaries("KR", "JP")), state.countries)
    }

    @Test
    fun `서버가 실패해도 저장된 값은 둔다`() = test {
        world.saved = stats(30)
        countries.savedList = summaries("KR")
        load()
        assertEquals(Content.Loaded(stats(30)), state.stats)
        assertEquals(Content.Loaded(summaries("KR")), state.countries)
    }

    @Test
    fun `한쪽만 실패하면 다른 쪽은 보이고 다시 읽으면 나온다`() = test {
        countries.serverList = summaries("KR")
        load()
        assertEquals(Content.Failed, state.stats)
        assertEquals(Content.Loaded(summaries("KR")), state.countries)
        world.server = stats(31)
        load()
        assertEquals(Content.Loaded(stats(31)), state.stats)
        assertEquals("방금 받은 목록은 다시 받지 않는다", 1, countries.listRequests)
    }

    @Test
    fun `10분이 지나거나 시계를 되돌리면 다시 받는다`() = test {
        world.server = stats(31)
        load()
        now = now.plusSeconds(599)
        load()
        assertEquals(1, world.requests)
        now = now.plusSeconds(1)
        load()
        assertEquals(2, world.requests)
        now = now.minusSeconds(3600)
        load()
        assertEquals(3, world.requests)
    }

    @Test
    fun `받는 중에 다시 불러도 한 번만 요청한다`() = test {
        val reply = CompletableDeferred<Unit>()
        world.server = stats(31)
        world.beforeReply = reply::await
        load()
        load()
        assertEquals(1, world.requests)
        reply.complete(Unit)
        runCurrent()
        assertEquals(Content.Loaded(stats(31)), state.stats)
    }

    @Test
    fun `고정하면 맨 뒤에 붙고 다시 누르면 풀린다`() = test {
        viewModel.togglePin("KR")
        viewModel.togglePin("US")
        runCurrent()
        assertEquals(listOf("JP", "MM", "KR", "US"), state.pinned)
        viewModel.togglePin("MM")
        runCurrent()
        assertEquals(listOf("JP", "KR", "US"), state.pinned)
    }

    @Test
    fun `순서를 바꾸면 저장되고 다른 화면에서 바꾼 고정도 보인다`() = test {
        viewModel.reorder(listOf("MM", "JP"))
        runCurrent()
        assertEquals(listOf("MM", "JP"), pinned.pinned.value)
        pinned.updatePinned { it - "JP" }
        runCurrent()
        assertEquals(listOf("MM"), state.pinned)
    }
}
