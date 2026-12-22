package com.olivebridge.allends.feature.myprayer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.NotificationPermission
import com.olivebridge.allends.core.domain.NotificationPermissionRepository
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.PrayerSummary
import com.olivebridge.allends.core.domain.ReminderSettings
import com.olivebridge.allends.core.domain.ReminderSettingsRepository
import com.olivebridge.allends.core.domain.prayerSummary
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MyPrayerUiState(
    val summary: PrayerSummary,
    /** 기도한 나라 비율의 분모. */
    val countryCount: Int,
    val reminders: ReminderSettings,
    val permission: NotificationPermission,
) {
    /** 켜 두었는데 권한이 없어 시각 대신 시스템 설정 안내를 보여야 하는지. */
    val showsPermissionNotice get() = reminders.isEnabled && permission == NotificationPermission.DENIED
}

class MyPrayerViewModel(
    prayerRecords: PrayerRecordRepository,
    private val countries: CountryRepository,
    private val reminders: ReminderSettingsRepository,
    private val permissions: NotificationPermissionRepository,
    private val dates: DateProvider,
    private val currentTime: () -> LocalTime = LocalTime::now,
) : ViewModel() {
    private val current = MutableStateFlow<Current?>(null)

    /** 기록과 설정을 읽기 전에는 null. */
    val state: StateFlow<MyPrayerUiState?> =
        combine(current, prayerRecords.records, reminders.settings) { current, records, reminders ->
            current?.run { MyPrayerUiState(prayerSummary(records, today), countryCount, reminders, permission) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 날짜와 알림 권한은 앱 밖에서 바뀌므로 화면이 보일 때마다 다시 읽는다. */
    fun refresh() {
        viewModelScope.launch {
            current.value = Current(dates.today(), countries.savedCountryCount(), permissions.current())
        }
    }

    fun setReminderEnabled(isEnabled: Boolean) = updateReminders { it.copy(isEnabled = isEnabled) }

    /** 지금 시각을 더한다. */
    fun addReminderTime() = updateReminders { it.addingTime(currentTime()) }

    fun changeReminderTime(from: LocalTime, to: LocalTime) = updateReminders { it.replacingTime(from, to) }

    fun removeReminderTime(time: LocalTime) = updateReminders { it.withTimes(it.times - time) }

    /** 권한을 묻는 창이 닫혔다. */
    fun permissionAnswered() {
        viewModelScope.launch {
            permissions.markAsked()
            refresh()
        }
    }

    private fun updateReminders(change: (ReminderSettings) -> ReminderSettings) {
        viewModelScope.launch { reminders.update(change) }
    }

    private data class Current(val today: LocalDate, val countryCount: Int, val permission: NotificationPermission)
}
