package com.olivebridge.allends.core.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** 이동할 수 있는 화면. 값에는 식별자만 담는다. 화면으로 바꾸는 것은 app 모듈이다. */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Today : Route

    @Serializable
    data object World : Route

    @Serializable
    data object MyPrayer : Route

    @Serializable
    data object Settings : Route

    /** 나라별 기도(자세히). */
    @Serializable
    data object PrayedCountries : Route

    /** 월별 기도(월별 보기). */
    @Serializable
    data object MonthlyPrayers : Route

    /** 앱 언어 고르기. */
    @Serializable
    data object Language : Route

    /** 오류 신고. */
    @Serializable
    data object Report : Route

    /** 개인정보 처리방침. */
    @Serializable
    data object PrivacyPolicy : Route

    /** 나라 상세. */
    @Serializable
    data class Country(val iso2: String) : Route
}
