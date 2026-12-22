package com.olivebridge.allends.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalAppColors = staticCompositionLocalOf { LightAppColors }

object AllEndsTheme {
    val colors: AppColors
        @Composable @ReadOnlyComposable
        get() = LocalAppColors.current
}

@Composable
fun AllEndsTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkAppColors else LightAppColors
    MaterialTheme(colorScheme = colors.toMaterial(darkTheme), typography = MaterialTypography) {
        CompositionLocalProvider(
            LocalAppColors provides colors,
            // Material 의 기본값은 검정이라, 색을 지정하지 않은 글자가 다크에서 보이지 않는다.
            LocalContentColor provides colors.textPrimary,
            content = content,
        )
    }
}

/** Material 컴포넌트(탭 막대, 스위치, 대화상자)가 따로 지정하지 않아도 앱 색으로 보이게 한다. */
private fun AppColors.toMaterial(darkTheme: Boolean) = (if (darkTheme) darkColorScheme() else lightColorScheme()).copy(
    primary = accent,
    onPrimary = if (darkTheme) background else onAccent,
    primaryContainer = accentTint,
    onPrimaryContainer = accent,
    secondary = accent,
    secondaryContainer = accentTint,
    onSecondaryContainer = accent,
    background = background,
    onBackground = textPrimary,
    surface = background,
    onSurface = textPrimary,
    surfaceVariant = surfaceMuted,
    onSurfaceVariant = textSecondary,
    surfaceTint = accent,
    surfaceContainerLowest = surface,
    surfaceContainerLow = backgroundElevated,
    surfaceContainer = surface,
    surfaceContainerHigh = backgroundElevated,
    surfaceContainerHighest = surfaceMuted,
    error = danger,
    errorContainer = dangerSubtle,
    onErrorContainer = danger,
    outline = borderStrong,
    outlineVariant = border,
)

private val MaterialTypography = Typography(
    headlineSmall = AppTypography.titleLarge,
    titleLarge = AppTypography.titleMedium,
    titleMedium = AppTypography.titleSmall,
    titleSmall = AppTypography.label,
    bodyLarge = AppTypography.bodyLarge,
    bodyMedium = AppTypography.bodyMedium,
    bodySmall = AppTypography.bodySmall,
    labelLarge = AppTypography.label,
    labelMedium = AppTypography.caption,
    labelSmall = AppTypography.footnote,
)
