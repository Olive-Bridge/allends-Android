package com.olivebridge.allends.core.countryprofile

import android.content.res.Resources
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.Continent
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** 지원하는 가장 낮은 버전과 대상 버전의 언어 데이터로 모두 본다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], qualifiers = "ko")
class CountryTextTest {
    private val resources: Resources get() = RuntimeEnvironment.getApplication().resources
    private val korean = Locale.KOREAN

    @Test
    fun `비율은 1퍼센트 미만만 소수 첫째 자리를 지킨다`() {
        val expected = mapOf(
            "0" to "0.0%",
            "0.8" to "0.8%",
            "0.96" to "1%",
            "1" to "1%",
            "29.9" to "29.9%",
            "96" to "96%",
        )
        assertEquals(expected, expected.mapValues { formatPercent(it.key.toBigDecimal(), korean) })
    }

    @Test
    fun `사람 수는 만부터 언어에 맞게 줄인다`() {
        val cases = listOf(
            Triple("ko", 13L, "13"),
            Triple("ko", 7_260L, "7,260"),
            Triple("ko", 16_419L, "1.64만"),
            Triple("ko", 41_000L, "4.1만"),
            Triple("ko", 487_000L, "48.7만"),
            Triple("ko", 51_530_000L, "5,153만"),
            Triple("ko", 3_420_000_000L, "34.2억"),
            Triple("ko", 3_638_000_000L, "36.38억"),
            Triple("en", 16_419L, "16.42K"),
            Triple("en", 1_642_000L, "1.64M"),
            Triple("en", 51_530_000L, "51.53M"),
            Triple("fr", 1_642_000L, "1,64\u00A0M"),
            Triple("zh-Hans", 51_530_000L, "5,153万"),
            Triple("zh-Hant", 12_750_000L, "1,275萬"),
        )
        assertEquals(
            cases.map { it.third },
            cases.map { (tag, value) -> formatCount(value, Locale.forLanguageTag(tag)) },
        )
    }

    @Test
    fun `날짜와 나라 이름은 앱 언어로 쓴다`() {
        val date = LocalDate.of(2026, 11, 26)
        assertEquals("11월 26일", monthAndDay(date, korean))
        assertEquals("2026. 11. 26.", numericDate(date, korean))
        assertEquals("대한민국", countryName("KR", korean))
        assertEquals("QM", countryName("QM", korean))
        assertEquals("Nov 26", monthAndDay(date, Locale.ENGLISH))
        assertEquals("26 nov.", monthAndDay(date, Locale.FRENCH))
        assertEquals("11月26日", monthAndDay(date, Locale.forLanguageTag("zh-Hans")))
        for (language in AppLanguage.entries) {
            assertEquals(language, AppLanguage.resolve(listOf(language.locale.toLanguageTag())))
        }
    }

    @Test
    fun `시각과 요일은 일곱 언어에서 모두 쓸 수 있다`() {
        val evening = LocalTime.of(21, 5)
        assertEquals("오후 9:05", formatTime(evening, korean, is24Hour = false))
        assertEquals("21:05", formatTime(evening, korean, is24Hour = true))
        assertEquals("12월 22일 화요일", dateWithWeekday(LocalDate.of(2026, 12, 22), korean))
        // 언어에 따라 "밤 9:05" 처럼 하루의 때를 쓰는 형식이 나와도 멈추지 않아야 한다.
        for (language in AppLanguage.entries) {
            for (hour in 0..23) {
                val text = formatTime(LocalTime.of(hour, 5), language.locale, is24Hour = false)
                assertTrue("$language $text", "05" in text)
            }
        }
    }

    @Test
    fun `지역은 아는 것만 쓴다`() {
        assertEquals("동아시아 · 아시아", regionLine(resources, "eastern_asia", Continent.ASIA))
        assertEquals("아시아", regionLine(resources, "atlantis", Continent.ASIA))
        assertEquals("동아시아", regionLine(resources, "eastern_asia", null))
        assertEquals("", regionLine(resources, "", null))
        assertEquals(22, SubregionLabels.size)
    }

    @Test
    fun `출처와 작성일은 있는 것만 쓴다`() {
        assertEquals("출처: A, B · 작성일 D", sourceLine(resources, listOf("A", "B"), "D"))
        assertEquals("출처: A", sourceLine(resources, listOf("A"), null))
        assertEquals("작성일 D", sourceLine(resources, emptyList(), "D"))
        assertNull(sourceLine(resources, emptyList(), null))
    }

    @Test
    fun `마지막 출처의 외는 앱 언어의 표기로 바꾼다`() {
        assertEquals("출처: A, B 외", sourceLine(resources, listOf("A", "B 외"), null))
        assertEquals("출처: A 외, B외", sourceLine(resources, listOf("A 외", "B외"), null))
        RuntimeEnvironment.setQualifiers("en")
        assertEquals("Source: A, B and others", sourceLine(resources, listOf("A", "B 외"), null))
    }

    @Test
    fun `받침에 따라 을과 를을 고른다`() {
        for (name in listOf("대한민국", "몽골", "일본", "네팔")) {
            assertEquals("${name}을 위해 기도했어요", prayTitle(resources, name))
        }
        for (name in listOf("미얀마", "라오스", "Korea")) {
            assertEquals("${name}를 위해 기도했어요", prayTitle(resources, name))
        }
    }
}
