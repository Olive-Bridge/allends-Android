package com.olivebridge.allends.feature.myprayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.MonthlyPrayer
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.monthlyPrayers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MonthlyPrayersViewModel(prayerRecords: PrayerRecordRepository, private val dates: DateProvider) : ViewModel() {
    private val today = MutableStateFlow(dates.today())

    /** 최근 달이 먼저다. 기록을 읽기 전에는 비어 있다. */
    val months: StateFlow<List<MonthlyPrayer>> = combine(prayerRecords.records, today, ::monthlyPrayers)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 화면을 둔 채 달이 바뀔 수 있으므로 화면이 보일 때마다 오늘을 다시 읽는다. */
    fun refresh() {
        today.value = dates.today()
    }
}
