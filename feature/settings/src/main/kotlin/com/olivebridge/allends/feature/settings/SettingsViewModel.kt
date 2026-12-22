package com.olivebridge.allends.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.ConfigRepository
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.DisplayPreferencesRepository
import com.olivebridge.allends.core.domain.TextSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(val display: DisplayPreferences, val version: VersionStatus)

/** @param appVersion 설치된 앱 버전 */
class SettingsViewModel(
    val appVersion: String,
    private val display: DisplayPreferencesRepository,
    private val config: ConfigRepository,
) : ViewModel() {
    private val version = MutableStateFlow<VersionStatus>(VersionStatus.Unknown)

    /** 저장된 설정을 읽기 전에는 null. */
    val state: StateFlow<SettingsUiState?> = combine(display.preferences, version, ::SettingsUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 저장된 정책으로 버전 줄을 정한다. 서버에서 받는 일은 앱이 앞으로 올 때 따로 한다. */
    fun refresh() {
        viewModelScope.launch { version.value = VersionStatus.of(appVersion, config.cachedConfig()?.update) }
    }

    fun setAppearance(appearance: AppearanceMode) = update { it.copy(appearance = appearance) }

    fun setTextSize(textSize: TextSize) = update { it.copy(textSize = textSize) }

    private fun update(change: (DisplayPreferences) -> DisplayPreferences) {
        viewModelScope.launch { display.update(change) }
    }
}
