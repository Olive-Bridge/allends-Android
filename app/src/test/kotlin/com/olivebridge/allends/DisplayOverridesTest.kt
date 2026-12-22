package com.olivebridge.allends

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import com.olivebridge.allends.core.countryprofile.appLanguage
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.TextSize
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 시스템이 앱별 설정을 기억해 주지 않는 가장 낮은 버전에서 본다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26], qualifiers = "fr-notnight", application = android.app.Application::class)
class DisplayOverridesTest {
    class Screen : Activity() {
        override fun attachBaseContext(newBase: Context) {
            super.attachBaseContext(newBase)
            applyOverrideConfiguration(preferences.toOverrides())
        }
    }

    private fun screen(chosen: DisplayPreferences): Configuration {
        preferences = chosen
        return Robolectric.buildActivity(Screen::class.java).create().get().resources.configuration
    }

    private val Configuration.isNight
        get() = uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    @Test
    fun `고르지 않으면 기기 설정을 따른다`() {
        val screen = screen(DisplayPreferences())
        assertEquals(
            Triple(AppLanguage.FRENCH, false, 1f),
            Triple(screen.appLanguage, screen.isNight, screen.fontScale),
        )
    }

    @Test
    fun `고른 화면 모드와 글자 크기와 언어로 화면을 만든다`() {
        for (language in AppLanguage.entries) {
            val screen = screen(DisplayPreferences(AppearanceMode.DARK, TextSize.LARGE, language))
            assertEquals(Triple(language, true, 1.24f), Triple(screen.appLanguage, screen.isNight, screen.fontScale))
        }
    }

    @Test
    fun `시스템이 기억하는 버전에서는 글자 크기만 덮어쓴다`() {
        val chosen = DisplayPreferences(AppearanceMode.DARK, TextSize.SMALL, AppLanguage.KOREAN)
        assertEquals(DisplayPreferences(textSize = TextSize.SMALL).toOverrides(33), chosen.toOverrides(33))
        assertEquals(AppLanguage.KOREAN, chosen.toOverrides(31).appLanguage)
    }

    private companion object {
        var preferences = DisplayPreferences()
    }
}
