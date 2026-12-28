package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.countryName
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.countryprofile.monthAndDay
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppSegmentedControl
import com.olivebridge.allends.core.designsystem.AppTopBar
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.PrayedCountry
import com.olivebridge.allends.core.domain.countryFlag
import com.olivebridge.allends.feature.myprayer.PrayedCountriesUiState.Remaining

private enum class PrayedCountriesTab { PRAYED, REMAINING }

/** 나라별 기도. 기도한 나라의 비율과, 기도한 나라 / 아직 기도하지 않은 나라의 두 목록. */
@Composable
fun PrayedCountriesScreen(viewModel: PrayedCountriesViewModel, onBack: () -> Unit, onOpenCountry: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleStartEffect(viewModel) {
        viewModel.load()
        onStopOrDispose {}
    }
    var sort by rememberSaveable { mutableStateOf(PrayedCountrySort.RECENT) }
    var tab by rememberSaveable { mutableStateOf(PrayedCountriesTab.PRAYED) }
    val language = currentAppLanguage
    val continents = (state?.remaining as? Remaining.Loaded)?.continents.orEmpty()
    val sections = remember(continents, language) {
        remainingSections(continents, language) { countryName(it, language.locale) }
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        AppTopBar(stringResource(R.string.prayer_by_country), onBack)
        val loaded = state ?: return@Column
        val rowWidth = Modifier.readableWidth().padding(horizontal = Spacing.screenHorizontal)
        LazyColumn(Modifier.fillMaxSize()) {
            item("share") {
                PrayedShare(
                    loaded.countries.size,
                    loaded.countryCount,
                    rowWidth.padding(vertical = Spacing.sm).card().padding(Spacing.lg),
                )
            }
            item("tabs") {
                AppSegmentedControl(
                    PrayedCountriesTab.entries,
                    tab,
                    onSelect = { tab = it },
                    rowWidth.padding(vertical = Spacing.xs),
                ) {
                    when (it) {
                        PrayedCountriesTab.PRAYED ->
                            stringResource(R.string.prayer_tab_prayed, loaded.countries.size)

                        PrayedCountriesTab.REMAINING ->
                            stringResource(R.string.prayer_tab_remaining, loaded.remainingCount)
                    }
                }
            }
            when (tab) {
                PrayedCountriesTab.PRAYED ->
                    prayedCountries(loaded.sorted(sort), sort, onSort = { sort = it }, onOpenCountry, rowWidth)

                PrayedCountriesTab.REMAINING ->
                    remainingCountries(loaded.remaining, sections, viewModel::load, onOpenCountry, rowWidth)
            }
        }
    }
}

private fun LazyListScope.prayedCountries(
    countries: List<PrayedCountry>,
    sort: PrayedCountrySort,
    onSort: (PrayedCountrySort) -> Unit,
    onOpenCountry: (String) -> Unit,
    rowWidth: Modifier,
) {
    if (countries.isEmpty()) {
        item("empty") { EmptyCard(rowWidth.padding(vertical = Spacing.sm)) }
        return
    }
    item("sort") { SortMenu(sort, onSort, rowWidth.wrapContentWidth(Alignment.End)) }
    itemsIndexed(countries, key = { _, it -> it.iso2 }) { index, country ->
        val isLast = index == countries.lastIndex
        CountryRow(
            country,
            hasDivider = !isLast,
            onOpen = { onOpenCountry(country.iso2) },
            // 정렬 버튼의 누르는 영역이 이미 간격을 만든다.
            rowWidth.cardRow(isFirst = index == 0, isLast, topGap = 0.dp),
        )
    }
}

@Composable
internal fun Modifier.card() = fillMaxWidth().background(AllEndsTheme.colors.surface, RoundedCornerShape(Radius.md))

@Composable
private fun EmptyCard(modifier: Modifier) {
    Column(
        modifier.card().padding(horizontal = Spacing.lg, vertical = Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(R.string.prayer_no_countries),
            color = AllEndsTheme.colors.textPrimary,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            style = AppTypography.bodyMedium,
        )
        Text(
            stringResource(R.string.prayer_no_countries_hint),
            color = AllEndsTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            style = AppTypography.bodySmall,
        )
    }
}

@Composable
private fun CountryRow(country: PrayedCountry, hasDivider: Boolean, onOpen: () -> Unit, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    val locale = currentAppLanguage.locale
    Column(modifier.background(colors.surface).clickable(role = Role.Button, onClick = onOpen)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            countryFlag(country.iso2)?.let {
                Text(it, Modifier.clearAndSetSemantics {}, style = AppTypography.titleLarge)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(
                    countryName(country.iso2, locale),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Medium,
                    style = AppTypography.bodyMedium,
                )
                Text(
                    stringResource(R.string.prayer_last, monthAndDay(country.lastPrayedOn, locale)),
                    color = colors.textSecondary,
                    style = AppTypography.caption,
                )
            }
            Text(
                pluralStringResource(R.plurals.prayer_times, country.count, country.count),
                color = colors.accent,
                fontWeight = FontWeight.Bold,
                style = AppTypography.bodyMedium,
            )
        }
        if (hasDivider) HorizontalDivider(color = colors.separator)
    }
}
