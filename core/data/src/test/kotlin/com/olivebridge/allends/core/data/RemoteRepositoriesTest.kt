package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.domain.valueOrNull
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RemoteRepositoriesTest {
    @get:Rule
    val fixture = DataFixture()

    private val day = LocalDate.parse("2026-11-28")
    private val todayPath = "/today?date=2026-11-28"
    private val koreaPath = "/countries/KR?lang=zh-Hans"
    private val language = AppLanguage.SIMPLIFIED_CHINESE

    @Test
    fun `받은 오늘의 나라를 저장본으로 읽는다`() = runTest {
        fixture.ok(todayPath, todayJson("2026-11-28", "KR"))
        val repository = fixture.today(backgroundScope)
        assertNull(repository.cachedCountry(day))
        val fetched = repository.refreshCountry(day).valueOrNull()
        assertEquals("KR", fetched?.iso2)
        assertEquals(fetched, fixture.today(backgroundScope).cachedCountry(day))
        assertNull(repository.cachedCountry(day.plusDays(1)))
        assertTrue(fixture.reported.isEmpty())
    }

    @Test
    fun `나라 상세를 언어별로 저장한다`() = runTest {
        fixture.ok(koreaPath, COUNTRY_JSON)
        val repository = fixture.countries(backgroundScope)
        val fetched = repository.refreshDetail("KR", language).valueOrNull()
        assertNotNull(fetched)
        assertEquals(fetched, repository.cachedDetail("KR", language))
        assertNull(repository.cachedDetail("KR", AppLanguage.KOREAN))
        assertEquals(listOf("country_KR_zh_Hans"), fixture.store.keys())
    }

    @Test
    fun `나라 목록과 세계 현황도 저장한다`() = runTest {
        fixture.ok("/countries", """{"countries":[{"iso2":"KR","m49_region":"asia"}]}""")
        fixture.ok("/world", WORLD_JSON)
        val countries = fixture.countries(backgroundScope)
        val world = RemoteWorldRepository(fixture.api, fixture.snapshots, fixture.reporter, backgroundScope)
        val list = countries.refreshCountries().valueOrNull()
        val stats = world.refreshStats().valueOrNull()
        assertEquals(1, list?.size)
        assertNotNull(stats)
        assertEquals(list, countries.cachedCountries())
        assertEquals(stats, world.cachedStats())
    }

    @Test
    fun `정상 흐름의 거절은 보고하지 않는다`() = runTest {
        val today = fixture.today(backgroundScope)
        val expected = mapOf(
            "DATE_OUT_OF_RANGE" to FetchError.DATE_OUT_OF_RANGE,
            "ROTATION_NOT_STARTED" to FetchError.ROTATION_NOT_STARTED,
        )
        for ((code, error) in expected) {
            fixture.reject(todayPath, 400, code)
            assertEquals(Outcome.Failure(error), today.refreshCountry(day))
        }
        fixture.reject(koreaPath, 404, "COUNTRY_NOT_FOUND")
        val detail = fixture.countries(backgroundScope).refreshDetail("KR", language)
        assertEquals(Outcome.Failure(FetchError.NOT_FOUND), detail)
        assertTrue(fixture.reported.isEmpty())
    }

    @Test
    fun `서버 오류는 보고하지 않고 저장본을 지우지 않는다`() = runTest {
        fixture.ok(todayPath, todayJson("2026-11-28", "KR"))
        val repository = fixture.today(backgroundScope)
        repository.refreshCountry(day)
        fixture.reject(todayPath, 500, "INTERNAL_ERROR")
        assertEquals(Outcome.Failure(FetchError.UNAVAILABLE), repository.refreshCountry(day))
        assertNotNull(repository.cachedCountry(day))
        assertTrue(fixture.reported.isEmpty())
    }

    @Test
    fun `예상 밖 거절과 해석 실패는 나라 코드 없이 보고한다`() = runTest {
        val repository = fixture.countries(backgroundScope)
        fixture.reject(koreaPath, 422, "VALIDATION_FAILED")
        assertEquals(Outcome.Failure(FetchError.INVALID_DATA), repository.refreshDetail("KR", language))
        fixture.ok(koreaPath, COUNTRY_JSON.replace("29.9", "x"))
        assertEquals(Outcome.Failure(FetchError.INVALID_DATA), repository.refreshDetail("KR", language))
        fixture.ok(koreaPath, "<html>")
        assertEquals(Outcome.Failure(FetchError.UNAVAILABLE), repository.refreshDetail("KR", language))

        assertEquals(
            listOf("ServerError" to "422 VALIDATION_FAILED", "MappingError" to null, "DecodingError" to null),
            fixture.reported.map { it.type to it.code },
        )
        assertTrue(fixture.reported.none { "KR" in it.toString() })
        assertEquals(emptyList<String>(), fixture.store.keys())
    }

    @Test
    fun `해석하지 못하는 저장본은 없는 것으로 읽고 보고한다`() = runTest {
        val repository = fixture.today(backgroundScope)
        val badDate = """{"savedOn":"2026-11-28","payload":${todayJson("x", "KR")}}"""
        for (text in listOf("not json", badDate)) {
            fixture.reported.clear()
            fixture.store.write("today_2026-11-28", text)
            assertNull(repository.cachedCountry(day))
            assertEquals(listOf("Unreadable"), fixture.reported.map { it.type })
        }
    }

    @Test
    fun `파일 이름에 쓸 수 없는 나라 코드는 저장하지 않는다`() = runTest {
        fixture.ok("/countries/..%2FKR?lang=zh-Hans", COUNTRY_JSON)
        val repository = fixture.countries(backgroundScope)
        assertNotNull(repository.refreshDetail("../KR", language).valueOrNull())
        assertNull(repository.cachedDetail("../KR", language))
        assertEquals(emptyList<String>(), fixture.store.keys())
    }

    @Test
    fun `겹친 요청은 한 번만 보내고 끝난 뒤에는 새로 보낸다`() = runTest {
        fixture.ok(todayPath, todayJson("2026-11-28", "KR"))
        val repository = fixture.today(backgroundScope)
        val results = List(3) { async { repository.refreshCountry(day) } }.awaitAll()
        assertEquals(1, results.distinct().size)
        assertEquals(1, fixture.requests.size)
        repository.refreshCountry(day)
        assertEquals(2, fixture.requests.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `먼저 부른 쪽이 취소돼도 함께 기다리는 쪽은 결과를 받는다`() = runTest {
        fixture.ok(todayPath, todayJson("2026-11-28", "KR"))
        val repository = fixture.today(backgroundScope)
        val first = launch { repository.refreshCountry(day) }
        val second = async { repository.refreshCountry(day) }
        runCurrent()
        first.cancelAndJoin()
        assertEquals("KR", second.await().valueOrNull()?.iso2)
        assertEquals(1, fixture.requests.size)
    }
}
