package com.olivebridge.allends.feature.world

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.CountryProfile
import com.olivebridge.allends.core.countryprofile.DayRefreshEffect
import com.olivebridge.allends.core.countryprofile.PhotoButton
import com.olivebridge.allends.core.countryprofile.ShareCountryButton
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.designsystem.AppLoadingView
import com.olivebridge.allends.core.designsystem.AppOfflineView
import com.olivebridge.allends.core.designsystem.AppStatusView
import com.olivebridge.allends.core.designsystem.R as DesignR
import com.olivebridge.allends.core.designsystem.Spacing

@Composable
fun CountryDetailScreen(viewModel: CountryDetailViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language = currentAppLanguage

    LaunchedEffect(language) { viewModel.load(language) }
    DayRefreshEffect(viewModel::refreshDay)

    Box(Modifier.fillMaxSize()) {
        when (val content = state.content) {
            CountryDetailUiState.Content.Loading -> AppLoadingView()

            CountryDetailUiState.Content.Failed -> AppOfflineView(onRetry = { viewModel.load(language) })

            CountryDetailUiState.Content.NotFound -> AppStatusView(
                DesignR.drawable.ds_ic_search,
                stringResource(R.string.world_not_found_title),
                message = stringResource(R.string.world_not_found_message),
            )

            is CountryDetailUiState.Content.Loaded ->
                CountryProfile(content.detail, todayDate = null, state.isPrayed, viewModel::pray)
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PhotoButton(DesignR.drawable.ds_ic_back, stringResource(DesignR.string.ds_back), onBack)
            // 나라를 읽어 온 뒤에만 보인다. 없는 나라를 공유하거나 고정하지 않게 한다.
            (state.content as? CountryDetailUiState.Content.Loaded)?.let { content ->
                Row {
                    ShareCountryButton(content.detail.iso2)
                    PhotoButton(
                        if (state.isPinned) R.drawable.world_ic_pin_filled else R.drawable.world_ic_pin,
                        stringResource(if (state.isPinned) R.string.world_unpin else R.string.world_pin),
                        viewModel::togglePin,
                    )
                }
            }
        }
    }
}
