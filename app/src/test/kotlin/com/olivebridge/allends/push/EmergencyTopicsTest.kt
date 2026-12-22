package com.olivebridge.allends.push

import com.olivebridge.allends.core.data.LocalSettings
import com.olivebridge.allends.core.data.PushTopicHistory
import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.domain.AppLanguage
import java.io.File
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class EmergencyTopicsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val messaging = FakeMessaging()
    private val reported = mutableListOf<DiagnosticFailure>()

    private fun TestScope.topics() = EmergencyTopics(
        PushTopicHistory(LocalSettings(File(folder.root, "settings.json"), backgroundScope) { reported += it }),
        messaging,
    ) { reported += it }

    @Test
    fun `토픽 이름은 서버와 같다`() {
        assertEquals(
            listOf("ko", "en", "es", "pt", "zh-Hans", "zh-Hant", "fr").map { "emergency_$it" }.toSet(),
            AppLanguage.entries.map(::topicFor).toSet(),
        )
    }

    @Test
    fun `앱 언어의 토픽을 한 번만 구독한다`() = runTest {
        val topics = topics()
        topics.sync(AppLanguage.KOREAN)
        topics.sync(AppLanguage.KOREAN)
        assertEquals(listOf("+emergency_ko"), messaging.calls)
    }

    @Test
    fun `언어가 바뀌면 앞의 토픽을 해지하고 새 토픽을 구독한다`() = runTest {
        val topics = topics()
        topics.sync(AppLanguage.KOREAN)
        messaging.calls.clear()
        topics.sync(AppLanguage.FRENCH)
        assertEquals(listOf("-emergency_ko", "+emergency_fr"), messaging.calls)
    }

    @Test
    fun `해지에 실패하면 새 토픽을 구독하지 않고 다음에 해지부터 다시 한다`() = runTest {
        val topics = topics()
        topics.sync(AppLanguage.KOREAN)
        messaging.calls.clear()
        messaging.isFailing = true
        topics.sync(AppLanguage.FRENCH)
        assertEquals(listOf("-emergency_ko"), messaging.calls)
        assertEquals(listOf(DiagnosticFailure("emergencyTopics", "IOException")), reported)

        messaging.calls.clear()
        messaging.isFailing = false
        topics.sync(AppLanguage.FRENCH)
        assertEquals(listOf("-emergency_ko", "+emergency_fr"), messaging.calls)
    }

    @Test
    fun `오프라인에서 바꿨다가 되돌려도 처음 언어로 다시 맞춘다`() = runTest {
        val topics = topics()
        topics.sync(AppLanguage.KOREAN)
        messaging.calls.clear()
        messaging.isOffline = true
        // 화면이 다시 만들어져 중간에 끊긴다.
        val interrupted = launch { topics.sync(AppLanguage.FRENCH) }
        testScheduler.advanceTimeBy(1_000)
        interrupted.cancel()
        interrupted.join()

        messaging.isOffline = false
        topics.sync(AppLanguage.KOREAN)
        // 쌓여 있던 한국어 해지가 나중에 처리돼도 마지막 요청이 한국어 구독이다.
        assertEquals("+emergency_ko", messaging.calls.last())
        assertEquals(listOf("-emergency_ko", "-emergency_fr", "+emergency_ko"), messaging.calls)
    }

    @Test
    fun `오프라인이면 그만두고 다음에 다시 한다`() = runTest {
        val topics = topics()
        messaging.isOffline = true
        topics.sync(AppLanguage.KOREAN)
        messaging.isOffline = false
        topics.sync(AppLanguage.KOREAN)
        topics.sync(AppLanguage.KOREAN)
        assertEquals(listOf("+emergency_ko", "+emergency_ko"), messaging.calls)
    }

    @Test
    fun `기기를 새로 등록하면 같은 토픽도 다시 구독한다`() = runTest {
        val topics = topics()
        topics.sync(AppLanguage.KOREAN)
        topics.onRegistered(AppLanguage.KOREAN)
        assertEquals(listOf("+emergency_ko", "+emergency_ko"), messaging.calls)
    }

    private class FakeMessaging : TopicMessaging {
        val calls = mutableListOf<String>()
        var isFailing = false
        var isOffline = false

        override suspend fun subscribe(topic: String) = call("+$topic")

        override suspend fun unsubscribe(topic: String) = call("-$topic")

        private suspend fun call(name: String) {
            calls += name
            if (isOffline) awaitCancellation()
            if (isFailing) throw IOException("서버 오류")
        }
    }
}
