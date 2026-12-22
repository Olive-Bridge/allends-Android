package com.olivebridge.allends.core.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.SocketEffect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PublicApiTest {
    private val server = MockWebServer()
    private val logs = mutableListOf<String>()
    private lateinit var api: PublicApi

    @Before
    fun start() {
        server.start()
        api = PublicApi(server.url("").toString().trimEnd('/'), { logs += it })
    }

    @After
    fun stop() = server.close()

    private fun reply(code: Int, body: String = "") = server.enqueue(MockResponse(code = code, body = body))

    private val today = """{"date":"2026-11-28","iso2":"KR","cycle_no":null,"is_override":true,"new_field":1}"""

    @Test
    fun `응답을 읽고 모르는 필드는 무시한다`() = runTest {
        reply(200, today)
        assertEquals(ApiResponse.Success(TodayDto("2026-11-28", "KR", null, true)), api.getToday("2026-11-28"))
        assertEquals("/v1/today?date=2026-11-28", server.takeRequest().target)
    }

    @Test
    fun `나라 코드는 경로 밖으로 나가지 못한다`() = runTest {
        reply(404)
        api.getCountry("../world", "ko")
        assertEquals("/v1/countries/..%2Fworld?lang=ko", server.takeRequest().target)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `503 은 같은 요청 ID 로 두 번까지 다시 보낸다`() = runTest {
        repeat(3) { reply(503, """{"error":{"code":"UPSTREAM_UNAVAILABLE","message":""}}""") }
        val response = api.getWorld() as ApiResponse.Rejected
        assertEquals(503 to "UPSTREAM_UNAVAILABLE", response.status to response.code)
        assertEquals(List(3) { response.requestId }, List(3) { server.takeRequest().headers["X-Request-ID"] })
        assertEquals(1500, testScheduler.currentTime)
    }

    @Test
    fun `다시 보내 성공하면 성공이다`() = runTest {
        reply(502, "<html>")
        reply(200, today)
        assertTrue(api.getToday("2026-11-28") is ApiResponse.Success)
    }

    @Test
    fun `4xx 와 500 은 다시 보내지 않는다`() = runTest {
        reply(500, "<html>")
        assertEquals(null, (api.getWorld() as ApiResponse.Rejected).code)
        reply(404, """{"error":{"code":"COUNTRY_NOT_FOUND","message":""}}""")
        assertEquals("COUNTRY_NOT_FOUND", (api.getCountry("ZZ", "ko") as ApiResponse.Rejected).code)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun `연결이 계속 끊기면 실패다`() = runTest {
        repeat(8) { server.enqueue(MockResponse.Builder().onRequestStart(SocketEffect.CloseSocket()).build()) }
        assertTrue(api.getWorld() is ApiResponse.Failed)
        assertEquals(3, logs.size)
    }

    @Test
    fun `성공 응답을 읽지 못하면 실패다`() = runTest {
        reply(200, "<html>로그인하세요</html>")
        assertTrue((api.getWorld() as ApiResponse.Failed).cause is SerializationException)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `신고는 다시 보내지 않고 나라가 없으면 필드를 뺀다`() = runTest {
        reply(503)
        api.createReport(ReportDto("app_problem", null, "내용", "android", "1.0.0", "16", "Pixel 9", "zh-Hans"))
        assertEquals(1, server.requestCount)
        val sent = Json.parseToJsonElement(requireNotNull(server.takeRequest().body).utf8()).jsonObject
        assertEquals(
            mapOf(
                "category" to "app_problem",
                "body" to "내용",
                "platform" to "android",
                "app_version" to "1.0.0",
                "os_version" to "16",
                "device_model" to "Pixel 9",
                "lang" to "zh-Hans",
            ),
            sent.mapValues { it.value.jsonPrimitive.content },
        )
    }

    @Test
    fun `로그에 나라 코드와 주소를 남기지 않는다`() = runTest {
        reply(404)
        api.getCountry("QQ", "ko")
        assertTrue(logs.single().startsWith("getCountry 404 "))
        assertFalse(logs.single().contains("QQ") || logs.single().contains("/"))
    }
}
