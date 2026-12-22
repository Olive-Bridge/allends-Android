package com.olivebridge.allends.core.domain

import kotlinx.coroutines.flow.Flow

/** 화면 모드. [SYSTEM] 은 기기 설정을 따른다. */
enum class AppearanceMode { SYSTEM, LIGHT, DARK }

/** 글자 크기. [scale] 은 기본 크기에 곱하는 값이고, null 이면 기기 설정을 따른다. */
enum class TextSize(val scale: Float?) {
    SYSTEM(null),
    SMALL(0.88f),
    STANDARD(1f),
    LARGE(1.24f),
}

/** 앱 안에서 고른 표시 설정. */
data class DisplayPreferences(
    val appearance: AppearanceMode = AppearanceMode.SYSTEM,
    val textSize: TextSize = TextSize.SYSTEM,
    /**
     * 앱이 직접 적용할 언어. 고르지 않았으면 null 이고 기기 언어를 따른다.
     *
     * Android 13 부터는 시스템의 앱별 언어에 넘기고 비운다. 시스템 설정에서 바꾼 언어와 어긋나지 않게 하기 위해서다.
     */
    val language: AppLanguage? = null,
)

interface DisplayPreferencesRepository {
    val preferences: Flow<DisplayPreferences>

    /** 지금 저장된 설정을 [change] 의 결과로 바꾼다. */
    suspend fun update(change: (DisplayPreferences) -> DisplayPreferences)
}
