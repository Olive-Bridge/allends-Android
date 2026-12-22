package com.olivebridge.allends.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.FakeDisplayPreferencesRepository
import com.olivebridge.allends.core.domain.FakePrayerRecordRepository
import com.olivebridge.allends.core.domain.FakeReminderSettingsRepository
import com.olivebridge.allends.core.domain.PrayerRecord
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36], qualifiers = "en", application = Application::class)
class PrayerRemindersTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val settings = FakeReminderSettingsRepository()
    private val records = FakePrayerRecordRepository()
    private val display = FakeDisplayPreferencesRepository()
    private var now = ZonedDateTime.parse("2026-12-22T08:00+09:00[Asia/Seoul]")
    private val today = LocalDate.parse("2026-12-22")
    private val reminders = PrayerReminders(app, settings, records, display) { now }

    /** 예약된 시각들. 기기 시각대가 아니라 시험의 시각대로 적는다. */
    private val alarms
        get() = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
            .map { Instant.ofEpochMilli(it.triggerAtMs).atZone(now.zone).toLocalDateTime().toString() }

    private val notifications
        get() = shadowOf(app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).allNotifications

    private fun allowNotifications() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

    @Test
    fun `늘 다음 알림 하나만 예약하고 설정과 기록을 따라 바꾼다`() = runTest {
        backgroundScope.launch { reminders.keepScheduled() }
        runCurrent()
        assertEquals(listOf("2026-12-22T09:00"), alarms)

        settings.update { it.withTimes(it.times.drop(1)) }
        runCurrent()
        assertEquals(listOf("2026-12-22T12:00"), alarms)

        records.add(PrayerRecord("KR", today))
        runCurrent()
        assertEquals(listOf("2026-12-23T12:00"), alarms)

        settings.update { it.copy(isEnabled = false) }
        runCurrent()
        assertEquals(emptyList<String>(), alarms)
    }

    @Test
    fun `울리면 알림을 띄우고 다음 것을 예약한다`() = runTest {
        allowNotifications()
        now = now.withHour(9)
        reminders.onAlarm(today)
        assertEquals(
            listOf("Pray for today’s country"),
            notifications.map { it.extras.getString(Notification.EXTRA_TITLE) },
        )
        assertEquals(listOf("2026-12-22T12:00"), alarms)
    }

    @Test
    fun `울리기 전에 기도했으면 띄우지 않고 내일 것을 예약한다`() = runTest {
        allowNotifications()
        records.add(PrayerRecord("KR", today))
        now = now.withHour(9)
        reminders.onAlarm(today)
        assertEquals(emptyList<Notification>(), notifications)
        assertEquals(listOf("2026-12-23T09:00"), alarms)
    }

    @Test
    fun `기도하면 떠 있던 알림을 지운다`() = runTest {
        allowNotifications()
        reminders.onAlarm(today)
        assertEquals(1, notifications.size)
        records.add(PrayerRecord("KR", today))
        reminders.reschedule()
        assertEquals(emptyList<Notification>(), notifications)
    }

    @Test
    @Config(sdk = [36])
    fun `권한이 없으면 띄우지 않지만 예약은 이어 간다`() = runTest {
        now = now.withHour(9)
        reminders.onAlarm(today)
        assertEquals(emptyList<Notification>(), notifications)
        assertEquals(listOf("2026-12-22T12:00"), alarms)
    }

    @Test
    @Config(sdk = [26])
    fun `시스템이 앱 언어를 모르는 버전에서도 고른 언어로 띄운다`() = runTest {
        display.update { DisplayPreferences(language = AppLanguage.KOREAN) }
        reminders.onAlarm(today)
        assertEquals("오늘의 나라를 위해 기도해요", notifications.single().extras.getString(Notification.EXTRA_TITLE))
    }
}
