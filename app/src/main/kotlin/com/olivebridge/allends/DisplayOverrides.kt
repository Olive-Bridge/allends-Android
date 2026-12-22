package com.olivebridge.allends

import android.app.Activity
import android.app.LocaleManager
import android.app.UiModeManager
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.DisplayPreferences

/**
 * 고른 표시 설정 가운데 시스템이 기억해 주지 않는 것. 화면을 만들 때 기기 설정 위에 덮어쓴다.
 *
 * 화면 모드는 Android 12, 앱 언어는 Android 13 부터 시스템에 맡긴다([applyToSystem]).
 */
fun DisplayPreferences.toOverrides(sdk: Int = Build.VERSION.SDK_INT) = Configuration().also { overrides ->
    // 0 은 "덮어쓰지 않음"이다. 새 Configuration 의 기본값은 1 배다.
    overrides.fontScale = textSize.scale ?: 0f
    if (sdk < Build.VERSION_CODES.S) {
        overrides.uiMode = when (appearance) {
            AppearanceMode.SYSTEM -> Configuration.UI_MODE_NIGHT_UNDEFINED
            AppearanceMode.LIGHT -> Configuration.UI_MODE_NIGHT_NO
            AppearanceMode.DARK -> Configuration.UI_MODE_NIGHT_YES
        }
    }
    if (sdk < Build.VERSION_CODES.TIRAMISU) language?.let { overrides.setLocale(it.locale) }
}

/** 시스템이 기억하는 설정을 넘긴다. 달라진 것이 있으면 시스템이 화면을 다시 만든다. */
fun DisplayPreferences.applyToSystem(activity: Activity) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        activity.getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (appearance) {
                // 앱마다 정하는 값에서 AUTO 는 기기 설정을 따른다는 뜻이다.
                AppearanceMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO

                AppearanceMode.LIGHT -> UiModeManager.MODE_NIGHT_NO

                AppearanceMode.DARK -> UiModeManager.MODE_NIGHT_YES
            },
        )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        language?.let {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList(it.locale)
        }
    }
}
