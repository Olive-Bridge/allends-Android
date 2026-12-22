package com.olivebridge.allends.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.designsystem.AppTopBar
import com.olivebridge.allends.core.designsystem.Spacing
import com.olivebridge.allends.core.designsystem.readableWidth
import com.olivebridge.allends.core.domain.AppLanguage

/** 앱 언어 고르기. 고르면 앱 전체가 바로 그 언어로 바뀐다. */
@Composable
fun LanguageScreen(onSelect: (AppLanguage) -> Unit, onBack: () -> Unit) {
    val current = currentAppLanguage
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        AppTopBar(stringResource(R.string.settings_app_language), onBack)
        RowCard(
            Modifier
                .verticalScroll(rememberScrollState())
                .readableWidth()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.sm)
                .selectableGroup(),
        ) {
            AppLanguage.entries.forEachIndexed { index, language ->
                if (index > 0) RowDivider()
                ChoiceRow(language.endonym, language == current, onSelect = { onSelect(language) })
            }
        }
    }
}
