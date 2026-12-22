package com.olivebridge.allends.feature.settings

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.olivebridge.allends.core.countryprofile.NameOrder
import com.olivebridge.allends.core.countryprofile.countryName
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.countryprofile.locale
import com.olivebridge.allends.core.countryprofile.searchable
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppBottomSheet
import com.olivebridge.allends.core.designsystem.AppSearchField
import com.olivebridge.allends.core.designsystem.AppTypography
import com.olivebridge.allends.core.designsystem.Spacing

/** 잘못된 정보를 신고할 나라 고르기. 고르면 닫힌다. */
@Composable
internal fun ReportCountrySheet(
    countries: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) = AppBottomSheet(onDismiss, scrollable = false) { close ->
    val language = currentAppLanguage
    val query = rememberTextFieldState()
    val term = searchable(query.text.toString())
    val named = remember(countries, language) {
        countries.map { it to countryName(it, language.locale) }
            .sortedWith(compareBy(NameOrder(language).comparator) { it.second })
    }
    val select = { iso2: String? ->
        onSelect(iso2)
        close()
    }

    Text(
        stringResource(R.string.settings_report_choose_country),
        Modifier.fillMaxWidth().semantics { heading() },
        textAlign = TextAlign.Center,
        style = AppTypography.titleSmall,
    )
    AppSearchField(
        query,
        stringResource(R.string.settings_report_search_country),
        Modifier.padding(vertical = Spacing.md),
    )
    // 거르는 동안 시트의 높이가 오르내리지 않게 남은 높이를 다 쓴다.
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight().imePadding()) {
        if (term.isEmpty()) {
            item {
                ChoiceRow(
                    stringResource(R.string.settings_report_no_country),
                    selected == null,
                    onSelect = { select(null) },
                    titleColor = AllEndsTheme.colors.textSecondary,
                )
            }
        }
        items(named.filter { term in searchable(it.second) }, key = { it.first }) { (iso2, name) ->
            ChoiceRow(name, iso2 == selected, onSelect = { select(iso2) })
        }
        if (countries.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.settings_report_no_list),
                    Modifier.padding(Spacing.lg),
                    color = AllEndsTheme.colors.textSecondary,
                    style = AppTypography.caption,
                )
            }
        }
    }
}
