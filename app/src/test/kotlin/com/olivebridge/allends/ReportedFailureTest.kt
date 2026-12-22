package com.olivebridge.allends

import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReportedFailureTest {
    private fun place(failure: DiagnosticFailure) = ReportedFailure(failure).stackTrace.single()

    @Test
    fun `요청 ID 만 다르면 같은 문제로 묶이고 실패한 일이 다르면 나뉜다`() {
        val failure = DiagnosticFailure("getToday", "Rejected", "500", "a")
        assertEquals(place(failure), place(failure.copy(requestId = "b")))
        assertNotEquals(place(failure), place(failure.copy(operation = "getWorld")))
        assertNotEquals(place(failure), place(failure.copy(type = "IOException")))
    }
}
