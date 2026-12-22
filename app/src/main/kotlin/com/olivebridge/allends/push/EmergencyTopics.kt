package com.olivebridge.allends.push

import com.olivebridge.allends.core.data.PushTopicHistory
import com.olivebridge.allends.core.data.PushTopics
import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppLanguage
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** 끝날 때까지 기다리고, 실패하면 예외를 던진다. */
interface TopicMessaging {
    suspend fun subscribe(topic: String)

    suspend fun unsubscribe(topic: String)
}

/**
 * 앱 언어의 긴급 기도 토픽 하나만 구독한다. 서버는 기기 토큰을 모르고 언어별 토픽으로만 보낸다.
 *
 * 요청하기 전에 "확인 안 됨"으로 적어 두고 모두 끝나야 확인됨으로 바꾼다. 중간에 끊기거나 실패하면 다음에 앱이
 * 앞으로 올 때 처음부터 다시 한다. Firebase 는 오프라인에서 받은 요청을 쌓아 두었다가 순서대로 보내므로,
 * 다시 요청하면 마지막 요청대로 된다.
 */
class EmergencyTopics(
    private val history: PushTopicHistory,
    private val messaging: TopicMessaging,
    private val reporter: DiagnosticReporter,
) {
    private val mutex = Mutex()

    suspend fun sync(language: AppLanguage) = mutex.withLock {
        // 오프라인이면 연결될 때까지 끝나지 않는다. 다음 호출이 계속 기다리지 않게 그만둔다.
        withTimeoutOrNull(TIMEOUT) { subscribeOnly(topicFor(language)) }
        Unit
    }

    /** 구독은 설치 ID 에 묶여 있다. 새 설치 ID 에는 구독이 없을 수 있어 다시 구독한다. */
    suspend fun onRegistered(language: AppLanguage) {
        mutex.withLock { history.save(history.current().copy(isSettled = false)) }
        sync(language)
    }

    private suspend fun subscribeOnly(topic: String) {
        val saved = history.current()
        if (saved.isSettled && saved.topics == setOf(topic)) return

        val stale = saved.topics - topic
        history.save(PushTopics(stale + topic, isSettled = false))
        try {
            // 두 언어로 받지 않게 해지부터 한다.
            stale.forEach { messaging.unsubscribe(it) }
            messaging.subscribe(topic)
            history.save(PushTopics(setOf(topic), isSettled = true))
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            // Firebase 가 어떤 예외를 넘기는지 정해 두지 않았다. 푸시를 맞추지 못했다고 앱이 죽으면 안 된다.
            reporter.report(DiagnosticFailure("emergencyTopics", exception.javaClass.simpleName))
        }
    }

    private companion object {
        val TIMEOUT = 30.seconds
    }
}

/** 서버(`push.py` 의 `topic_for`)와 같은 이름. */
internal fun topicFor(language: AppLanguage) = "emergency_${language.tag}"
