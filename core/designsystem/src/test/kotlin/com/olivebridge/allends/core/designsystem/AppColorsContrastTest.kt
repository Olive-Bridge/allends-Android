package com.olivebridge.allends.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Test

/** WCAG AA 대비. iOS 의 ColorTokenContrastPairs 와 같은 조합과 기준이다. */
class AppColorsContrastTest {
    private class Pair(
        val name: String,
        val minimum: Double,
        val foreground: (AppColors) -> Color,
        val background: (AppColors) -> Color,
    )

    private val pairs = listOf(
        Pair("textPrimary / background", TEXT, { it.textPrimary }, { it.background }),
        Pair("textPrimary / surface", TEXT, { it.textPrimary }, { it.surface }),
        Pair("textPrimary / accentTint", TEXT, { it.textPrimary }, { it.accentTint }),
        Pair("textSecondary / background", TEXT, { it.textSecondary }, { it.background }),
        Pair("textSecondary / surface", TEXT, { it.textSecondary }, { it.surface }),
        Pair("textSecondary / accentTint", TEXT, { it.textSecondary }, { it.accentTint }),
        Pair("accent / background", TEXT, { it.accent }, { it.background }),
        Pair("accent / surface", TEXT, { it.accent }, { it.surface }),
        Pair("accent / accentSubtle", TEXT, { it.accent }, { it.accentSubtle }),
        Pair("onAccent / accentFill", TEXT, { it.onAccent }, { it.accentFill }),
        Pair("onAccent / accentFillPressed", TEXT, { it.onAccent }, { it.accentFillPressed }),
        Pair("prayerNumber", TEXT, { it.prayerNumber }, { it.prayerNumberBackground }),
        Pair("success / successSubtle", TEXT, { it.success }, { it.successSubtle }),
        Pair("warning / warningSubtle", TEXT, { it.warning }, { it.warningSubtle }),
        Pair("danger / dangerSubtle", TEXT, { it.danger }, { it.dangerSubtle }),
        Pair("onAccentSecondary / accentFill", BOLD_ON_ACCENT, { it.onAccentSecondary }, { it.accentFill }),
        Pair("textTertiary / background", LARGE_OR_SHAPE, { it.textTertiary }, { it.background }),
        Pair("accent / accentTint", LARGE_OR_SHAPE, { it.accent }, { it.accentTint }),
        Pair("borderStrong / surface", LARGE_OR_SHAPE, { it.borderStrong }, { it.surface }),
        Pair("danger / background", LARGE_OR_SHAPE, { it.danger }, { it.background }),
    )

    @Test
    fun `라이트 색이 대비 기준을 지킨다`() = assertEquals(emptyList<String>(), failures(LightAppColors))

    @Test
    fun `다크 색이 대비 기준을 지킨다`() = assertEquals(emptyList<String>(), failures(DarkAppColors))

    @Test
    fun `대비 계산이 알려진 값과 같다`() {
        assertEquals(4.54, contrast(Color(0xFF767676), Color.White), 0.01)
    }

    private fun failures(colors: AppColors) = pairs.mapNotNull { pair ->
        val ratio = contrast(pair.foreground(colors), pair.background(colors))
        if (ratio < pair.minimum) "${pair.name}: $ratio < ${pair.minimum}" else null
    }

    private fun contrast(first: Color, second: Color): Double {
        val (dark, light) = listOf(first.luminance(), second.luminance()).sorted()
        return (light + 0.05) / (dark + 0.05)
    }

    private companion object {
        const val TEXT = 4.5
        const val LARGE_OR_SHAPE = 3.0
        const val BOLD_ON_ACCENT = 3.5
    }
}
