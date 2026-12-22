package com.olivebridge.allends.core.data

import androidx.datastore.core.DataStore
import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.PinnedCountryRepository
import com.olivebridge.allends.core.persistence.jsonDataStore
import java.io.File
import java.io.IOException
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
    val lastReportSentAtMillis: Long? = null,
)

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
