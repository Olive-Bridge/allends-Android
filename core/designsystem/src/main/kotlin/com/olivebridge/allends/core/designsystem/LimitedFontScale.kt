package com.olivebridge.allends.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

/** 크기가 정해진 칸 안의 짧은 글자를 1.2배까지만 키운다. 읽는 글에는 쓰지 않는다. */
@Composable
fun LimitedFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val limited = Density(density.density, minOf(density.fontScale, MAX_FONT_SCALE))
    CompositionLocalProvider(LocalDensity provides limited, content)
}

private const val MAX_FONT_SCALE = 1.2f
