package com.olivebridge.allends.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// 공개 API(/v1)의 응답과 요청. 기준은 서버의 app/schemas/public.py 다.
// 저장본도 이 형식 그대로 기기에 남는다. 서버가 필드를 더해도 읽히게 모르는 필드는 무시한다.

@Serializable
data class TodayDto(
    val date: String,
    val iso2: String,
    @SerialName("cycle_no") val cycleNumber: Int?,
    @SerialName("is_override") val isOverride: Boolean,
)

@Serializable
data class CountryListDto(val countries: List<CountrySummaryDto>)

@Serializable
data class CountrySummaryDto(val iso2: String, @SerialName("m49_region") val region: String)

@Serializable
data class CountryDetailDto(
    val iso2: String,
    @SerialName("m49_region") val region: String,
    @SerialName("m49_subregion") val subregion: String,
    val stats: CountryStatsDto?,
    val content: CountryContentDto?,
    val sources: List<String>,
    val photo: PhotoDto?,
    val map: MapDto,
    val attribution: AttributionDto,
)

@Serializable
data class PartOfTotalDto(val part: Long, val total: Long, @SerialName("pct") val percent: String)

@Serializable
data class CountryStatsDto(
    val population: Long,
    @SerialName("unreached_population") val unreachedPopulation: PartOfTotalDto,
    @SerialName("unreached_groups") val unreachedGroups: PartOfTotalDto,
    @SerialName("primary_religion") val primaryReligion: String,
    val religions: List<ReligionShareDto>,
    @SerialName("fetched_at") val fetchedAt: String,
)

@Serializable
data class ReligionShareDto(val key: String, @SerialName("pct") val percent: String)

@Serializable
data class CountryContentDto(
    val lang: String,
    val body: String,
    val prayers: List<String>,
    @SerialName("written_on") val writtenOn: String,
    @SerialName("reviewed_on") val reviewedOn: String?,
)

@Serializable
data class PhotoDto(
    val url: String,
    val width: Int,
    val height: Int,
    @SerialName("photographer_name") val photographerName: String,
    @SerialName("photographer_url") val photographerUrl: String,
    @SerialName("source_url") val sourceUrl: String,
)

/** 배율(`2x`, `3x`)별 그림 주소. */
@Serializable
data class MapDto(val base: Map<String, String>, val highlight: Map<String, String>)

@Serializable
data class AttributionDto(val text: String, val url: String)

@Serializable
data class WorldDto(
    @SerialName("unreached_population") val unreachedPopulation: PartOfTotalDto,
    @SerialName("unreached_groups") val unreachedGroups: PartOfTotalDto,
    @SerialName("languages_without_resources") val languagesWithoutResources: PartOfTotalDto,
    @SerialName("christian_pct") val christianPercent: String,
    @SerialName("fetched_at") val fetchedAt: String,
)

@Serializable
data class ConfigDto(val update: UpdatePolicyDto?, val notices: List<NoticeDto>)

@Serializable
data class UpdatePolicyDto(
    @SerialName("min_version") val minimumVersion: String,
    @SerialName("latest_version") val latestVersion: String,
    @SerialName("store_url") val storeUrl: String,
)

@Serializable
data class NoticeDto(
    val id: Int,
    val title: String,
    val body: String,
    val url: String?,
    val dismissible: Boolean,
    @SerialName("starts_at") val startsAt: String,
    @SerialName("ends_at") val endsAt: String?,
)

@Serializable
data class ReportDto(
    val category: String,
    /** 잘못된 정보일 때만 보낸다. null 이면 필드를 뺀다. */
    val iso2: String? = null,
    val body: String,
    val platform: String,
    @SerialName("app_version") val appVersion: String,
    @SerialName("os_version") val osVersion: String,
    @SerialName("device_model") val deviceModel: String,
    val lang: String,
)

@Serializable
data class ReportCreatedDto(val id: Int)

@Serializable
internal data class ErrorDto(val error: Detail) {
    @Serializable
    data class Detail(val code: String)
}
