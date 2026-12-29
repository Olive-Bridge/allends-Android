package com.olivebridge.allends.core.navigation

import com.olivebridge.allends.core.domain.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountryLinkTest {
    @Test
    fun `공유 주소는 대문자 코드와 서버의 언어 값을 쓴다`() {
        assertEquals(
            listOf("ko", "en", "es", "pt", "zh-Hans", "zh-Hant", "fr")
                .map { "https://allends.olivebridge.net/world/countries/MM?lang=$it" },
            AppLanguage.entries.map { countryLink("mm", it) },
        )
    }

    @Test
    fun `공유한 주소를 다시 읽으면 그 나라다`() {
        AppLanguage.entries.forEach { assertEquals("MM", linkedCountryOrNull(countryLink("MM", it))) }
    }

    @Test
    fun `소문자 코드와 끝의 빗금과 쿼리를 받는다`() {
        listOf(
            "https://allends.olivebridge.net/world/countries/MM",
            "https://allends.olivebridge.net/world/countries/mm",
            "https://allends.olivebridge.net/world/countries/MM/",
            "https://allends.olivebridge.net/world/countries/mm/?lang=zh-Hans&utm_source=x#top",
            "https://allends.olivebridge.net/world/countries/MM?lang=ko&src=a|b",
            "https://allends.olivebridge.net/world/countries/MM?src={a b}^100%",
            "https://allends.olivebridge.net/world/countries/MM#a|b?c",
            "HTTPS://AllEnds.OliveBridge.net/world/countries/MM",
        ).forEach { assertEquals(it, "MM", linkedCountryOrNull(it)) }
    }

    @Test
    fun `다른 주소와 틀린 코드는 받지 않는다`() {
        listOf(
            "",
            "mailto:a@example.com",
            "/world/countries/MM",
            "http://allends.olivebridge.net/world/countries/MM",
            "allends://world/countries/MM",
            "https://example.com/world/countries/MM",
            "https://allends.olivebridge.net.example.com/world/countries/MM",
            "https://example.com?https://allends.olivebridge.net/world/countries/MM",
            "https://example.com#@allends.olivebridge.net/world/countries/MM",
            "https://allends.olivebridge.net@example.com/world/countries/MM",
            "https://allends.olivebridge.net",
            "https://allends.olivebridge.net/countries/MM",
            "https://allends.olivebridge.net/world/countries/",
            "https://allends.olivebridge.net/world/countries/MMR",
            "https://allends.olivebridge.net/world/countries/M1",
            "https://allends.olivebridge.net/world/countries/%4D%4D",
            "https://allends.olivebridge.net/world/countries/MM/photo",
            "https://allends.olivebridge.net/world/countries/MM//",
            "https://allends.olivebridge.net/world/countries/M M",
        ).forEach { assertNull(it, linkedCountryOrNull(it)) }
    }
}
