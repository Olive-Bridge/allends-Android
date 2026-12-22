package com.olivebridge.allends.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun `기기 언어 태그를 앱 언어로 바꾼다`() {
        val expected = mapOf(
            "ko-KR" to AppLanguage.KOREAN,
            "en-US" to AppLanguage.ENGLISH,
            "es-419" to AppLanguage.SPANISH,
            "pt-BR" to AppLanguage.PORTUGUESE,
            "pt-PT" to AppLanguage.PORTUGUESE,
            "fr-CA" to AppLanguage.FRENCH,
            "zh" to AppLanguage.SIMPLIFIED_CHINESE,
            "zh-Hans-CN" to AppLanguage.SIMPLIFIED_CHINESE,
            "zh-Hans-US" to AppLanguage.SIMPLIFIED_CHINESE,
            "zh-CN" to AppLanguage.SIMPLIFIED_CHINESE,
            "zh-SG" to AppLanguage.SIMPLIFIED_CHINESE,
            "zh-Hant-TW" to AppLanguage.TRADITIONAL_CHINESE,
            "zh-Hant-HK" to AppLanguage.TRADITIONAL_CHINESE,
            "zh-TW" to AppLanguage.TRADITIONAL_CHINESE,
            "zh-HK" to AppLanguage.TRADITIONAL_CHINESE,
            "zh-MO" to AppLanguage.TRADITIONAL_CHINESE,
            "yue-Hant-HK" to AppLanguage.TRADITIONAL_CHINESE,
            "yue-Hans-CN" to AppLanguage.SIMPLIFIED_CHINESE,
        )
        assertEquals(expected, expected.mapValues { AppLanguage.resolve(listOf(it.key)) })
    }

    @Test
    fun `앞의 언어가 없으면 다음 언어를 본다`() {
        assertEquals(AppLanguage.FRENCH, AppLanguage.resolve(listOf("de-DE", "fr-FR")))
    }

    @Test
    fun `맞는 언어가 없거나 목록이 비면 영어다`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolve(listOf("de-DE", "ja-JP")))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.resolve(emptyList()))
    }
}
