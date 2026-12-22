package com.olivebridge.allends.core.diagnostics

import java.time.Duration
import java.time.Instant

/**
 * 서버 로그로는 알 수 없는 실패. 예외 메시지에는 주소나 저장된 내용이 들어갈 수 있어 종류와 코드만 담는다.
 *
 * 나라 코드와 기도 기록은 어떤 값에도 넣지 않는다.
 */
data class DiagnosticFailure(
    /** 실패한 일. 예: `getToday`, `prayerRecords`. */
    val operation: String,
    /** 예외 이름 등 실패의 종류. */
    val type: String,
    val code: String? = null,
    /** 서버 로그와 잇는 요청 ID. */
    val requestId: String? = null,
) {
    override fun toString(): String = "$operation $type(${code ?: "-"}) rid=${requestId ?: "-"}"
}

fun interface DiagnosticReporter {
    fun report(failure: DiagnosticFailure)
}

/** 같은 실패가 되풀이되면 [interval] 에 한 번만 [sink] 로 보낸다. 요청 ID 만 다른 것은 같은 실패다. */
class DedupingReporter(
    private val sink: DiagnosticReporter,
    private val now: () -> Instant = Instant::now,
    private val interval: Duration = Duration.ofMinutes(5),
) : DiagnosticReporter {
    private val lastSentAt = mutableMapOf<DiagnosticFailure, Instant>()

    override fun report(failure: DiagnosticFailure) {
        val key = failure.copy(requestId = null)
        val current = now()
        synchronized(lastSentAt) {
            val last = lastSentAt[key]
            if (last != null && Duration.between(last, current) < interval) return
            lastSentAt[key] = current
        }
        sink.report(failure)
    }
}
