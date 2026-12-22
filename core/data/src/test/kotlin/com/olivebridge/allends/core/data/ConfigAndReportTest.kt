package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppConfig
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Notice
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.domain.ReportCategory
import com.olivebridge.allends.core.domain.ReportDevice
import com.olivebridge.allends.core.domain.ReportDraft
import com.olivebridge.allends.core.domain.ReportError
import com.olivebridge.allends.core.domain.valueOrNull
import java.time.Instant
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ConfigAndReportTest {
    @get:Rule
    val fixture = DataFixture()

    private val configPath = "/config?platform=android&lang=zh-Hant"
    private val language = AppLanguage.TRADITIONAL_CHINESE

    private fun TestScope.config(settings: LocalSettings = fixture.settings(backgroundScope)) =
        RemoteConfigRepository(fixture.api, fixture.snapshots, settings, fixture.reporter)

    private fun TestScope.reports() = RemoteReportRepository(
        fixture.api,
        fixture.settings(backgroundScope),
        ReportDevice("1.0.0", "16", "Pixel 9"),
        fixture.dates,
        fixture.reporter,
    )

    private fun policy(minimum: String = "1.1") =
        """{"min_version":"$minimum","latest_version":"1.2.0","store_url":"https://play.google.com/store"}"""

    private fun noticeJson(id: Int, url: String? = null) = """{"id":$id,"title":"공지","body":"본문",
        "url":${url?.let { "\"$it\"" }},"dismissible":true,"starts_at":"2026-11-28T00:00:00Z","ends_at":null}"""

    private fun notice(id: Int, dismissible: Boolean = true, startsIn: Long = -60, endsIn: Long? = null) = Notice(
        id,
        "공지",
        "본문",
        null,
        dismissible,
        fixture.now.plusSeconds(startsIn),
        endsIn?.let { fixture.now.plusSeconds(it) },
    )

    @Test
    fun `안드로이드 설정을 받아 저장한다`() = runTest {
        fixture.ok(configPath, """{"update":${policy()},"notices":[${noticeJson(1)}]}""")
        val repository = config()
        val fetched = repository.refreshConfig(language).valueOrNull()
        assertEquals(AppVersion.parse("1.1"), fetched?.update?.minimumVersion)
        assertEquals(fetched, repository.cachedConfig())
    }

    @Test
    fun `정책의 버전이 틀리면 보고하고 버린다`() = runTest {
        fixture.ok(configPath, """{"update":${policy("1.x")},"notices":[]}""")
        assertEquals(Outcome.Failure(FetchError.INVALID_DATA), config().refreshConfig(language))
        assertEquals(listOf("MappingError"), fixture.reported.map { it.type })
    }

    @Test
    fun `공지 하나가 틀려도 정책과 다른 공지는 쓴다`() = runTest {
        fixture.ok(configPath, """{"update":${policy()},"notices":[${noticeJson(1)},${noticeJson(2, "not a url")}]}""")
        val fetched = config().refreshConfig(language).valueOrNull()
        assertNotNull(fetched?.update)
        assertEquals(listOf(1), fetched?.notices?.map { it.id })
        assertEquals(listOf("MappingError"), fixture.reported.map { it.type })
    }

    @Test
    fun `닫을 수 있는 공지만 닫힌다`() = runTest {
        val repository = config()
        val config = AppConfig(null, listOf(notice(1), notice(2, dismissible = false), notice(3)))
        repository.dismissNotice(1)
        repository.dismissNotice(2)
        assertEquals(listOf(2, 3), repository.visibleNotices(config, fixture.now).map { it.id })
    }

    @Test
    fun `닫은 권장 업데이트의 버전을 기억한다`() = runTest {
        val repository = config()
        assertEquals(null, repository.dismissedUpdate())
        repository.dismissUpdate(checkNotNull(AppVersion.parse("1.2.0")))
        assertEquals(AppVersion.parse("1.2"), repository.dismissedUpdate())
    }

    @Test
    fun `기간 안의 공지만 보인다`() = runTest {
        val config = AppConfig(
            null,
            listOf(notice(1, startsIn = 60), notice(2, endsIn = 0), notice(3, startsIn = 0, endsIn = 60)),
        )
        assertEquals(listOf(3), config().visibleNotices(config, fixture.now).map { it.id })
    }

    @Test
    fun `설정 파일을 읽지 못하면 공지를 보이고 보고한다`() = runTest {
        fixture.file("settings").writeText("not json")
        assertEquals(1, config().visibleNotices(AppConfig(null, listOf(notice(1))), fixture.now).size)
        assertEquals(listOf("settings"), fixture.reported.map { it.operation })
    }

    @Test
    fun `신고를 보내면 보낸 시각이 남는다`() = runTest {
        fixture.ok("/reports", """{"id":1}""")
        val repository = reports()
        assertNull(repository.lastSentAt())
        assertNull(repository.submit(ReportDraft(ReportCategory.WRONG_INFO, "KR", "내용".repeat(5)), language))
        assertEquals(Instant.parse("2026-11-28T12:00:00Z"), repository.lastSentAt())
        assertEquals(
            """{"category":"wrong_info","iso2":"KR","body":"내용내용내용내용내용","platform":"android",""" +
                """"app_version":"1.0.0","os_version":"16","device_model":"Pixel 9","lang":"zh-Hant"}""",
            fixture.sentBodies.single(),
        )
    }

    @Test
    fun `신고 실패를 구분하고 앱의 잘못만 보고한다`() = runTest {
        val cases = listOf(
            Triple(422, "VALIDATION_FAILED", ReportError.INVALID),
            Triple(404, "COUNTRY_NOT_FOUND", ReportError.SERVER),
            Triple(429, "OTHER", ReportError.RATE_LIMITED),
            Triple(403, "RATE_LIMITED", ReportError.RATE_LIMITED),
            Triple(500, "INTERNAL_ERROR", ReportError.SERVER),
        )
        val repository = reports()
        val draft = ReportDraft(ReportCategory.APP_PROBLEM, null, "내용".repeat(5))
        for ((status, code, expected) in cases) {
            fixture.reject("/reports", status, code)
            assertEquals(code, expected, repository.submit(draft, language))
        }
        assertEquals(listOf("422 VALIDATION_FAILED", "404 COUNTRY_NOT_FOUND"), fixture.reported.map { it.code })
        assertNull(repository.lastSentAt())
        assertTrue(fixture.requests.size == cases.size)
    }
}
