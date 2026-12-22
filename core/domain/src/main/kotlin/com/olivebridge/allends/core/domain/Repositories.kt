package com.olivebridge.allends.core.domain

import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** 실패를 예외 대신 값으로 돌려준다. 부르는 쪽이 두 경우를 모두 다루게 하기 위해서다. */
sealed interface Outcome<out T, out E> {
    data class Success<T>(val value: T) : Outcome<T, Nothing>

    data class Failure<E>(val error: E) : Outcome<Nothing, E>
}

fun <T> Outcome<T, *>.valueOrNull(): T? = (this as? Outcome.Success)?.value

/** 서버에서 읽어 오지 못한 이유. */
enum class FetchError {
    /** 네트워크 실패나 서버 오류. 다시 시도하면 될 수 있다. */
    UNAVAILABLE,

    /** 응답을 해석할 수 없거나 예상 밖의 거절. */
    INVALID_DATA,

    /** 없는 나라([CountryRepository.refreshDetail]). */
    NOT_FOUND,

    /** 서버가 받는 날짜(UTC 오늘 ±1일) 밖([TodayRepository]). 기기 날짜가 틀렸을 때 생긴다. */
    DATE_OUT_OF_RANGE,

    /** 나라 순환이 아직 시작되지 않았다([TodayRepository]). */
    ROTATION_NOT_STARTED,
}

/*
 * 읽기 저장소의 공통 규칙: `cached…` 는 기기에 저장된 값만 보고(없거나 읽지 못하면 null),
 * `refresh…` 는 서버에서 받아 저장하고 돌려준다. 화면은 저장된 값을 먼저 보이고 뒤에서 새로 받는다.
 */

interface TodayRepository {
    suspend fun cachedCountry(date: LocalDate): TodayCountry?

    suspend fun refreshCountry(date: LocalDate): Outcome<TodayCountry, FetchError>
}

interface CountryRepository {
    suspend fun cachedCountries(): List<CountrySummary>?

    suspend fun refreshCountries(): Outcome<List<CountrySummary>, FetchError>

    suspend fun cachedDetail(iso2: String, language: AppLanguage): CountryDetail?

    suspend fun refreshDetail(iso2: String, language: AppLanguage): Outcome<CountryDetail, FetchError>
}

interface WorldRepository {
    suspend fun cachedStats(): WorldStats?

    suspend fun refreshStats(): Outcome<WorldStats, FetchError>
}

interface ConfigRepository {
    suspend fun cachedConfig(): AppConfig?

    suspend fun refreshConfig(language: AppLanguage): Outcome<AppConfig, FetchError>

    /** 지금 보일 공지. 기간 밖이거나, 닫을 수 있는 공지 중 사용자가 닫은 것은 뺀다. */
    suspend fun visibleNotices(config: AppConfig, now: Instant): List<Notice>

    suspend fun dismissNotice(id: Int)

    /** 권장 업데이트를 닫았을 때의 최신 버전. 닫은 적이 없으면 null. */
    suspend fun dismissedUpdate(): AppVersion?

    suspend fun dismissUpdate(latest: AppVersion)
}

interface ReportRepository {
    /** 신고를 보낸다. 성공하면 null 이고 보낸 시각을 기기에 남긴다. */
    suspend fun submit(draft: ReportDraft, language: AppLanguage): ReportError?

    /** 마지막으로 보낸 시각. */
    suspend fun lastSentAt(): Instant?
}

/** 기도 기록. 이 기기에만 있고 되살릴 곳이 없으므로, 읽지 못하면 덮어쓰지 않는다. */
interface PrayerRecordRepository {
    /** 모든 기록. 바뀔 때마다 새로 나온다. 읽지 못하면 빈 기록이 나온다. */
    val records: Flow<Set<PrayerRecord>>

    /** 기도했다고 남긴다. 이미 있으면 그대로 둔다. 저장하지 못했으면 false. */
    suspend fun add(record: PrayerRecord): Boolean
}

interface PinnedCountryRepository {
    /** 고정한 나라의 ISO2. 앞이 위다. */
    val pinned: Flow<List<String>>

    /** 지금 저장된 목록을 [change] 의 결과로 바꾼다. 중복은 처음 것만 남긴다. 잇달아 불러도 앞의 변경이 사라지지 않는다. */
    suspend fun updatePinned(change: (List<String>) -> List<String>)
}
