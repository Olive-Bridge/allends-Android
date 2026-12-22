package com.olivebridge.allends.feature.world

import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.CountrySummary
import java.util.Locale

/** 이름, 색인 키, 검색할 글자를 미리 구한 나라. */
internal data class NamedCountry(val iso2: String, val continent: Continent?, val name: String, val key: String) {
    private val searchName = searchable(name)

    /** [term] 은 [searchable] 을 거친 검색어다. 비어 있으면 모두 맞는다. */
    fun matches(term: String) = term in searchName
}

internal data class CountrySection(val key: String, val countries: List<NamedCountry>)

/** 화면에 보일 목록. 고정한 나라는 [sections] 에 다시 나오지 않는다. */
internal data class WorldList(val pinned: List<NamedCountry>, val sections: List<CountrySection>) {
    val count = pinned.size + sections.sumOf { it.countries.size }
}

/** [language] 의 사전순으로 놓은 나라. 거르기만 할 때 다시 정렬하지 않도록 한 번 만들어 둔다. */
internal fun sortedByName(
    countries: List<CountrySummary>,
    language: AppLanguage,
    name: (String) -> String,
): List<NamedCountry> {
    val order = NameOrder(language)
    return countries
        .map { country -> name(country.iso2).let { NamedCountry(country.iso2, country.continent, it, order.key(it)) } }
        .sortedWith(compareBy(order.comparator, NamedCountry::name))
}

/**
 * 대륙과 검색어로 거르고 고정한 나라를 따로 뺀다.
 *
 * @param countries [sortedByName] 의 결과
 * @param continent null 이면 전체
 * @param pinned 고정한 나라의 ISO2. 앞이 위다.
 */
internal fun worldList(
    countries: List<NamedCountry>,
    keys: List<String>,
    continent: Continent?,
    query: String,
    pinned: List<String>,
): WorldList {
    val term = searchable(query)
    val visible = countries.filter { (continent == null || it.continent == continent) && it.matches(term) }
    val byCode = visible.associateBy { it.iso2 }
    val pinnedCountries = pinned.mapNotNull(byCode::get)
    val groups = (visible - pinnedCountries.toSet()).groupBy { it.key }
    // 색인에 없는 키는 맨 뒤에 둔다.
    val order = keys + (groups.keys - keys.toSet()).sorted()
    return WorldList(pinnedCountries, order.mapNotNull { key -> groups[key]?.let { CountrySection(key, it) } })
}

/** 앞뒤 공백, 대소문자, 악센트를 가리지 않게 만든 글자. 공백만 있으면 빈 문자열이다. */
internal fun searchable(text: String): String = text.trim().withoutMarks().lowercase(Locale.ROOT)

/** 보이는 고정 나라를 [visible] 순서로 놓는다. 검색이나 대륙 탭에 가려진 나라는 순서를 지킨 채 뒤로 간다. */
internal fun reorderPinned(pinned: List<String>, visible: List<String>): List<String> =
    visible.filter { it in pinned } + (pinned - visible.toSet())
