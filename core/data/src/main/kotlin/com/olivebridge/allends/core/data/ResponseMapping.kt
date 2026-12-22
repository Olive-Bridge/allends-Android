package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.domain.AppConfig
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.CountryContent
import com.olivebridge.allends.core.domain.CountryDetail
import com.olivebridge.allends.core.domain.CountryMap
import com.olivebridge.allends.core.domain.CountryPhoto
import com.olivebridge.allends.core.domain.CountryStats
import com.olivebridge.allends.core.domain.CountrySummary
import com.olivebridge.allends.core.domain.DataAttribution
import com.olivebridge.allends.core.domain.ImageScale
import com.olivebridge.allends.core.domain.Notice
import com.olivebridge.allends.core.domain.PartOfTotal
import com.olivebridge.allends.core.domain.Religion
import com.olivebridge.allends.core.domain.ReligionShare
import com.olivebridge.allends.core.domain.TodayCountry
import com.olivebridge.allends.core.domain.UpdatePolicy
import com.olivebridge.allends.core.domain.WorldStats
import com.olivebridge.allends.core.network.ConfigDto
import com.olivebridge.allends.core.network.CountryContentDto
import com.olivebridge.allends.core.network.CountryDetailDto
import com.olivebridge.allends.core.network.CountryListDto
import com.olivebridge.allends.core.network.CountryStatsDto
import com.olivebridge.allends.core.network.NoticeDto
import com.olivebridge.allends.core.network.PartOfTotalDto
import com.olivebridge.allends.core.network.PhotoDto
import com.olivebridge.allends.core.network.TodayDto
import com.olivebridge.allends.core.network.WorldDto
import java.math.BigDecimal
import java.net.URI
import java.net.URISyntaxException
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

/** 서버 응답을 도메인으로 바꾼다. 값의 형식이 틀렸으면 null. */
internal fun <T> mapOrNull(map: () -> T): T? = try {
    map()
} catch (_: IllegalArgumentException) {
    null
} catch (_: DateTimeException) {
    null
}

internal fun TodayDto.toDomain() = TodayCountry(LocalDate.parse(date), iso2, cycleNumber, isOverride)

internal fun CountryListDto.toDomain() = countries.map { CountrySummary(it.iso2, Continent.fromKey(it.region)) }

internal fun CountryDetailDto.toDomain() = CountryDetail(
    iso2 = iso2,
    continent = Continent.fromKey(region),
    subregion = subregion,
    stats = stats?.toDomain(),
    content = content?.toDomain(),
    sources = sources,
    photo = photo?.toDomain(),
    map = CountryMap(imageUrls(map.base), imageUrls(map.highlight)),
    attribution = DataAttribution(attribution.text, url(attribution.url)),
)

private fun CountryStatsDto.toDomain() = CountryStats(
    population = population,
    unreachedPopulation = unreachedPopulation.toDomain(),
    unreachedGroups = unreachedGroups.toDomain(),
    primaryReligion = Religion.fromKey(primaryReligion),
    religions = religions.map { ReligionShare(Religion.fromKey(it.key), decimal(it.percent)) },
    fetchedAt = instant(fetchedAt),
)

private fun CountryContentDto.toDomain() = CountryContent(
    language = requireNotNull(AppLanguage.fromTag(lang)),
    body = body,
    prayers = prayers,
    writtenOn = LocalDate.parse(writtenOn),
    reviewedOn = reviewedOn?.let(LocalDate::parse),
)

private fun PhotoDto.toDomain() =
    CountryPhoto(url(url), width, height, photographerName, url(photographerUrl), url(sourceUrl))

internal fun WorldDto.toDomain() = WorldStats(
    unreachedPopulation = unreachedPopulation.toDomain(),
    unreachedGroups = unreachedGroups.toDomain(),
    languagesWithoutResources = languagesWithoutResources.toDomain(),
    christianPercent = decimal(christianPercent),
    fetchedAt = instant(fetchedAt),
)

/** 주소나 시각이 잘못된 공지는 뺀다. 공지 하나 때문에 업데이트 정책까지 잃지 않게 한다. */
internal fun ConfigDto.toDomain() = AppConfig(
    update = update?.let {
        UpdatePolicy(
            minimumVersion = requireNotNull(AppVersion.parse(it.minimumVersion)),
            latestVersion = requireNotNull(AppVersion.parse(it.latestVersion)),
            storeUrl = url(it.storeUrl),
        )
    },
    notices = notices.mapNotNull { mapOrNull { it.toDomain() } },
)

private fun NoticeDto.toDomain() =
    Notice(id, title, body, url?.let(::url), dismissible, instant(startsAt), endsAt?.let(::instant))

private fun PartOfTotalDto.toDomain() = PartOfTotal(part, total, decimal(percent))

/** 앱이 모르는 배율은 무시한다. */
private fun imageUrls(byScale: Map<String, String>): Map<ImageScale, String> =
    ImageScale.entries.mapNotNull { scale -> byScale[scale.key]?.let { scale to url(it) } }.toMap()

private val DECIMAL = Regex("-?[0-9]+(\\.[0-9]+)?")

private fun decimal(text: String): BigDecimal {
    require(DECIMAL.matches(text))
    return BigDecimal(text)
}

// Android 8~11 의 Instant.parse 는 Z 로 끝나는 시각만 읽는다.
private fun instant(text: String): Instant = OffsetDateTime.parse(text).toInstant()

private fun url(text: String): String {
    val uri = try {
        URI(text)
    } catch (exception: URISyntaxException) {
        throw IllegalArgumentException(exception)
    }
    // 앱이 여는 주소라 웹 주소만 받는다.
    require(uri.scheme == "https" && uri.host != null)
    return text
}
