package com.olivebridge.allends.feature.world

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.countryprofile.DefinitionInfoButton
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.formatCount
import com.olivebridge.allends.core.countryprofile.formatPercent
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.PartOfTotal
import com.olivebridge.allends.core.domain.WorldStats
import java.math.BigDecimal

/** 강조색 바탕의 2×2 수치. 제목은 화면 제목이 대신한다. */
@Composable
internal fun WorldSummaryCard(stats: WorldStats, onShowDefinition: () -> Unit) {
    val colors = AllEndsTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.accentFill, RoundedCornerShape(Radius.lg))
            .padding(start = Spacing.xl, top = Spacing.xl, end = Spacing.xl, bottom = Spacing.xs),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Stat(
                    stringResource(R.string.world_unreached_population),
                    stats.unreachedPopulation.percent,
                    fraction(stats.unreachedPopulation, stringResource(R.string.world_unit_people)),
                    Modifier.weight(1f),
                )
                Stat(
                    stringResource(R.string.world_unreached_groups),
                    stats.unreachedGroups.percent,
                    fraction(stats.unreachedGroups, stringResource(R.string.world_unit_groups)),
                    Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Stat(
                    stringResource(R.string.world_languages),
                    stats.languagesWithoutResources.percent,
                    fraction(stats.languagesWithoutResources, stringResource(R.string.world_unit_languages)),
                    Modifier.weight(1f),
                )
                Stat(
                    stringResource(R.string.world_christians),
                    stats.christianPercent,
                    detail = null,
                    Modifier.weight(1f),
                )
            }
        }
        Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.world_source), color = colors.onAccent, style = AppTypography.footnote)
            // 누르는 자리는 48dp 로 두고 아이콘만 카드 안쪽 여백에 맞춘다.
            DefinitionInfoButton(colors.onAccent, onShowDefinition, Modifier.offset(x = 14.dp))
        }
    }
}

@Composable
private fun Stat(title: String, percent: BigDecimal, detail: String?, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Text(title, color = colors.onAccentSecondary, style = AppTypography.caption)
        Text(
            formatPercent(percent, currentAppLanguage.locale),
            color = colors.onAccent,
            style = AppTypography.figureLarge,
        )
        if (detail != null) Text(detail, color = colors.onAccentSecondary, style = AppTypography.caption)
    }
}

@Composable
private fun fraction(value: PartOfTotal, unit: String): String {
    val locale = currentAppLanguage.locale
    return stringResource(
        R.string.world_fraction,
        formatCount(value.part, locale),
        formatCount(value.total, locale),
        unit,
    )
}
