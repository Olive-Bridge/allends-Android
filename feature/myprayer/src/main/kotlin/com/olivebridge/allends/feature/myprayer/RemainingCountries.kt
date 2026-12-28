package com.olivebridge.allends.feature.myprayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.olivebridge.allends.core.countryprofile.NameOrder
import com.olivebridge.allends.core.countryprofile.label
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppOfflineView
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.IconSize
import com.olivebridge.allends.core.designsystem.R as DesignR
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.ContinentProgress
import com.olivebridge.allends.core.domain.countryFlag
import com.olivebridge.allends.feature.myprayer.PrayedCountriesUiState.Remaining

/** 대륙 하나와, 앱 언어의 이름순으로 놓은 아직 기도하지 않은 나라. */
internal data class RemainingSection(val progress: ContinentProgress, val countries: List<Country>) {
    data class Country(val iso2: String, val name: String)
}

internal fun remainingSections(
    continents: List<ContinentProgress>,
    language: AppLanguage,
    name: (String) -> String,
): List<RemainingSection> {
    val byName = compareBy(NameOrder(language).comparator, RemainingSection.Country::name)
    return continents.map { progress ->
        RemainingSection(progress, progress.remaining.map { RemainingSection.Country(it, name(it)) }.sortedWith(byName))
    }
}

/** 대륙마다 진행도("12 / 54개국")와 남은 나라. 모두 기도한 대륙은 진행도만 남긴다. */
internal fun LazyListScope.remainingCountries(
    remaining: Remaining,
    sections: List<RemainingSection>,
    onRetry: () -> Unit,
    onOpenCountry: (String) -> Unit,
    rowWidth: Modifier,
) {
    when (remaining) {
        Remaining.Loading -> item("loading") {
            Box(rowWidth.fillMaxWidth().padding(vertical = Spacing.xxl), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AllEndsTheme.colors.accent)
            }
        }

        Remaining.Failed -> item("failed") { AppOfflineView(onRetry, rowWidth.fillParentMaxHeight(FAILED_HEIGHT)) }

        is Remaining.Loaded -> if (sections.all { it.countries.isEmpty() }) {
            item("completed") { CompletedCard(rowWidth.padding(vertical = Spacing.sm)) }
        } else {
            sections.forEach { (progress, countries) ->
                item("continent-${progress.continent}") { ContinentHeader(progress, rowWidth) }
                itemsIndexed(countries, key = { _, it -> it.iso2 }) { index, country ->
                    val isLast = index == countries.lastIndex
                    RemainingRow(
                        country,
                        hasDivider = !isLast,
                        onOpen = { onOpenCountry(country.iso2) },
                        rowWidth.cardRow(isFirst = index == 0, isLast),
                    )
                }
            }
        }
    }
}

@Composable
private fun ContinentHeader(progress: ContinentProgress, modifier: Modifier) {
    val color = AllEndsTheme.colors.textSecondary
    Row(
        modifier.padding(top = Spacing.sm).semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            stringResource(progress.continent?.label ?: R.string.prayer_other_regions),
            Modifier.weight(1f).alignByBaseline(),
            color = color,
            fontWeight = FontWeight.Bold,
            style = AppTypography.bodySmall,
        )
        Text(
            stringResource(R.string.prayer_fraction, progress.prayedCount, progress.totalCount),
            Modifier.alignByBaseline(),
            color = color,
            style = AppTypography.bodySmall,
        )
    }
}

@Composable
private fun RemainingRow(
    country: RemainingSection.Country,
    hasDivider: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier,
) {
    val colors = AllEndsTheme.colors
    Column(modifier.background(colors.surface).clickable(role = Role.Button, onClick = onOpen)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.lg, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            countryFlag(country.iso2)?.let {
                Text(it, Modifier.clearAndSetSemantics {}, style = AppTypography.titleLarge)
            }
            Text(
                country.name,
                Modifier.weight(1f),
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium,
                style = AppTypography.bodyMedium,
            )
            Icon(painterResource(DesignR.drawable.ds_ic_forward), null, Modifier.size(IconSize.sm), colors.textTertiary)
        }
        if (hasDivider) HorizontalDivider(color = colors.separator)
    }
}

@Composable
private fun CompletedCard(modifier: Modifier) {
    Text(
        stringResource(R.string.prayer_all_prayed),
        modifier.card().padding(horizontal = Spacing.lg, vertical = Spacing.xxl),
        color = AllEndsTheme.colors.textPrimary,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        style = AppTypography.bodyMedium,
    )
}

/** 안내가 스크롤 없이 들어가는 높이(화면에 대한 비율). */
private const val FAILED_HEIGHT = 0.6f
