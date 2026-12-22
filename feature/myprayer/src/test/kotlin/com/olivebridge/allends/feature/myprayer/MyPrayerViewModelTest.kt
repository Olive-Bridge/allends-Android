package com.olivebridge.allends.feature.myprayer

import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.FakeCountryRepository
import com.olivebridge.allends.core.domain.FakeNotificationPermissionRepository
import com.olivebridge.allends.core.domain.FakePrayerRecordRepository
import com.olivebridge.allends.core.domain.FakeReminderSettingsRepository
import com.olivebridge.allends.core.domain.NotificationPermission
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.TOTAL_COUNTRY_COUNT
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MyPrayerViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private var now = Instant.parse("2026-12-22T12:00:00Z")
    private val today = LocalDate.of(2026, 12, 22)
    private val records = FakePrayerRecordRepository()
    private val countries = FakeCountryRepository()
    private val reminders = FakeReminderSettingsRepository()
    private val permission = FakeNotificationPermissionRepository()
    private val viewModel by lazy {
        val dates = DateProvider({ now }, { ZoneOffset.UTC })
        MyPrayerViewModel(records, countries, reminders, permission, dates) { LocalTime.of(9, 0) }
    }
    private val state get() = checkNotNull(viewModel.state.value)

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit) = runTest(dispatcher) {
        backgroundScope.launch { viewModel.state.collect {} }
        refresh()
        block()
    }

    private fun TestScope.refresh() {
        viewModel.refresh()
        runCurrent()
    }

    @Test
    fun `다른 화면에서 남긴 기도가 바로 요약에 들어간다`() = test {
        assertEquals(0, state.summary.totalCount)
        records.add(PrayerRecord("KR", today))
        runCurrent()
        assertEquals(1, state.summary.streakDays)
        assertEquals(1, state.summary.prayedCountryCount)
    }

    @Test
    fun `날이 바뀌면 오늘을 다시 센다`() = test {
        records.add(PrayerRecord("KR", today))
        now = now.plusSeconds(2 * 86_400)
        refresh()
        assertEquals(today.plusDays(2), state.summary.today)
        assertEquals(0, state.summary.streakDays)
    }

    @Test
    fun `분모는 저장된 나라 목록의 수이고 없거나 비었으면 전체 나라 수다`() = test {
        assertEquals(TOTAL_COUNTRY_COUNT, state.countryCount)
        countries.savedList = emptyList()
        refresh()
        assertEquals(TOTAL_COUNTRY_COUNT, state.countryCount)
        countries.savedList = listOf(CountrySummary("KR", null), CountrySummary("JP", null))
        refresh()
        assertEquals(2, state.countryCount)
    }

    @Test
    fun `권한을 묻기 전에는 시각을 보이고 거부하면 안내를 보인다`() = test {
        assertEquals(NotificationPermission.NOT_ASKED, state.permission)
        assertFalse(state.showsPermissionNotice)
        viewModel.permissionAnswered()
        runCurrent()
        assertTrue(state.showsPermissionNotice)
        viewModel.setReminderEnabled(false)
        runCurrent()
        assertFalse("꺼 두었으면 안내하지 않는다", state.showsPermissionNotice)
    }

    @Test
    fun `시스템 설정에서 권한을 켜고 돌아오면 안내가 사라진다`() = test {
        permission.isAsked = true
        refresh()
        assertTrue(state.showsPermissionNotice)
        permission.isGranted = true
        refresh()
        assertFalse(state.showsPermissionNotice)
    }

    @Test
    fun `알림 시각을 지우고 더하고 바꾸면 저장된다`() = test {
        viewModel.removeReminderTime(LocalTime.NOON)
        viewModel.addReminderTime()
        runCurrent()
        val added = listOf(LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(21, 0))
        assertEquals("9시가 이미 있어 1시간 뒤를 더한다", added, reminders.settings.value.times)
        viewModel.changeReminderTime(LocalTime.of(9, 0), LocalTime.of(22, 30))
        runCurrent()
        assertEquals(listOf(LocalTime.of(10, 0), LocalTime.of(21, 0), LocalTime.of(22, 30)), state.reminders.times)
    }
}
