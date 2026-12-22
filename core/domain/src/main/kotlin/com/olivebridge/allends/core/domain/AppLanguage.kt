package com.olivebridge.allends.core.domain

import java.util.Locale

/** 앱이 지원하는 언어. [tag] 는 서버의 `lang` 값과 같다. */
enum class AppLanguage(val tag: String) {
    KOREAN("ko"),
    ENGLISH("en"),
    SPANISH("es"),
    PORTUGUESE("pt"),
    SIMPLIFIED_CHINESE("zh-Hans"),

    /** 대만 표기. */
    TRADITIONAL_CHINESE("zh-Hant"),
    FRENCH("fr"),
    ;

    companion object {
        /** 기기 언어가 7개 언어에 없을 때 쓰는 언어. */
        val FALLBACK = ENGLISH

        fun fromTag(tag: String): AppLanguage? = entries.find { it.tag == tag }

        /** 기기 선호 언어 목록(BCP 47)에서 처음 맞는 앱 언어를 고른다. */
        fun resolve(preferredTags: List<String>): AppLanguage =
            preferredTags.firstNotNullOfOrNull { match(Locale.forLanguageTag(it)) } ?: FALLBACK

        private fun match(locale: Locale): AppLanguage? = when (locale.language) {
            "zh" -> chinese(locale) ?: SIMPLIFIED_CHINESE

            // 광둥어는 앱에 따로 없어 같은 한자 표기로 보낸다.
            "yue" -> chinese(locale) ?: TRADITIONAL_CHINESE

            else -> fromTag(locale.language)
        }

        private fun chinese(locale: Locale): AppLanguage? = when {
            locale.script == "Hans" -> SIMPLIFIED_CHINESE
            locale.script == "Hant" -> TRADITIONAL_CHINESE
            locale.country in setOf("CN", "SG") -> SIMPLIFIED_CHINESE
            locale.country in setOf("TW", "HK", "MO") -> TRADITIONAL_CHINESE
            else -> null
        }
    }
}
