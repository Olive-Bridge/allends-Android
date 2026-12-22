package com.olivebridge.allends

import android.content.Context
import android.os.Build
import android.util.Log
import com.olivebridge.allends.core.countryprofile.appLanguage
import com.olivebridge.allends.core.data.DailyContentPreparer
import com.olivebridge.allends.core.data.LocalDisplayPreferencesRepository
import com.olivebridge.allends.core.data.LocalPinnedCountryRepository
import com.olivebridge.allends.core.data.LocalPrayerRecordRepository
import com.olivebridge.allends.core.data.LocalReminderSettingsRepository
import com.olivebridge.allends.core.data.LocalSettings
import com.olivebridge.allends.core.data.NotificationPermissionHistory
import com.olivebridge.allends.core.data.PushTopicHistory
import com.olivebridge.allends.core.data.RemoteConfigRepository
import com.olivebridge.allends.core.data.RemoteCountryRepository
import com.olivebridge.allends.core.data.RemoteReportRepository
import com.olivebridge.allends.core.data.RemoteTodayRepository
import com.olivebridge.allends.core.data.RemoteWorldRepository
import com.olivebridge.allends.core.data.Snapshots
import com.olivebridge.allends.core.diagnostics.DedupingReporter
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.ConfigRepository
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.domain.DisplayPreferencesRepository
import com.olivebridge.allends.core.domain.NotificationPermissionRepository
import com.olivebridge.allends.core.domain.PinnedCountryRepository
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.domain.ReminderSettingsRepository
import com.olivebridge.allends.core.domain.ReportDevice
import com.olivebridge.allends.core.domain.ReportRepository
import com.olivebridge.allends.core.domain.TodayRepository
import com.olivebridge.allends.core.domain.WorldRepository
import com.olivebridge.allends.core.network.PublicApi
import com.olivebridge.allends.core.persistence.SnapshotStore
import com.olivebridge.allends.push.EmergencyNotifications
import com.olivebridge.allends.push.EmergencyTopics
import com.olivebridge.allends.reminders.PrayerReminders
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 앱이 살아 있는 동안 하나뿐인 객체들을 조립한다. 화면에는 `:core:domain` 의 인터페이스로 넘긴다. */
class AppContainer(private val context: Context) {
    // 화면이 사라져도 이어질 일(겹친 요청, 저장)이 도는 곳.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // 백업과 기기 간 이전에서 늘 빠지는 폴더. 기도 기록은 이 기기에만 둔다.
    private val folder = context.noBackupFilesDir

    private val firebase = FirebaseServices.of(context)
    private val reporter: DiagnosticReporter = DedupingReporter({
        Log.e(TAG, it.toString())
        firebase?.report(it)
    })
    private val api = PublicApi(API_URL, {
        Log.i(TAG, it)
        firebase?.log(it)
    })
    private val snapshots: Snapshots by lazy {
        Snapshots(SnapshotStore(File(folder, "snapshots")), dates, reporter)
    }
    private val settings by lazy { LocalSettings(File(folder, "settings.json"), scope, reporter) }

    val dates = DateProvider()
    val today: TodayRepository by lazy { RemoteTodayRepository(api, snapshots, reporter, scope) }
    val countries: CountryRepository by lazy { RemoteCountryRepository(api, snapshots, reporter, scope) }
    val world: WorldRepository by lazy { RemoteWorldRepository(api, snapshots, reporter, scope) }
    val config: ConfigRepository by lazy { RemoteConfigRepository(api, snapshots, settings, reporter) }
    val pinnedCountries: PinnedCountryRepository by lazy { LocalPinnedCountryRepository(settings) }
    val prayerRecords: PrayerRecordRepository by lazy {
        LocalPrayerRecordRepository(File(folder, "prayer-records.json"), scope, reporter)
    }
    val reminders: ReminderSettingsRepository by lazy { LocalReminderSettingsRepository(settings) }
    val notificationPermission: NotificationPermissionRepository by lazy {
        SystemNotificationPermission(context.applicationContext, NotificationPermissionHistory(settings))
    }
    val prayerReminders by lazy {
        PrayerReminders(context.applicationContext, reminders, prayerRecords, display)
    }
    val emergencyNotifications by lazy { EmergencyNotifications(context.applicationContext, display) }

    /** Firebase 설정이 없는 빌드에는 없다. */
    val emergencyTopics: EmergencyTopics? by lazy {
        firebase?.let { EmergencyTopics(PushTopicHistory(settings), it, reporter) }
    }
    val display: DisplayPreferencesRepository by lazy { LocalDisplayPreferencesRepository(settings) }
    val reports: ReportRepository by lazy {
        val device = ReportDevice.of(
            BuildConfig.VERSION_NAME,
            Build.VERSION.RELEASE,
            Build.VERSION.SDK_INT,
            Build.MODEL,
        )
        RemoteReportRepository(api, settings, device, dates, reporter)
    }
    val dailyContent by lazy { DailyContentPreparer(today, countries, snapshots, dates, scope) }

    /** 화면 밖에서 쓸 앱 언어. */
    suspend fun language(): AppLanguage =
        display.preferences.first().language ?: context.resources.configuration.appLanguage

    /** 화면이 사라져도 끝까지 할 일. */
    fun launch(work: suspend () -> Unit) {
        scope.launch { work() }
    }

    fun selectLanguage(language: AppLanguage) {
        launch { display.update { it.copy(language = language) } }
    }

    private companion object {
        const val TAG = "AllEnds"
        const val API_URL = "https://allends-api.olivebridge.net"
    }
}
