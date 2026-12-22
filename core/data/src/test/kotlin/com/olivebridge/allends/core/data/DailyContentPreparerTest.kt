package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppLanguage
import java.io.File
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DailyContentPreparerTest {
    @get:Rule
    val fixture = DataFixture()

    private val today = "/today?date=2026-11-28"
    private val tomorrow = "/today?date=2026-11-29"

    private fun TestScope.preparer() = DailyContentPreparer(
        fixture.today(backgroundScope),
        fixture.countries(backgroundScope),
        fixture.snapshots,
        fixture.dates,
        backgroundScope,
    )

    private suspend fun save(key: String, savedOn: String) =
        fixture.store.write(key, """{"savedOn":"$savedOn","payload":{}}""")

    @Test
    fun `오늘과 내일의 나라를 상세까지 받는다`() = runTest {
        fixture.ok(today, todayJson("2026-11-28", "KR"))
        fixture.ok(tomorrow, todayJson("2026-11-29", "JP"))
        fixture.ok("/countries/KR?lang=en", COUNTRY_JSON)
        fixture.ok("/countries/JP?lang=en", COUNTRY_JSON)
        preparer().prepare(AppLanguage.ENGLISH)
        assertEquals(
            setOf("today_2026-11-28", "today_2026-11-29", "country_KR_en", "country_JP_en"),
            fixture.store.keys().toSet(),
        )
    }

    @Test
    fun `이틀이 같은 나라면 상세는 한 번만 받는다`() = runTest {
        fixture.ok(today, todayJson("2026-11-28", "KR"))
        fixture.ok(tomorrow, todayJson("2026-11-29", "KR"))
        fixture.ok("/countries/KR?lang=en", COUNTRY_JSON)
        preparer().prepare(AppLanguage.ENGLISH)
        assertEquals(listOf(today, tomorrow, "/countries/KR?lang=en"), fixture.requests)
    }

    @Test
    fun `서버가 아직 받지 않는 내일은 묻지 않는다`() = runTest {
        // 서울은 11월 29일 오전 1시, UTC 는 28일 16시다. 서울의 내일(30일)은 범위 밖이다.
        fixture.now = Instant.parse("2026-11-28T16:00:00Z")
        fixture.zone = ZoneId.of("Asia/Seoul")
        preparer().prepare(AppLanguage.ENGLISH)
        assertEquals(listOf(tomorrow), fixture.requests)
    }

    @Test
    fun `오늘을 받지 못해도 내일은 받는다`() = runTest {
        fixture.ok(tomorrow, todayJson("2026-11-29", "JP"))
        preparer().prepare(AppLanguage.ENGLISH)
        assertEquals(listOf(today, tomorrow, "/countries/JP?lang=en"), fixture.requests)
    }

    @Test
    fun `어제보다 오래된 저장본만 지운다`() = runTest {
        val old = "2026-01-01"
        listOf("today_2026-11-27", "today_2026-11-29", "country-list", "config").forEach { save(it, old) }
        save("country_FR_en", "2026-11-27")
        listOf("today_2026-11-26", "today_garbage", "world").forEach { save(it, old) }
        save("country_JP_en", "2026-11-26")
        fixture.store.write("country_KR_ko", "not json")

        preparer().prepare(AppLanguage.ENGLISH)

        assertEquals(
            setOf("today_2026-11-27", "today_2026-11-29", "country-list", "config", "country_FR_en"),
            fixture.store.keys().toSet(),
        )
        assertTrue(fixture.reported.isEmpty())
    }

    @Test
    fun `정리는 서버를 부르기 전에 한다`() = runTest {
        save("country_JP_en", "2026-11-20")
        val seen = mutableListOf<Boolean>()
        fixture.onRequest = { seen += File(fixture.snapshotFolder, "country_JP_en.json").exists() }
        preparer().prepare(AppLanguage.ENGLISH)
        assertEquals(false, seen.first())
    }

    @Test
    fun `읽지 못하는 저장본은 두고 보고한 뒤 계속한다`() = runTest {
        // 파일 자리에 폴더가 있으면 읽기가 실패한다.
        val broken = File(fixture.snapshotFolder, "country_KR_en.json").apply { mkdirs() }
        save("world", "2026-11-20")
        preparer().prepare(AppLanguage.ENGLISH)
        assertTrue(broken.exists())
        assertEquals(listOf("country_KR_en"), fixture.store.keys())
        assertEquals(listOf("snapshot"), fixture.reported.map { it.operation })
    }

    @Test
    fun `겹쳐 부르면 한 번만 준비한다`() = runTest {
        val preparer = preparer()
        List(2) { async { preparer.prepare(AppLanguage.ENGLISH) } }.awaitAll()
        assertEquals(listOf(today, tomorrow), fixture.requests)
    }
}
