package com.olivebridge.allends.gate

import com.olivebridge.allends.core.domain.AppConfig
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.FakeConfigRepository
import com.olivebridge.allends.core.domain.Notice
import com.olivebridge.allends.core.domain.UpdatePolicy
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppGateViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeConfigRepository()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun version(text: String) = checkNotNull(AppVersion.parse(text))

    private fun policy(minimum: String, latest: String) = UpdatePolicy(version(minimum), version(latest), STORE)

    /** 시각은 시험을 시작한 뒤의 초다. */
    private fun notice(id: Int, dismissible: Boolean = true, starts: Long = 0, ends: Long? = null) = Notice(
        id,
        "공지 $id",
        "본문",
        null,
        dismissible,
        Instant.ofEpochSecond(starts),
        ends?.let(Instant::ofEpochSecond),
    )

    private fun config(update: UpdatePolicy?, vararg notices: Notice) = AppConfig(update, notices.toList())

    private fun TestScope.viewModel(installed: String = "1.0.0") =
        AppGateViewModel(repository, installed) { Instant.ofEpochMilli(currentTime) }.also { runCurrent() }

    /** 저장된 설정으로 판정한 결과. */
    private fun TestScope.gate(saved: AppConfig?, installed: String = "1.0.0"): AppGate? {
        repository.saved = saved
        return viewModel(installed).gate.value
    }

    private val recommended = AppGate.RecommendedUpdate(version("1.1"), STORE)

    @Test
    fun `강제 업데이트, 막는 공지, 권장 업데이트, 닫을 수 있는 공지 순이다`() = runTest(dispatcher) {
        val blocking = notice(1, dismissible = false)
        val notices = arrayOf(notice(2), blocking)
        assertEquals(AppGate.RequiredUpdate(STORE), gate(config(policy("2.0", "2.0"), *notices)))
        assertEquals(AppGate.Announcement(blocking), gate(config(policy("1.0", "1.1"), *notices)))
        assertEquals(recommended, gate(config(policy("1.0", "1.1"), notice(2))))
        assertEquals(AppGate.Announcement(notice(2)), gate(config(policy("1.0", "1.0"), notice(2), notice(3))))
    }

    @Test
    fun `설정이 없거나 설치된 버전을 모르면 덮지 않는다`() = runTest(dispatcher) {
        assertEquals(AppGate.None, gate(null))
        assertEquals(AppGate.None, gate(config(null)))
        assertEquals(AppGate.None, gate(config(policy("9.0", "9.0")), installed = "1.0-beta"))
    }

    @Test
    fun `강제 업데이트와 닫을 수 없는 공지만 앱을 막는다`() {
        assertEquals(
            listOf(true, true, false, false, false),
            listOf(
                AppGate.RequiredUpdate(STORE),
                AppGate.Announcement(notice(1, dismissible = false)),
                recommended,
                AppGate.Announcement(notice(1)),
                AppGate.None,
            ).map { it.blocksApp },
        )
    }

    @Test
    fun `권장 업데이트를 닫으면 더 새 버전이 나올 때까지 다시 뜨지 않는다`() = runTest(dispatcher) {
        repository.saved = config(policy("1.0", "1.1"))
        val viewModel = viewModel()
        viewModel.dismiss()
        runCurrent()
        assertEquals(AppGate.None, viewModel.gate.value)

        assertEquals(AppGate.None, gate(repository.saved))
        assertEquals(AppGate.RecommendedUpdate(version("1.2"), STORE), gate(config(policy("1.0", "1.2"))))
    }

    @Test
    fun `공지를 닫으면 다음 공지를 보이고 막는 공지는 닫히지 않는다`() = runTest(dispatcher) {
        repository.saved = config(null, notice(1), notice(2))
        val viewModel = viewModel()
        viewModel.dismiss()
        runCurrent()
        assertEquals(AppGate.Announcement(notice(2)), viewModel.gate.value)

        val blocking = notice(3, dismissible = false)
        repository.saved = config(null, blocking)
        val blocked = viewModel()
        blocked.dismiss()
        runCurrent()
        assertEquals(AppGate.Announcement(blocking), blocked.gate.value)
        assertEquals(setOf(1), repository.dismissedNotices)
    }

    @Test
    fun `앱을 쓰는 중에 공지가 시작하고 끝나면 그 시각에 바뀐다`() = runTest(dispatcher) {
        val upcoming = notice(1, dismissible = false, starts = 30, ends = 60)
        repository.saved = config(null, upcoming)
        val viewModel = viewModel()
        assertEquals(AppGate.None, viewModel.gate.value)
        advanceTimeBy(30_010)
        assertEquals(AppGate.Announcement(upcoming), viewModel.gate.value)
        advanceTimeBy(30_010)
        assertEquals(AppGate.None, viewModel.gate.value)
    }

    @Test
    fun `새 설정을 받으면 바꾸고 받지 못하면 저장된 것을 지킨다`() = runTest(dispatcher) {
        repository.saved = config(policy("2.0", "2.0"))
        val viewModel = viewModel()
        viewModel.refresh(AppLanguage.KOREAN)
        runCurrent()
        assertEquals(AppGate.RequiredUpdate(STORE), viewModel.gate.value)

        repository.server = config(null)
        viewModel.refresh(AppLanguage.KOREAN)
        runCurrent()
        assertEquals(AppGate.None, viewModel.gate.value)
    }

    @Test
    fun `판정하기 전에는 비어 있다`() {
        assertNull(AppGateViewModel(repository, "1.0.0").gate.value)
    }

    private companion object {
        const val STORE = "https://play.google.com/store/apps/details?id=com.olivebridge.allends"
    }
}
