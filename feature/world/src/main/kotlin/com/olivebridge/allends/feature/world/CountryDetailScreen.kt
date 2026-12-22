package com.olivebridge.allends.feature.world

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.olivebridge.allends.core.countryprofile.CountryProfile
import com.olivebridge.allends.core.countryprofile.DayRefreshEffect
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.core.designsystem.AppLoadingView
import com.olivebridge.allends.core.designsystem.AppOfflineView
import com.olivebridge.allends.core.designsystem.IconSize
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

            is CountryDetailUiState.Content.Loaded ->
                CountryProfile(content.detail, todayDate = null, state.isPrayed, viewModel::pray)
        }
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            OverlayButton(DesignR.drawable.ds_ic_back, stringResource(DesignR.string.ds_back), onBack)
            OverlayButton(
                if (state.isPinned) R.drawable.world_ic_pin_filled else R.drawable.world_ic_pin,
                stringResource(if (state.isPinned) R.string.world_unpin else R.string.world_pin),
                viewModel::togglePin,
            )
        }
    }
}

/** 사진 위에서도 보이게 둥근 바탕을 깐 버튼. */
@Composable
private fun OverlayButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit) {
    val colors = AllEndsTheme.colors
    IconButton(onClick) {
        Box(
            Modifier.size(40.dp).background(colors.surface.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), description, Modifier.size(IconSize.md), colors.textPrimary)
        }
    }
}
