package com.olivebridge.allends.feature.today

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.CountryProfile
import com.olivebridge.allends.core.countryprofile.DayRefreshEffect
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.designsystem.AppLoadingView
import com.olivebridge.allends.core.designsystem.AppOfflineView

@Composable
fun TodayScreen(viewModel: TodayViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language = currentAppLanguage

    LaunchedEffect(language) { viewModel.load(language) }
    DayRefreshEffect { viewModel.load(language) }

    when (val current = state) {
        TodayUiState.Loading -> AppLoadingView()
        TodayUiState.Failed -> AppOfflineView(onRetry = { viewModel.load(language) })
        is TodayUiState.Loaded -> CountryProfile(current.detail, current.date, current.isPrayed, viewModel::pray)
    }
}
