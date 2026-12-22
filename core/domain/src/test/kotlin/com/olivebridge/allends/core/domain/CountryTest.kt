package com.olivebridge.allends.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CountryTest {
    private fun shares(vararg values: Pair<Religion, String>) =
        values.map { (religion, percent) -> ReligionShare(religion, percent.toBigDecimal()) }

    @Test
    fun `대문자 두 글자만 국기가 된다`() {
        assertEquals("🇰🇷", countryFlag("KR"))
        assertEquals("🇲🇲", countryFlag("MM"))
        for (code in listOf("kr", "K", "KOR", "", "K1", "가나")) assertNull(code, countryFlag(code))
    }

    @Test
    fun `기독교는 0 이어도 맨 앞이다`() {
        assertEquals(
            shares(Religion.CHRISTIANITY to "0", Religion.ISLAM to "99", Religion.OTHER to "1"),
            religionBreakdown(shares(Religion.ISLAM to "99", Religion.OTHER to "1")),
        )
    }

    @Test
    fun `큰 종교 둘만 비율 순으로 두고 나머지는 기타로 합친다`() {
        assertEquals(
            shares(
                Religion.CHRISTIANITY to "30",
                Religion.BUDDHISM to "38",
                Religion.NONRELIGIOUS to "22",
                Religion.OTHER to "10",
            ),
            religionBreakdown(
                shares(
                    Religion.BUDDHISM to "38",
                    Religion.CHRISTIANITY to "30",
                    Religion.NONRELIGIOUS to "22",
                    Religion.ETHNIC to "7",
                    Religion.ISLAM to "2",
                    Religion.OTHER to "1",
                ),
            ),
        )
    }

    @Test
    fun `기타와 미상은 큰 종교가 되지 않는다`() {
        assertEquals(
            shares(Religion.CHRISTIANITY to "2", Religion.ISLAM to "8", Religion.OTHER to "90.8"),
            religionBreakdown(
                shares(
                    Religion.OTHER to "90.6",
                    Religion.ISLAM to "8",
                    Religion.CHRISTIANITY to "2",
                    Religion.UNKNOWN to "0.2",
                ),
            ),
        )
    }

    @Test
    fun `남는 종교가 없으면 기타 칸이 없다`() {
        val two = shares(Religion.CHRISTIANITY to "60", Religion.NONRELIGIOUS to "40")
        assertEquals(two, religionBreakdown(two))
    }
}
