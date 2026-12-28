package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.DayRefreshEffect
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.countryprofile.yearAndMonth
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTopBar
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.MonthlyPrayer

/** 달마다 기도한 날 수("10 / 31일")와 비율("32%"). 최근 달이 먼저다. */
@Composable
fun MonthlyPrayersScreen(viewModel: MonthlyPrayersViewModel, onBack: () -> Unit) {
    val months by viewModel.months.collectAsStateWithLifecycle()
    DayRefreshEffect(viewModel::refresh)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        AppTopBar(stringResource(R.string.prayer_months_title), onBack)
        val rowWidth = Modifier.readableWidth().padding(horizontal = Spacing.screenHorizontal)
        LazyColumn(Modifier.fillMaxSize()) {
            itemsIndexed(months, key = { _, it -> it.month.toString() }) { index, month ->
                MonthRow(
                    month,
                    hasDivider = index != months.lastIndex,
                    rowWidth.cardRow(isFirst = index == 0, isLast = index == months.lastIndex),
                )
            }
        }
    }
}

@Composable
private fun MonthRow(month: MonthlyPrayer, hasDivider: Boolean, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    val locale = currentAppLanguage.locale
    Column(modifier.background(colors.surface).semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text(
                    yearAndMonth(month.month, locale),
                    Modifier.weight(1f).alignByBaseline(),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    style = AppTypography.bodyMedium,
                )
                Text(
                    stringResource(R.string.prayer_month_fraction, month.prayedDays, month.dayCount),
                    Modifier.alignByBaseline(),
                    color = colors.textSecondary,
                    style = AppTypography.bodySmall,
                )
                Text(
                    formatShare(month.prayedDays, month.dayCount, locale, decimals = 0),
                    Modifier.alignByBaseline(),
                    color = colors.accent,
                    fontWeight = FontWeight.Bold,
                    style = AppTypography.bodyMedium,
                )
            }
            PrayedProgressBar(month.prayedDays.toFloat() / month.dayCount)
        }
        if (hasDivider) HorizontalDivider(color = colors.separator)
    }
}
