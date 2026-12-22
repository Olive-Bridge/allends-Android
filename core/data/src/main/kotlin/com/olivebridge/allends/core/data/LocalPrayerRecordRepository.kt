package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.PrayerRecord
import com.olivebridge.allends.core.domain.PrayerRecordRepository
import com.olivebridge.allends.core.persistence.LocalDateSerializer
import com.olivebridge.allends.core.persistence.jsonDataStore
import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.SetSerializer

/** 기도 기록을 파일 하나에 둔다. 해석하지 못하는 파일은 되살릴 수 있게 그대로 두고, 읽기는 비우고 쓰기는 거절한다. */
class LocalPrayerRecordRepository(file: File, scope: CoroutineScope, private val reporter: DiagnosticReporter) :
    PrayerRecordRepository {
    private val store =
        jsonDataStore(file, scope, SetSerializer(StoredRecord.serializer()), emptySet(), onCorruption = null)

    override val records: Flow<Set<PrayerRecord>> = store.data
        .map { stored ->
            stored.mapTo(mutableSetOf<PrayerRecord>()) { PrayerRecord(it.iso2, it.date) } as Set<PrayerRecord>
        }
        .catch {
            if (it !is IOException) throw it
            reporter.reportStorage(OPERATION, it)
            emit(emptySet())
        }

    override suspend fun add(record: PrayerRecord): Boolean = try {
        store.updateData { it + StoredRecord(record.iso2, record.date) }
        true
    } catch (exception: IOException) {
        reporter.reportStorage(OPERATION, exception)
        false
    }

    @Serializable
    private data class StoredRecord(val iso2: String, @Serializable(LocalDateSerializer::class) val date: LocalDate)

    private companion object {
        const val OPERATION = "prayerRecords"
    }
}
