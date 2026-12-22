package com.olivebridge.allends.core.countryprofile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.CountryStats
import com.olivebridge.allends.core.domain.PartOfTotal
import com.olivebridge.allends.core.domain.ReligionShare
import com.olivebridge.allends.core.domain.religionBreakdown

/** 인구, 주요 종교, 미전도 수치, 종교 비율. */
@Composable
internal fun InfoCard(stats: CountryStats, onShowDefinition: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(Radius.lg))
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            Fact(
                stringResource(R.string.cp_population),
                stringResource(R.string.cp_people_count, formatCount(stats.population, currentAppLanguage.locale)),
                Modifier.weight(1f),
            )
            Fact(
                stringResource(R.string.cp_primary_religion),
                stringResource(stats.primaryReligion.label),
                Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
            UnreachedStat(
                stringResource(R.string.cp_unreached_population),
                stats.unreachedPopulation,
                stringResource(R.string.cp_unit_people),
                Modifier.weight(1f),
            )
            Box(Modifier.weight(1f)) {
                UnreachedStat(
                    stringResource(R.string.cp_unreached_groups),
                    stats.unreachedGroups,
                    stringResource(R.string.cp_unit_groups),
                )
                // 누르는 자리는 48dp 로 두고 아이콘만 칸의 모서리에 맞춘다.
                IconButton(onShowDefinition, Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-14).dp)) {
                    Icon(
                        painterResource(R.drawable.cp_ic_info),
                        stringResource(R.string.cp_show_definition),
                        Modifier.size(IconSize.md),
                        colors.textTertiary,
                    )
                }
            }
        }
        HorizontalDivider(color = colors.separator)
        val shares = remember(stats) { religionBreakdown(stats.religions) }
        ReligionBar(shares)
        ReligionLegend(shares)
    }
}

@Composable
private fun Fact(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Text(label, color = colors.textSecondary, style = AppTypography.caption)
        Text(value, color = colors.textPrimary, style = AppTypography.figureSmall)
    }
}

@Composable
private fun UnreachedStat(title: String, stat: PartOfTotal, unit: String, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    val locale = currentAppLanguage.locale
    Column(
        modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Text(title, color = colors.textSecondary, style = AppTypography.caption)
        Text(formatPercent(stat.percent, locale), color = colors.accent, style = AppTypography.figureLarge)
        Text(
            stringResource(R.string.cp_fraction, formatCount(stat.part, locale), formatCount(stat.total, locale), unit),
            color = colors.textSecondary,
            style = AppTypography.caption,
        )
    }
}

@Composable
private fun ReligionBar(shares: List<ReligionShare>) {
    val colors = AllEndsTheme.colors
    val locale = currentAppLanguage.locale
    val description = shares.map { "${stringResource(it.religion.label)} ${formatPercent(it.percent, locale)}" }
        .joinToString()
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(14.dp)
            .clip(CircleShape)
            .semantics { contentDescription = description },
    ) {
        val gap = 2.dp.toPx()
        val widths = barWidths(shares.map { it.percent.toFloat() }, size.width, gap, minimum = 3.dp.toPx())
        var x = 0f
        shares.zip(widths).forEach { (share, width) ->
            drawRect(share.religion.color(colors), Offset(x, 0f), Size(width, size.height))
            x += width + gap
        }
    }
}

/** 아주 작은 칸에도 [minimum] 을 먼저 주고, 남은 폭을 나머지 칸에 비율대로 나눈다. */
internal fun barWidths(percents: List<Float>, total: Float, gap: Float, minimum: Float): List<Float> {
    val available = maxOf(0f, total - gap * (percents.size - 1))
    val sum = percents.sum()
    if (sum <= 0f) return percents.map { available / percents.size }
    val raw = percents.map { available * it / sum }
    val (small, large) = raw.partition { it < minimum }
    val scale = if (large.isEmpty()) 0f else maxOf(0f, available - small.size * minimum) / large.sum()
    return raw.map { if (it < minimum) minimum else it * scale }
}

/** 막대가 같은 내용을 읽어 주므로 화면 읽기에서는 뺀다. */
@Composable
private fun ReligionLegend(shares: List<ReligionShare>) {
    // 글자를 크게 키우면 두 열에서는 종교 이름이 낱말 중간에서 끊긴다.
    val columns = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
    Column(Modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        shares.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                row.forEach { LegendItem(it, Modifier.weight(1f)) }
                if (row.size < columns) Box(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegendItem(share: ReligionShare, modifier: Modifier = Modifier) {
    val colors = AllEndsTheme.colors
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Swatch(share.religion.color(colors))
        Text(
            stringResource(share.religion.label),
            Modifier.weight(1f),
            color = colors.textPrimary,
            style = AppTypography.bodySmall,
        )
        Text(
            formatPercent(share.percent, currentAppLanguage.locale),
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            style = AppTypography.bodySmall,
        )
    }
}

@Composable
private fun Swatch(color: Color) {
    Box(Modifier.size(10.dp).background(color, RoundedCornerShape(3.dp)))
}
