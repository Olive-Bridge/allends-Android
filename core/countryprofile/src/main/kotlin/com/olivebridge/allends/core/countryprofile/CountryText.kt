package com.olivebridge.allends.core.countryprofile

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.olivebridge.allends.core.designsystem.AppColors
import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.Religion

@get:StringRes
val Continent.label: Int
    get() = when (this) {
        Continent.ASIA -> R.string.cp_asia
        Continent.AFRICA -> R.string.cp_africa
        Continent.EUROPE -> R.string.cp_europe
        Continent.AMERICAS -> R.string.cp_americas
        Continent.OCEANIA -> R.string.cp_oceania
    }

@get:StringRes
internal val Religion.label: Int
    get() = when (this) {
        Religion.CHRISTIANITY -> R.string.cp_religion_christianity
        Religion.ISLAM -> R.string.cp_religion_islam
        Religion.BUDDHISM -> R.string.cp_religion_buddhism
        Religion.HINDUISM -> R.string.cp_religion_hinduism
        Religion.ETHNIC -> R.string.cp_religion_ethnic
        Religion.NONRELIGIOUS -> R.string.cp_religion_nonreligious
        Religion.OTHER -> R.string.cp_religion_other
        Religion.UNKNOWN -> R.string.cp_religion_unknown
    }

/** 막대와 범례의 칸 색. 모든 나라에서 같은 색이다. */
internal fun Religion.color(colors: AppColors): Color = when (this) {
    Religion.CHRISTIANITY -> colors.religionChristianity
    Religion.ISLAM -> colors.religionIslam
    Religion.BUDDHISM -> colors.religionBuddhism
    Religion.HINDUISM -> colors.religionHinduism
    Religion.ETHNIC -> colors.religionEthnic
    Religion.NONRELIGIOUS -> colors.religionNonReligious
    Religion.OTHER -> colors.religionOther
    Religion.UNKNOWN -> colors.religionUnknown
}

/** 서버의 M49 하위 지역 키 22개. */
internal val SubregionLabels = mapOf(
    "northern_africa" to R.string.cp_northern_africa,
    "eastern_africa" to R.string.cp_eastern_africa,
    "middle_africa" to R.string.cp_middle_africa,
    "southern_africa" to R.string.cp_southern_africa,
    "western_africa" to R.string.cp_western_africa,
    "caribbean" to R.string.cp_caribbean,
    "central_america" to R.string.cp_central_america,
    "south_america" to R.string.cp_south_america,
    "northern_america" to R.string.cp_northern_america,
    "central_asia" to R.string.cp_central_asia,
    "eastern_asia" to R.string.cp_eastern_asia,
    "south_eastern_asia" to R.string.cp_south_eastern_asia,
    "southern_asia" to R.string.cp_southern_asia,
    "western_asia" to R.string.cp_western_asia,
    "eastern_europe" to R.string.cp_eastern_europe,
    "northern_europe" to R.string.cp_northern_europe,
    "southern_europe" to R.string.cp_southern_europe,
    "western_europe" to R.string.cp_western_europe,
    "australia_and_new_zealand" to R.string.cp_australia_and_new_zealand,
    "melanesia" to R.string.cp_melanesia,
    "micronesia" to R.string.cp_micronesia,
    "polynesia" to R.string.cp_polynesia,
)

/** "동아시아 · 아시아". 앱이 모르는 지역은 뺀다. */
internal fun regionLine(resources: Resources, subregion: String, continent: Continent?): String {
    val names = listOfNotNull(SubregionLabels[subregion], continent?.label).map(resources::getString)
    return if (names.size == 2) resources.getString(R.string.cp_region, names[0], names[1]) else names.joinToString("")
}

/** "출처: 한국리서치(2025), … 외 · 작성일 2026. 11. 26." 둘 다 없으면 null. */
internal fun sourceLine(resources: Resources, sources: List<String>, date: String?): String? {
    val names = joinedSources(resources, sources)
    return when {
        names.isEmpty() -> date?.let { resources.getString(R.string.cp_date, it) }
        date == null -> resources.getString(R.string.cp_source, names)
        else -> resources.getString(R.string.cp_source_date, names, date)
    }
}

/** 서버는 출처를 언어마다 두지 않고 마지막 출처 끝에 " 외"를 붙여 보낸다. 떼고 앱 언어의 표기를 목록 전체에 붙인다. */
private fun joinedSources(resources: Resources, sources: List<String>): String {
    val last = sources.lastOrNull() ?: return ""
    if (!last.endsWith(OTHERS)) return sources.joinToString()
    val names = (sources.dropLast(1) + last.removeSuffix(OTHERS).trim()).filter(String::isNotEmpty).joinToString()
    return if (names.isEmpty()) "" else resources.getString(R.string.cp_others, names)
}

private const val OTHERS = " 외"

/** 받침에 따라 을/를을 고른 버튼 문구. 한국어가 아니면 두 문구가 같다. */
internal fun prayTitle(resources: Resources, countryName: String): String {
    val last = countryName.lastOrNull()
    // 한글 음절은 받침 없는 글자부터 28개씩 묶여 있다.
    val hasFinalConsonant = last != null && last in '가'..'힣' && (last - '가') % 28 != 0
    return resources.getString(if (hasFinalConsonant) R.string.cp_pray_eul else R.string.cp_pray_reul, countryName)
}
