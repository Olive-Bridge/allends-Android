package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.CountryDetail
import com.olivebridge.allends.core.domain.ImageScale
import com.olivebridge.allends.core.domain.Religion
import com.olivebridge.allends.core.network.CountryDetailDto
import com.olivebridge.allends.core.network.CountryListDto
import com.olivebridge.allends.core.network.WorldDto
import java.time.Instant
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ResponseMappingTest {
    private val json = Json { ignoreUnknownKeys = true }

    private fun detail(old: String = "", new: String = ""): CountryDetail? {
        check(old in COUNTRY_JSON)
        val dto = json.decodeFromString<CountryDetailDto>(
            if (old.isEmpty()) COUNTRY_JSON else COUNTRY_JSON.replace(old, new),
        )
        return mapOrNull { dto.toDomain() }
    }

    @Test
    fun `나라 상세의 값을 해석한다`() {
        val result = requireNotNull(detail())
        assertEquals(Continent.ASIA, result.continent)
        val stats = requireNotNull(result.stats)
        assertEquals("0.9".toBigDecimal(), stats.unreachedPopulation.percent)
        assertEquals(Religion.NONRELIGIOUS, stats.primaryReligion)
        assertEquals(Instant.parse("2026-12-20T15:37:53.934788Z"), stats.fetchedAt)
        val content = requireNotNull(result.content)
        assertEquals(AppLanguage.KOREAN, content.language)
        assertEquals(LocalDate.parse("2026-11-30"), content.reviewedOn)
        assertEquals("https://cdn.example.com/h@3x.png", result.map.highlight[ImageScale.X3])
    }

    @Test
    fun `서버가 비울 수 있는 값은 없어도 된다`() {
        val dto = json.decodeFromString<CountryDetailDto>(COUNTRY_JSON).copy(stats = null, content = null, photo = null)
        val result = dto.toDomain()
        assertNull(result.stats)
        assertNull(result.content)
        assertNull(result.photo)
        assertNull(detail("\"2026-11-30\"", "null")?.content?.reviewedOn)
    }

    @Test
    fun `앱이 모르는 종교와 지역과 배율은 무시한다`() {
        assertEquals(Religion.UNKNOWN, detail("\"nonreligious\",", "\"new\",")?.stats?.primaryReligion)
        assertNotNull(detail("\"asia\"", "\"moon\""))
        assertEquals(setOf(ImageScale.X2), detail("\"3x\"", "\"4x\"")?.map?.base?.keys)
    }

    @Test
    fun `형식이 틀린 값은 해석하지 않는다`() {
        val broken = listOf(
            "\"29.9\"" to "\"1e2\"",
            "\"29.9\"" to "\"29,9\"",
            "\"lang\":\"ko\"" to "\"lang\":\"de\"",
            "https://cdn.example.com/b@2x.png" to "not a url",
            "https://cdn.example.com/a.jpg" to "javascript:alert(1)",
            "2026-11-26" to "2026-02-30",
            "2026-12-20T15:37:53.934788Z" to "2026-12-20",
        )
        for ((old, new) in broken) assertNull(new, detail(old, new))
    }

    @Test
    fun `모든 종교와 지역의 이름이 서버와 같다`() {
        val religions = listOf(
            "christianity",
            "islam",
            "buddhism",
            "hinduism",
            "ethnic",
            "nonreligious",
            "other",
            "unknown",
        )
        assertEquals(religions, Religion.entries.map { it.key })
        val regions = Continent.entries.joinToString(",") { """{"iso2":"KR","m49_region":"${it.key}"}""" }
        val list = json.decodeFromString<CountryListDto>("""{"countries":[$regions]}""").toDomain()
        assertEquals(Continent.entries.toList(), list.map { it.continent })
    }

    @Test
    fun `세계 현황을 해석한다`() {
        val world = json.decodeFromString<WorldDto>(WORLD_JSON).toDomain()
        assertEquals("32.1".toBigDecimal(), world.christianPercent)
        assertEquals(Instant.parse("2026-12-20T15:37:53Z"), world.fetchedAt)
    }
}
