package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.DateProvider
import com.olivebridge.allends.core.persistence.LocalDateSerializer
import com.olivebridge.allends.core.persistence.SnapshotStore
import java.io.IOException
import java.time.DateTimeException
import java.time.LocalDate
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 저장본 봉투. 저장한 날을 함께 담아 오래된 것을 정리한다. [payload] 는 서버 응답 그대로다. */
@Serializable
internal data class Snapshot<T>(@Serializable(LocalDateSerializer::class) val savedOn: LocalDate, val payload: T)

/** 응답 형식을 호환되지 않게 바꾸면 접두사에 버전을 붙인다(예: `country_v2_`). */
internal object SnapshotKey {
    const val TODAY_PREFIX = "today_"
    const val COUNTRY_PREFIX = "country_"
    const val COUNTRY_LIST = "country-list"
    const val WORLD = "world"
    const val CONFIG = "config"

    fun today(date: LocalDate) = TODAY_PREFIX + date

    /** 키는 파일 이름이 된다. [iso2] 에 영숫자 밖의 글자가 있으면 null(저장하지 않는다). */
    fun country(iso2: String, language: AppLanguage): String? = if (Regex("[A-Za-z0-9]+").matches(iso2)) {
        COUNTRY_PREFIX + iso2 + "_" + language.tag.replace('-', '_')
    } else {
        null
    }
}

/** 저장본을 읽고 쓴다. 저장본은 서버 결과의 보조물이라 실패는 보고만 하고 "없음"으로 다룬다. */
class Snapshots(
    private val store: SnapshotStore,
    private val dates: DateProvider,
    private val reporter: DiagnosticReporter,
) {
    private val json = Json { ignoreUnknownKeys = true }

    internal suspend fun <T> read(key: String, serializer: KSerializer<T>): T? {
        val text = attempt { store.read(key) } ?: return null
        val payload = mapOrNull { json.decodeFromString(Snapshot.serializer(serializer), text).payload }
        if (payload == null) reportUnreadable()
        return payload
    }

    internal suspend fun <T> write(key: String, serializer: KSerializer<T>, payload: T) {
        val text = json.encodeToString(Snapshot.serializer(serializer), Snapshot(dates.today(), payload))
        attempt { store.write(key, text) }
    }

    internal fun reportUnreadable() = reporter.report(DiagnosticFailure(OPERATION, "Unreadable"))

    /**
     * 오래된 저장본을 지운다.
     *
     * - 오늘의 나라: 날짜가 어제보다 이전이면 지운다.
     * - 나라 상세, 세계 현황: Joshua Project 수치는 기기에 며칠만 둘 수 있어, 어제보다 먼저 저장했으면 지운다.
     *   해석하지 못하는 것도 지운다.
     * - 나라 목록과 설정은 수치가 없어 둔다.
     */
    internal suspend fun clean() {
        val yesterday = dates.today().minusDays(1)
        for (key in attempt { store.keys() }.orEmpty()) {
            if (key.startsWith(SnapshotKey.TODAY_PREFIX)) {
                val date = mapOrNull { LocalDate.parse(key.removePrefix(SnapshotKey.TODAY_PREFIX)) }
                if (date == null || date < yesterday) attempt { store.remove(key) }
            } else if (key == SnapshotKey.WORLD || key.startsWith(SnapshotKey.COUNTRY_PREFIX)) {
                attempt {
                    store.removeIf(key) { text ->
                        val savedOn = mapOrNull { json.decodeFromString<SavedOn>(text).savedOn }
                        savedOn == null || savedOn < yesterday
                    }
                }
            }
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (exception: IOException) {
        reporter.report(DiagnosticFailure(OPERATION, exception.javaClass.simpleName))
        null
    }

    /** 봉투에서 저장한 날만 읽는다. 내용의 형식이 바뀌어도 날짜로 정리할 수 있다. */
    @Serializable
    private data class SavedOn(@Serializable(LocalDateSerializer::class) val savedOn: LocalDate)

    private companion object {
        const val OPERATION = "snapshot"
    }
}
