package com.olivebridge.allends.feature.myprayer

import android.icu.text.NumberFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import java.util.Locale

/** 기도한 나라의 비율과 진행 막대. */
@Composable
internal fun PrayedCountriesCard(prayed: Int, total: Int, onShowDetail: () -> Unit) {
    val colors = AllEndsTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(Radius.md))
            .padding(start = Spacing.lg, top = Spacing.xs, end = Spacing.lg, bottom = Spacing.xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.prayer_countries),
                Modifier.weight(1f).padding(vertical = Spacing.sm),
                color = colors.textSecondary,
                style = AppTypography.caption,
            )
            CardDetailButton(stringResource(R.string.prayer_details), onShowDetail)
        }
        PrayedShare(prayed, total)
        PrayedProgressBar(prayed.toFloat() / total, Modifier.padding(top = Spacing.md))
    }
}

/** "11.7%  23 / 197개국" */
@Composable
internal fun PrayedShare(prayed: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    FlowRow(
        modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            formatShare(prayed, total, currentAppLanguage.locale),
            Modifier.alignByBaseline(),
            color = colors.accent,
            style = AppTypography.figureLarge,
        )
        Text(
            stringResource(R.string.prayer_fraction, prayed, total),
            Modifier.alignByBaseline(),
            color = colors.textSecondary,
            style = AppTypography.bodySmall,
        )
    }
}

/** 소수 [decimals] 자리까지의 백분율. 끝자리 0 은 지운다("0%", "11.7%"). */
internal fun formatShare(part: Int, total: Int, locale: Locale, decimals: Int = 1): String =
    NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = decimals }.format(part.toDouble() / total)
