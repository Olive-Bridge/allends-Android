package com.olivebridge.allends.feature.myprayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.PrayedCountry
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.TOTAL_COUNTRY_COUNT
import com.olivebridge.allends.core.domain.prayedCountries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

enum class PrayedCountrySort {
    /** 마지막 기도가 최근인 순. */
    RECENT,

    /** 기도 횟수가 많은 순. 같으면 최근 순. */
    COUNT,
}

/** [countries] 는 마지막 기도가 최근인 순이다. */
data class PrayedCountriesUiState(val countries: List<PrayedCountry>, val countryCount: Int) {
    fun sorted(sort: PrayedCountrySort): List<PrayedCountry> = when (sort) {
        PrayedCountrySort.RECENT -> countries
        PrayedCountrySort.COUNT -> countries.sortedByDescending { it.count }
    }
}

class PrayedCountriesViewModel(prayerRecords: PrayerRecordRepository, countries: CountryRepository) : ViewModel() {
    /** 기록을 읽기 전에는 null. */
    val state: StateFlow<PrayedCountriesUiState?> =
        combine(prayerRecords.records, flow { emit(countries.savedCountryCount()) }) { records, count ->
            PrayedCountriesUiState(prayedCountries(records), count)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

/** 저장된 나라 목록의 수. 아직 없으면 앱이 아는 전체 나라 수. */
internal suspend fun CountryRepository.savedCountryCount(): Int =
    cachedCountries()?.size?.takeIf { it > 0 } ?: TOTAL_COUNTRY_COUNT
