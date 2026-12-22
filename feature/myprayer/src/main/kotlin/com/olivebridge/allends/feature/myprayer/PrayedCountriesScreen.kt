package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.countryName
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.countryprofile.monthAndDay
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppTopBar
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Radius
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.PrayedCountry
import com.olivebridge.allends.core.domain.countryFlag

/** 기도한 나라의 비율과 목록. */
@Composable
fun PrayedCountriesScreen(viewModel: PrayedCountriesViewModel, onBack: () -> Unit, onOpenCountry: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var sort by rememberSaveable { mutableStateOf(PrayedCountrySort.RECENT) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        AppTopBar(stringResource(R.string.prayer_countries), onBack)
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
            if (loaded.countries.isEmpty()) {
                item("empty") { EmptyCard(rowWidth) }
            } else {
                item("sort") { SortSegment(sort, onSelect = { sort = it }, rowWidth.padding(vertical = Spacing.xs)) }
                val countries = loaded.sorted(sort)
                itemsIndexed(countries, key = { _, it -> it.iso2 }) { index, country ->
                    val top = if (index == 0) Radius.md else 0.dp
                    val bottom = if (index == countries.lastIndex) Radius.md else 0.dp
                    CountryRow(
                        country,
                        hasDivider = index != countries.lastIndex,
                        onOpen = { onOpenCountry(country.iso2) },
                        rowWidth
                            .padding(
                                top = if (index == 0) Spacing.sm else 0.dp,
                                bottom = if (index == countries.lastIndex) Spacing.lg else 0.dp,
                            )
                            .clip(RoundedCornerShape(top, top, bottom, bottom)),
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.card() = fillMaxWidth().background(AllEndsTheme.colors.surface, RoundedCornerShape(Radius.md))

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
private fun SortSegment(selected: PrayedCountrySort, onSelect: (PrayedCountrySort) -> Unit, modifier: Modifier) {
    val colors = AllEndsTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.controlTrack, RoundedCornerShape(Radius.md))
            .padding(Spacing.xs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        PrayedCountrySort.entries.forEach { sort ->
            val isSelected = sort == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(Radius.sm))
                    .background(if (isSelected) colors.surface else Color.Transparent)
                    .selectable(isSelected, role = Role.RadioButton, onClick = { onSelect(sort) })
                    .heightIn(min = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(
                        when (sort) {
                            PrayedCountrySort.RECENT -> R.string.prayer_sort_recent
                            PrayedCountrySort.COUNT -> R.string.prayer_sort_count
                        },
                    ),
                    color = colors.textPrimary,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    style = AppTypography.bodyMedium,
                )
            }
        }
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
