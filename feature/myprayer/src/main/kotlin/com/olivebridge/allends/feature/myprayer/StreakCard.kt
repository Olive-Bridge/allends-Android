package com.olivebridge.allends.feature.myprayer

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.LimitedFontScale
import com.olivebridge.allends.core.designsystem.R as DesignR
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.PrayerDayStatus
import com.olivebridge.allends.core.domain.PrayerSummary
import java.time.format.TextStyle

/** 연속 기록과 최근 7일. */
@Composable
internal fun StreakCard(summary: PrayerSummary) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(AllEndsTheme.colors.accentFill, RoundedCornerShape(Radius.lg))
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Headline(summary.streakDays)
        Row {
            summary.recentDays.forEachIndexed { index, status ->
                val daysAgo = summary.recentDays.lastIndex - index
                val label = if (daysAgo == 0) {
                    stringResource(R.string.prayer_today)
                } else {
                    summary.today.minusDays(daysAgo.toLong()).dayOfWeek
                        .getDisplayName(TextStyle.SHORT, currentAppLanguage.locale)
                }
                Day(label, status, isToday = daysAgo == 0, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Headline(streakDays: Int) {
    val color = AllEndsTheme.colors.onAccent
    Column(
        Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        if (streakDays == 0) {
            Text(stringResource(R.string.prayer_start_label), color = color, style = AppTypography.caption)
            Text(stringResource(R.string.prayer_start_title), color = color, style = AppTypography.figureMedium)
        } else {
            Text(stringResource(R.string.prayer_streak_label), color = color, style = AppTypography.caption)
            // 글자가 커서 한 줄에 들어가지 않으면 뒷말이 다음 줄로 내려간다.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(
                    pluralStringResource(R.plurals.prayer_streak_days, streakDays, streakDays),
                    Modifier.alignByBaseline(),
                    color = color,
                    style = AppTypography.figureXLarge,
                )
                Text(
                    stringResource(R.string.prayer_streak_suffix),
                    Modifier.alignByBaseline(),
                    color = color,
                    fontWeight = FontWeight.Medium,
                    style = AppTypography.titleSmall,
                )
            }
        }
    }
}

/** 기도한 날은 체크, 빠진 지난날은 엑스, 첫 기록 전 날과 아직 기도하지 않은 오늘은 빈 원이다. */
@Composable
private fun Day(label: String, status: PrayerDayStatus, isToday: Boolean, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    val description = stringResource(
        when (status) {
            PrayerDayStatus.PRAYED -> R.string.prayer_day_prayed
            PrayerDayStatus.NOT_PRAYED -> if (isToday) R.string.prayer_day_not_yet else R.string.prayer_day_missed
            PrayerDayStatus.BEFORE_START -> R.string.prayer_day_before
        },
    )
    val fill = when (status) {
        PrayerDayStatus.PRAYED -> colors.onAccent
        PrayerDayStatus.NOT_PRAYED -> colors.onAccent.copy(alpha = 0.25f)
        PrayerDayStatus.BEFORE_START -> colors.onAccent.copy(alpha = 0.12f)
    }
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = label
            stateDescription = description
        },
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(38.dp).then(if (isToday) Modifier.border(2.dp, colors.onAccent, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(28.dp).background(fill, CircleShape), contentAlignment = Alignment.Center) {
                if (status == PrayerDayStatus.PRAYED) {
                    Mark(DesignR.drawable.ds_ic_check, colors.accentFill)
                } else if (status == PrayerDayStatus.NOT_PRAYED && !isToday) {
                    Mark(R.drawable.prayer_ic_missed, colors.onAccent)
                }
            }
        }
        LimitedFontScale {
            Text(
                label,
                color = colors.onAccent,
                // 칸보다 긴 "Aujourd’hui" 같은 말은 잘리지 않게 줄인다.
                autoSize = TextAutoSize.StepBased(MIN_LABEL_SIZE, AppTypography.footnote.fontSize, 0.5.sp),
                fontWeight = if (isToday) FontWeight.Bold else null,
                maxLines = 1,
                softWrap = false,
                style = AppTypography.footnote,
            )
        }
    }
}

@Composable
private fun Mark(@DrawableRes icon: Int, tint: Color) =
    Icon(painterResource(icon), contentDescription = null, Modifier.size(IconSize.sm), tint)

private val MIN_LABEL_SIZE = 7.sp
