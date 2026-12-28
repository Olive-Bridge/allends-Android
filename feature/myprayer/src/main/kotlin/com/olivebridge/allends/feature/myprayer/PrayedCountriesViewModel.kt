package com.olivebridge.allends.feature.myprayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.ContinentProgress
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.PrayedCountry
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.TOTAL_COUNTRY_COUNT
import com.olivebridge.allends.core.domain.continentProgress
import com.olivebridge.allends.core.domain.prayedCountries
import com.olivebridge.allends.core.domain.valueOrNull
import com.olivebridge.allends.feature.myprayer.PrayedCountriesUiState.Remaining
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PrayedCountrySort {
    /** 마지막 기도가 최근인 순. */
    RECENT,

    /** 기도 횟수가 많은 순. 같으면 최근 순. */
    COUNT,
}

/** [countries] 는 마지막 기도가 최근인 순이다. */
data class PrayedCountriesUiState(
    val countries: List<PrayedCountry>,
    /** 기도한 나라 비율의 분모. */
    val countryCount: Int,
    val remaining: Remaining,
) {
    /** 아직 기도하지 않은 나라. 나라 목록이 있어야 알 수 있다. */
    sealed interface Remaining {
        data object Loading : Remaining

        data class Loaded(val continents: List<ContinentProgress>) : Remaining

        data object Failed : Remaining
    }

    /** 아직 기도하지 않은 나라 수. 나라 목록을 받기 전에는 전체 나라 수로 어림한다. */
    val remainingCount: Int
        get() = when (remaining) {
            is Remaining.Loaded -> remaining.continents.sumOf { it.remaining.size }
            else -> (countryCount - countries.size).coerceAtLeast(0)
        }

    fun sorted(sort: PrayedCountrySort): List<PrayedCountry> = when (sort) {
        PrayedCountrySort.RECENT -> countries
        PrayedCountrySort.COUNT -> countries.sortedByDescending { it.count }
    }
}

class PrayedCountriesViewModel(prayerRecords: PrayerRecordRepository, private val countries: CountryRepository) :
    ViewModel() {
    private val list = MutableStateFlow<CountryList?>(null)
    private var loading: Job? = null

    /** 기록과 저장된 나라 목록을 읽기 전에는 null. */
    val state: StateFlow<PrayedCountriesUiState?> =
        combine(prayerRecords.records, list.filterNotNull()) { records, list ->
            PrayedCountriesUiState(
                prayedCountries(records),
                (list as? CountryList.Loaded)?.countries?.size ?: TOTAL_COUNTRY_COUNT,
                when (list) {
                    CountryList.Loading -> Remaining.Loading
                    CountryList.Failed -> Remaining.Failed
                    is CountryList.Loaded -> Remaining.Loaded(continentProgress(records, list.countries))
                },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 저장된 나라 목록을 읽고, 없으면 서버에서 받는다. 화면이 나타날 때마다 불러도 된다. */
    fun load() {
        if (loading?.isActive == true) return
        loading = viewModelScope.launch {
            val cached = countries.cachedCountries()
            if (!cached.isNullOrEmpty()) {
                list.value = CountryList.Loaded(cached)
            } else if (list.value !is CountryList.Loaded) {
                list.value = CountryList.Loading
                val fresh = countries.refreshCountries().valueOrNull()
                list.value = if (fresh.isNullOrEmpty()) CountryList.Failed else CountryList.Loaded(fresh)
            }
        }
    }

    private sealed interface CountryList {
        data object Loading : CountryList

        data class Loaded(val countries: List<CountrySummary>) : CountryList

        data object Failed : CountryList
    }
}

/** 저장된 나라 목록의 수. 아직 없으면 앱이 아는 전체 나라 수. */
internal suspend fun CountryRepository.savedCountryCount(): Int =
    cachedCountries()?.size?.takeIf { it > 0 } ?: TOTAL_COUNTRY_COUNT
