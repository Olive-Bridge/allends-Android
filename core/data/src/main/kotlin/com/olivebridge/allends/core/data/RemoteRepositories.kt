package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.CountryDetail
import com.olivebridge.allends.core.domain.CountryRepository
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.domain.TodayCountry
import com.olivebridge.allends.core.domain.TodayRepository
import com.olivebridge.allends.core.domain.WorldRepository
import com.olivebridge.allends.core.domain.WorldStats
import com.olivebridge.allends.core.network.CountryDetailDto
import com.olivebridge.allends.core.network.CountryListDto
import com.olivebridge.allends.core.network.PublicApi
import com.olivebridge.allends.core.network.TodayDto
import com.olivebridge.allends.core.network.WorldDto
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope

// 겹친 요청을 합치므로 앱에서 하나씩만 만들어 쓴다. scope 는 앱이 살아 있는 동안 도는 것이다.

class RemoteTodayRepository(
    private val api: PublicApi,
    snapshots: Snapshots,
    reporter: DiagnosticReporter,
    scope: CoroutineScope,
) : TodayRepository {
    private val source = RemoteSource(
        "getToday",
        TodayDto.serializer(),
        snapshots,
        reporter,
        mapOf(
            "DATE_OUT_OF_RANGE" to FetchError.DATE_OUT_OF_RANGE,
            "ROTATION_NOT_STARTED" to FetchError.ROTATION_NOT_STARTED,
        ),
        TodayDto::toDomain,
    )
    private val inFlight = SingleFlight<LocalDate, Outcome<TodayCountry, FetchError>>(scope)

    override suspend fun cachedCountry(date: LocalDate) = source.cached(SnapshotKey.today(date))

    override suspend fun refreshCountry(date: LocalDate) = inFlight.run(date) {
        source.refresh(SnapshotKey.today(date)) { api.getToday(date.toString()) }
    }
}

class RemoteCountryRepository(
    private val api: PublicApi,
    snapshots: Snapshots,
    reporter: DiagnosticReporter,
    scope: CoroutineScope,
) : CountryRepository {
    private val list =
        RemoteSource(
            "listCountries",
            CountryListDto.serializer(),
            snapshots,
            reporter,
            toDomain = CountryListDto::toDomain,
        )
    private val detail = RemoteSource(
        "getCountry",
        CountryDetailDto.serializer(),
        snapshots,
        reporter,
        mapOf("COUNTRY_NOT_FOUND" to FetchError.NOT_FOUND),
        CountryDetailDto::toDomain,
    )
    private val listInFlight = SingleFlight<Unit, Outcome<List<CountrySummary>, FetchError>>(scope)
    private val detailInFlight = SingleFlight<Pair<String, AppLanguage>, Outcome<CountryDetail, FetchError>>(scope)

    override suspend fun cachedCountries() = list.cached(SnapshotKey.COUNTRY_LIST)

    override suspend fun refreshCountries() = listInFlight.run(Unit) {
        list.refresh(SnapshotKey.COUNTRY_LIST) { api.listCountries() }
    }

    override suspend fun cachedDetail(iso2: String, language: AppLanguage) =
        detail.cached(SnapshotKey.country(iso2, language))

    override suspend fun refreshDetail(iso2: String, language: AppLanguage) = detailInFlight.run(iso2 to language) {
        detail.refresh(SnapshotKey.country(iso2, language)) { api.getCountry(iso2, language.tag) }
    }
}

class RemoteWorldRepository(
    private val api: PublicApi,
    snapshots: Snapshots,
    reporter: DiagnosticReporter,
    scope: CoroutineScope,
) : WorldRepository {
    private val source =
        RemoteSource("getWorld", WorldDto.serializer(), snapshots, reporter, toDomain = WorldDto::toDomain)
    private val inFlight = SingleFlight<Unit, Outcome<WorldStats, FetchError>>(scope)

    override suspend fun cachedStats() = source.cached(SnapshotKey.WORLD)

    override suspend fun refreshStats() = inFlight.run(Unit) { source.refresh(SnapshotKey.WORLD) { api.getWorld() } }
}
