package com.olivebridge.allends.feature.world

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.domain.PinnedCountryRepository
import com.olivebridge.allends.core.domain.WorldRepository
import com.olivebridge.allends.core.domain.WorldStats
import com.olivebridge.allends.core.domain.valueOrNull
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WorldUiState(
    val stats: Content<WorldStats> = Content.Loading,
    val countries: Content<List<CountrySummary>> = Content.Loading,
    /** 고정한 나라의 ISO2. 앞이 위다. */
    val pinned: List<String> = emptyList(),
) {
    sealed interface Content<out T> {
        data object Loading : Content<Nothing>

        data class Loaded<T>(val value: T) : Content<T>

        data object Failed : Content<Nothing>
    }
}

class WorldViewModel(
    world: WorldRepository,
    countries: CountryRepository,
    private val pinnedCountries: PinnedCountryRepository,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val stats = Source(world::cachedStats, world::refreshStats)
    private val list = Source(countries::cachedCountries, countries::refreshCountries)

    val state: StateFlow<WorldUiState> = combine(stats.content, list.content, pinnedCountries.pinned, ::WorldUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorldUiState())

    /** 저장된 값을 먼저 보이고 서버 값으로 바꾼다. 화면이 나타날 때마다 불러도 된다. */
    fun load() {
        stats.load()
        list.load()
    }

    /** 고정했으면 풀고, 아니면 고정한 나라의 맨 뒤에 더한다. */
    fun togglePin(iso2: String) = updatePinned { if (iso2 in it) it - iso2 else it + iso2 }

    /** @param visible 지금 보이는 고정 나라의 새 순서 */
    fun reorder(visible: List<String>) = updatePinned { reorderPinned(it, visible) }

    private fun updatePinned(change: (List<String>) -> List<String>) {
        viewModelScope.launch { pinnedCountries.updatePinned(change) }
    }

    /** 저장본과 서버에서 읽는 값 하나. 한쪽이 실패해도 다른 쪽은 보인다. */
    private inner class Source<T : Any>(
        private val cached: suspend () -> T?,
        private val refresh: suspend () -> Outcome<T, FetchError>,
    ) {
        val content = MutableStateFlow<WorldUiState.Content<T>>(WorldUiState.Content.Loading)
        private var refreshedAt: Instant? = null
        private var loading: Job? = null

        fun load() {
            if (loading?.isActive == true || isFresh) return
            if (content.value == WorldUiState.Content.Failed) content.value = WorldUiState.Content.Loading
            loading = viewModelScope.launch {
                if (!isLoaded) cached()?.let { content.value = WorldUiState.Content.Loaded(it) }
                val fresh = refresh().valueOrNull()
                if (fresh != null) {
                    content.value = WorldUiState.Content.Loaded(fresh)
                    refreshedAt = now()
                } else if (!isLoaded) {
                    content.value = WorldUiState.Content.Failed
                }
            }
        }

        private val isLoaded get() = content.value is WorldUiState.Content.Loaded

        /** 하루에 한 번 남짓 바뀌는 값이라 방금 받았으면 다시 받지 않는다. 기기 시계를 되돌렸으면 다시 받는다. */
        private val isFresh: Boolean
            get() = refreshedAt?.let { Duration.between(it, now()) in Duration.ZERO..<RefreshInterval } ?: false
    }
}

private val RefreshInterval = Duration.ofMinutes(10)
