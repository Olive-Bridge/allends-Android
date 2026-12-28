package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.DayRefreshEffect
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.dateWithWeekday
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppScreenHeader
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth

/** 연속 기록, 기도한 날과 이번 달, 기도한 나라, 기도 알림. */
@Composable
fun MyPrayerScreen(viewModel: MyPrayerViewModel, onShowCountries: () -> Unit, onShowMonths: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DayRefreshEffect(viewModel::refresh)

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .readableWidth()
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        AppScreenHeader(
            stringResource(R.string.prayer_title),
            state?.let { dateWithWeekday(it.summary.today, currentAppLanguage.locale) },
        )
        state?.let { Loaded(it, viewModel, onShowCountries, onShowMonths) }
    }
}

@Composable
private fun Loaded(
    state: MyPrayerUiState,
    viewModel: MyPrayerViewModel,
    onShowCountries: () -> Unit,
    onShowMonths: () -> Unit,
) {
    val summary = state.summary
    StreakCard(summary)
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
        val card = Modifier.weight(1f).fillMaxHeight()
        StatCard(
            stringResource(R.string.prayer_days_title),
            pluralStringResource(R.plurals.prayer_days, summary.totalDays, summary.totalDays),
            card,
        )
        StatCard(
            stringResource(R.string.prayer_month_title),
            pluralStringResource(R.plurals.prayer_month_days, summary.monthDays, summary.monthDays),
            card,
        ) { CardDetailButton(stringResource(R.string.prayer_show_months), onShowMonths) }
    }
    PrayedCountriesCard(summary.prayedCountryCount, state.countryCount, onShowCountries)
    ReminderSection(state, viewModel, Modifier.padding(top = Spacing.sm))
    Text(
        stringResource(R.string.prayer_local_only),
        Modifier.padding(vertical = Spacing.sm),
        color = AllEndsTheme.colors.textSecondary,
        style = AppTypography.footnote,
    )
}
