package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 기획서 "디자인" 표의 값. 전체 색 토큰은 디자인 시스템 단계에서 옮긴다.
private val LightColors = lightColorScheme(
    primary = Color(0xFF566FB3),
    onPrimary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF3F5FC),
    onSecondaryContainer = Color(0xFF566FB3),
    background = Color(0xFFFBF6EF),
    onBackground = Color(0xFF2A2D3A),
    surface = Color(0xFFFBF6EF),
    onSurface = Color(0xFF2A2D3A),
    onSurfaceVariant = Color(0xFF74706A),
    surfaceContainer = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA7B4DA),
    onPrimary = Color(0xFF161513),
    secondaryContainer = Color(0xFF272830),
    onSecondaryContainer = Color(0xFFA7B4DA),
    background = Color(0xFF161513),
    onBackground = Color(0xFFECE8E1),
    surface = Color(0xFF161513),
    onSurface = Color(0xFFECE8E1),
    onSurfaceVariant = Color(0xFFA8A29A),
    surfaceContainer = Color(0xFF201F1C),
)

@Composable
fun AllEndsTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, content = content)
}
