package com.olivebridge.allends.core.domain

import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow

fun countryDetail(iso2: String, language: AppLanguage = AppLanguage.KOREAN, body: String = "본문") = CountryDetail(
    iso2 = iso2,
    continent = Continent.ASIA,
    subregion = "eastern_asia",
    stats = null,
    content = CountryContent(language, body, listOf("기도"), LocalDate.of(2026, 11, 26), null),
    sources = emptyList(),
    photo = null,
    map = CountryMap(emptyMap(), emptyMap()),
    attribution = DataAttribution("", ""),
)

/** [server] 와 [saved] 에 넣은 나라를 준다. 서버에 없으면 받지 못한 것이다. */
class FakeTodayRepository : TodayRepository {
    val server = mutableMapOf<LocalDate, String>()
    val saved = mutableMapOf<LocalDate, String>()
    val requests = mutableListOf<LocalDate>()

    /** 서버가 답하기 전에 기다릴 일. */
    var beforeReply: suspend () -> Unit = {}

    override suspend fun cachedCountry(date: LocalDate) = saved[date]?.let { TodayCountry(date, it, 1, false) }

    override suspend fun refreshCountry(date: LocalDate): Outcome<TodayCountry, FetchError> {
        requests += date
        beforeReply()
        val iso2 = server[date] ?: return Outcome.Failure(FetchError.UNAVAILABLE)
        return Outcome.Success(TodayCountry(date, iso2, 1, false))
    }
}

class FakeCountryRepository : CountryRepository {
    val server = mutableMapOf<Pair<String, AppLanguage>, CountryDetail>()
    val saved = mutableMapOf<Pair<String, AppLanguage>, CountryDetail>()
    val requests = mutableListOf<Pair<String, AppLanguage>>()
    var detailError = FetchError.UNAVAILABLE
    var beforeReply: suspend () -> Unit = {}

    var serverList: List<CountrySummary>? = null
    var savedList: List<CountrySummary>? = null
    var listRequests = 0

    override suspend fun cachedCountries() = savedList

    override suspend fun refreshCountries(): Outcome<List<CountrySummary>, FetchError> {
        listRequests++
        beforeReply()
        return serverList?.let { Outcome.Success(it) } ?: Outcome.Failure(FetchError.UNAVAILABLE)
    }

    override suspend fun cachedDetail(iso2: String, language: AppLanguage) = saved[iso2 to language]

    override suspend fun refreshDetail(iso2: String, language: AppLanguage): Outcome<CountryDetail, FetchError> {
        requests += iso2 to language
        beforeReply()
        return server[iso2 to language]?.let { Outcome.Success(it) } ?: Outcome.Failure(detailError)
    }
}

class FakeWorldRepository : WorldRepository {
    var server: WorldStats? = null
    var saved: WorldStats? = null
    var requests = 0
    var beforeReply: suspend () -> Unit = {}

    override suspend fun cachedStats() = saved

    override suspend fun refreshStats(): Outcome<WorldStats, FetchError> {
        requests++
        beforeReply()
        return server?.let { Outcome.Success(it) } ?: Outcome.Failure(FetchError.UNAVAILABLE)
    }
}

class FakePrayerRecordRepository : PrayerRecordRepository {
    override val records = MutableStateFlow(emptySet<PrayerRecord>())
    var canSave = true

    override suspend fun add(record: PrayerRecord): Boolean {
        if (canSave) records.value += record
        return canSave
    }
}

class FakeReminderSettingsRepository : ReminderSettingsRepository {
    override val settings = MutableStateFlow(ReminderSettings.DEFAULT)

    override suspend fun update(change: (ReminderSettings) -> ReminderSettings) {
        settings.value = change(settings.value)
    }
}

class FakeNotificationPermissionRepository : NotificationPermissionRepository {
    var isGranted = false
    var isAsked = false

    override suspend fun current() = when {
        isGranted -> NotificationPermission.GRANTED
        isAsked -> NotificationPermission.DENIED
        else -> NotificationPermission.NOT_ASKED
    }

    override suspend fun markAsked() {
        isAsked = true
    }
}

class FakeDisplayPreferencesRepository : DisplayPreferencesRepository {
    override val preferences = MutableStateFlow(DisplayPreferences())

    override suspend fun update(change: (DisplayPreferences) -> DisplayPreferences) {
        preferences.value = change(preferences.value)
    }
}

/** [server] 가 null 이면 받지 못한다. */
class FakeConfigRepository(var saved: AppConfig? = null, var server: AppConfig? = null) : ConfigRepository {
    val dismissedNotices = mutableSetOf<Int>()
    private var dismissedUpdate: AppVersion? = null

    override suspend fun cachedConfig() = saved

    override suspend fun refreshConfig(language: AppLanguage) =
        server?.let { Outcome.Success(it) } ?: Outcome.Failure(FetchError.UNAVAILABLE)

    override suspend fun visibleNotices(config: AppConfig, now: Instant) =
        config.notices.filter { it.isActiveAt(now) && it.id !in dismissedNotices }

    override suspend fun dismissNotice(id: Int) {
        dismissedNotices += id
    }

    override suspend fun dismissedUpdate() = dismissedUpdate

    override suspend fun dismissUpdate(latest: AppVersion) {
        dismissedUpdate = latest
    }
}

/** [error] 가 null 이면 보낸 것으로 한다. */
class FakeReportRepository(private val now: () -> Instant) : ReportRepository {
    var error: ReportError? = null
    var sentAt: Instant? = null
    val sent = mutableListOf<ReportDraft>()
    var beforeReply: suspend () -> Unit = {}

    override suspend fun submit(draft: ReportDraft, language: AppLanguage): ReportError? {
        sent += draft
        beforeReply()
        if (error == null) sentAt = now()
        return error
    }

    override suspend fun lastSentAt() = sentAt
}

class FakePinnedCountryRepository(vararg iso2s: String) : PinnedCountryRepository {
    override val pinned = MutableStateFlow(iso2s.toList())

    override suspend fun updatePinned(change: (List<String>) -> List<String>) {
        pinned.value = change(pinned.value).distinct()
    }
}
