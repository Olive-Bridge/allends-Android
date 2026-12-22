package com.olivebridge.allends.core.domain

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/** 나라 목록을 아직 받지 못했을 때 쓰는 전체 나라 수. 서버 목록과 같다. */
const val TOTAL_COUNTRY_COUNT = 197

/** 나라 목록의 한 줄. 이름은 기기의 언어 데이터로 표시한다. */
data class CountrySummary(
    /** ISO 3166-1 alpha-2(대문자). */
    val iso2: String,
    /** 모르는 지역이면 null. */
    val continent: Continent?,
)

/** UN M49 지역. */
enum class Continent(val key: String) {
    ASIA("asia"),
    AFRICA("africa"),
    EUROPE("europe"),
    AMERICAS("americas"),
    OCEANIA("oceania"),
    ;

    companion object {
        fun fromKey(key: String): Continent? = entries.find { it.key == key }
    }
}

data class CountryDetail(
    val iso2: String,
    val continent: Continent?,
    /** UN M49 하위 지역의 키(예: `eastern_asia`). */
    val subregion: String,
    /** Joshua Project 수치. 원천과 서버 캐시가 모두 없으면 null. */
    val stats: CountryStats?,
    /** 본문과 기도제목. 게시된 글이 없으면 null. */
    val content: CountryContent?,
    /** 본문의 출처 표기. */
    val sources: List<String>,
    val photo: CountryPhoto?,
    val map: CountryMap,
    /** 수치 출처 표기(Joshua Project). */
    val attribution: DataAttribution,
)

data class CountryStats(
    val population: Long,
    val unreachedPopulation: PartOfTotal,
    val unreachedGroups: PartOfTotal,
    val primaryReligion: Religion,
    /** 종교 비율(서버가 정한 순서). */
    val religions: List<ReligionShare>,
    /** 서버가 원천에서 받은 시각. */
    val fetchedAt: Instant,
)

data class PartOfTotal(
    val part: Long,
    val total: Long,
    /** 백분율(0~100). 서버가 계산한 값을 그대로 쓴다. */
    val percent: BigDecimal,
)

data class CountryContent(
    /** 실제 언어. 요청한 언어의 글이 없으면 영어로 내려오므로 요청과 다를 수 있다. */
    val language: AppLanguage,
    /** `<b>`, `<br>`, `<span class="accent">` 만 들어 있는 HTML. */
    val body: String,
    val prayers: List<String>,
    val writtenOn: LocalDate,
    val reviewedOn: LocalDate?,
)

data class CountryPhoto(
    val url: String,
    val width: Int,
    val height: Int,
    val photographerName: String,
    val photographerUrl: String,
    /** 원본 사진 페이지. */
    val sourceUrl: String,
)

/** 배율별 지도 그림. [highlight] 를 [base] 위에 겹친다. 둘 다 투명도만 있어 앱이 색을 입힌다. */
data class CountryMap(val base: Map<ImageScale, String>, val highlight: Map<ImageScale, String>)

enum class ImageScale(val key: String) {
    X2("2x"),
    X3("3x"),
}

data class DataAttribution(val text: String, val url: String)

/** 국기 이모지. 대문자 A~Z 두 글자가 아니면 null. */
fun countryFlag(iso2: String): String? {
    if (iso2.length != 2 || iso2.any { it !in 'A'..'Z' }) return null
    return iso2.map { String(Character.toChars(REGIONAL_INDICATOR_A + (it - 'A'))) }.joinToString("")
}

private const val REGIONAL_INDICATOR_A = 0x1F1E6
