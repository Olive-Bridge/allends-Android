package com.olivebridge.allends.core.diagnostics

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class DedupingReporterTest {
    private var now = Instant.EPOCH
    private val sent = mutableListOf<DiagnosticFailure>()
    private val reporter = DedupingReporter({ sent += it }, { now })

    @Test
    fun `같은 실패는 5분에 한 번만 보낸다`() {
        val failure = DiagnosticFailure("getToday", "SSLException", requestId = "a")
        reporter.report(failure)
        now = now.plusSeconds(299)
        reporter.report(failure.copy(requestId = "b"))
        assertEquals(listOf(failure), sent)

        now = now.plusSeconds(1)
        reporter.report(failure)
        assertEquals(listOf(failure, failure), sent)
    }

    @Test
    fun `일이나 종류나 코드가 다르면 따로 보낸다`() {
        val failure = DiagnosticFailure("getToday", "ServerError", "422")
        val all =
            listOf(failure, failure.copy(operation = "getWorld"), failure.copy(type = "x"), failure.copy(code = "400"))
        all.forEach(reporter::report)
        assertEquals(all, sent)
    }
}
