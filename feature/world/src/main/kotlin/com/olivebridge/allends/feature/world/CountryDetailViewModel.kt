package com.olivebridge.allends.feature.world

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.CountryDetail
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.domain.PinnedCountryRepository
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CountryDetailUiState(
    val content: Content = Content.Loading,
    /** 이 나라를 오늘 기도했는지. */
    val isPrayed: Boolean = false,
    /** 세계 탭 위에 고정했는지. */
    val isPinned: Boolean = false,
) {
    sealed interface Content {
        data object Loading : Content

        data class Loaded(val detail: CountryDetail) : Content

        data object Failed : Content

        /** 서버에 없는 나라. 잘못된 링크로 들어올 수 있고, 다시 시도해도 같다. */
        data object NotFound : Content
    }
}

class CountryDetailViewModel(
    private val iso2: String,
    private val countries: CountryRepository,
    private val prayerRecords: PrayerRecordRepository,
    private val pinnedCountries: PinnedCountryRepository,
    private val dates: DateProvider,
) : ViewModel() {
    private val content = MutableStateFlow<CountryDetailUiState.Content>(CountryDetailUiState.Content.Loading)
    private val today = MutableStateFlow(dates.today())
    private var language: AppLanguage? = null
    private var loading: Job? = null

    val state: StateFlow<CountryDetailUiState> =
        combine(content, today, prayerRecords.records, pinnedCountries.pinned) { content, today, records, pinned ->
            CountryDetailUiState(content, PrayerRecord(iso2, today) in records, iso2 in pinned)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CountryDetailUiState())

    /** 저장된 상세를 먼저 보이고 서버 값으로 바꾼다. */
    fun load(language: AppLanguage) {
        if (this.language == language && loading?.isActive == true) return
        loading?.cancel()
        // 언어가 바뀌면 앞 언어의 글을 남기지 않는다.
        if (this.language != language || !isLoaded) content.value = CountryDetailUiState.Content.Loading
        this.language = language
        loading = viewModelScope.launch {
            if (!isLoaded) countries.cachedDetail(iso2, language)?.let(::show)
            when (val result = countries.refreshDetail(iso2, language)) {
                is Outcome.Success -> show(result.value)

                is Outcome.Failure -> if (!isLoaded) {
                    content.value = when (result.error) {
                        FetchError.NOT_FOUND -> CountryDetailUiState.Content.NotFound
                        else -> CountryDetailUiState.Content.Failed
                    }
                }
            }
        }
    }

    /** 다음 날이 되면 다시 기도할 수 있게 한다. */
    fun refreshDay() {
        today.value = dates.today()
    }

    /** 오늘 기도했다고 남긴다. 저장하지 못했으면 false. */
    suspend fun pray(): Boolean {
        refreshDay()
        return prayerRecords.add(PrayerRecord(iso2, today.value))
    }

    /** 고정했으면 풀고, 아니면 고정한 나라의 맨 뒤에 더한다. */
    fun togglePin() {
        viewModelScope.launch {
            pinnedCountries.updatePinned { if (iso2 in it) it - iso2 else it + iso2 }
        }
    }

    private val isLoaded get() = content.value is CountryDetailUiState.Content.Loaded

    private fun show(detail: CountryDetail) {
        content.value = CountryDetailUiState.Content.Loaded(detail)
    }
}
