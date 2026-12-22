package com.olivebridge.allends.core.data

import androidx.datastore.core.DataStore
import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppearanceMode
import com.olivebridge.allends.core.domain.DisplayPreferences
import com.olivebridge.allends.core.domain.DisplayPreferencesRepository
import com.olivebridge.allends.core.domain.PinnedCountryRepository
import com.olivebridge.allends.core.domain.ReminderSettings
import com.olivebridge.allends.core.domain.ReminderSettingsRepository
import com.olivebridge.allends.core.domain.TextSize
import com.olivebridge.allends.core.persistence.jsonDataStore
import java.io.File
import java.io.IOException
import java.time.LocalTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

/** 잃어도 되는 작은 설정들. 필드를 더할 때는 기본값을 준다. */
@Serializable
internal data class SettingsValues(
    val pinnedCountries: List<String> = emptyList(),
    val dismissedNoticeIds: Set<Int> = emptySet(),
    val dismissedUpdate: String? = null,
    val lastReportSentAtMillis: Long? = null,
    val isReminderEnabled: Boolean = ReminderSettings.DEFAULT.isEnabled,
    /** 알림 시각. 자정부터 센 분이다. */
    val reminderMinutes: List<Int> = ReminderSettings.DEFAULT.times.map { it.minuteOfDay },
    val isNotificationPermissionAsked: Boolean = false,
    /** [AppearanceMode], [TextSize] 의 이름과 [AppLanguage] 의 태그. 모르는 값이면 고르지 않은 것으로 본다. */
    val appearance: String? = null,
    val textSize: String? = null,
    val language: String? = null,
    val pushTopics: PushTopics = PushTopics(),
)

/**
 * 이 기기가 구독했을 수 있는 푸시 토픽들.
 *
 * [isSettled] 는 구독과 해지가 모두 끝난 것을 확인했는지다. 아니면 다시 맞춰야 한다.
 */
@Serializable
data class PushTopics(val topics: Set<String> = emptySet(), val isSettled: Boolean = false)

/** 읽지 못하면 보고하고 기본값으로 되돌린다. 기도 기록은 되돌리면 안 되므로 여기에 두지 않는다. */
class LocalSettings(file: File, scope: CoroutineScope, private val reporter: DiagnosticReporter) {
    private val store: DataStore<SettingsValues> =
        jsonDataStore(file, scope, SettingsValues.serializer(), SettingsValues()) {
            reporter.reportStorage(OPERATION, it)
            SettingsValues()
        }

    internal val values: Flow<SettingsValues> = store.data.catch {
        if (it !is IOException) throw it
        reporter.reportStorage(OPERATION, it)
        emit(SettingsValues())
    }

    internal suspend fun current(): SettingsValues = values.first()

    internal suspend fun update(change: (SettingsValues) -> SettingsValues) {
        try {
            store.updateData { change(it) }
        } catch (exception: IOException) {
            reporter.reportStorage(OPERATION, exception)
        }
    }

    private companion object {
        const val OPERATION = "settings"
    }
}

internal fun DiagnosticReporter.reportStorage(operation: String, exception: Throwable) =
    report(DiagnosticFailure(operation, exception.javaClass.simpleName))

class LocalPinnedCountryRepository(private val settings: LocalSettings) : PinnedCountryRepository {
    override val pinned: Flow<List<String>> = settings.values.map { it.pinnedCountries }.distinctUntilChanged()

    override suspend fun updatePinned(change: (List<String>) -> List<String>) =
        settings.update { it.copy(pinnedCountries = change(it.pinnedCountries).distinct()) }
}

class LocalReminderSettingsRepository(private val localSettings: LocalSettings) : ReminderSettingsRepository {
    override val settings: Flow<ReminderSettings> = localSettings.values.map { it.reminders() }.distinctUntilChanged()

    override suspend fun update(change: (ReminderSettings) -> ReminderSettings) = localSettings.update { values ->
        val changed = change(values.reminders())
        values.copy(isReminderEnabled = changed.isEnabled, reminderMinutes = changed.times.map { it.minuteOfDay })
    }

    /** 범위 밖의 시각은 버린다. */
    private fun SettingsValues.reminders() = ReminderSettings(isReminderEnabled, emptyList())
        .withTimes(reminderMinutes.filter { it in 0 until MINUTES_PER_DAY }.map { LocalTime.of(it / 60, it % 60) })
}

class LocalDisplayPreferencesRepository(private val settings: LocalSettings) : DisplayPreferencesRepository {
    override val preferences: Flow<DisplayPreferences> = settings.values.map { it.display() }.distinctUntilChanged()

    override suspend fun update(change: (DisplayPreferences) -> DisplayPreferences) = settings.update { values ->
        val changed = change(values.display())
        values.copy(
            appearance = changed.appearance.name,
            textSize = changed.textSize.name,
            language = changed.language?.tag,
        )
    }

    private fun SettingsValues.display() = DisplayPreferences(
        appearance = AppearanceMode.entries.find { it.name == appearance } ?: AppearanceMode.SYSTEM,
        textSize = TextSize.entries.find { it.name == textSize } ?: TextSize.SYSTEM,
        language = language?.let(AppLanguage::fromTag),
    )
}

/** 알림 권한을 물은 적이 있는지. */
class NotificationPermissionHistory(private val settings: LocalSettings) {
    suspend fun isAsked(): Boolean = settings.current().isNotificationPermissionAsked

    suspend fun markAsked() = settings.update { it.copy(isNotificationPermissionAsked = true) }
}

class PushTopicHistory(private val settings: LocalSettings) {
    suspend fun current(): PushTopics = settings.current().pushTopics

    suspend fun save(topics: PushTopics) = settings.update { it.copy(pushTopics = topics) }
}

private val LocalTime.minuteOfDay get() = hour * 60 + minute
private const val MINUTES_PER_DAY = 24 * 60
