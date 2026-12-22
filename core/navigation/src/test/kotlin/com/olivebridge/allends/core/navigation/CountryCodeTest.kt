package com.olivebridge.allends.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountryCodeTest {
    @Test
    fun `두 글자 영문은 대문자로 바꾼다`() {
        assertEquals("KR", countryCodeOrNull("KR"))
        assertEquals("KR", countryCodeOrNull("kr"))
    }

    @Test
    fun `형식이 아니면 받지 않는다`() {
        listOf("", "K", "KOR", "K1", "한국", "ß", "ﬀ", "K ").forEach { assertNull(it, countryCodeOrNull(it)) }
    }
}
