package com.olivebridge.allends.feature.world

import com.olivebridge.allends.core.domain.Continent
import com.olivebridge.allends.core.domain.Continent.AFRICA
import com.olivebridge.allends.core.domain.Continent.ASIA
import org.junit.Assert.assertEquals
import org.junit.Test

class WorldListTest {
    private val countries = listOf(
        NamedCountry("GH", AFRICA, "가나", "ㄱ"),
        NamedCountry("KR", ASIA, "대한민국", "ㄷ"),
        NamedCountry("MN", ASIA, "몽골", "ㅁ"),
        NamedCountry("MM", ASIA, "미얀마", "ㅁ"),
        NamedCountry("EG", AFRICA, "Égypte", "E"),
    )

    private fun list(continent: Continent? = null, query: String = "", pinned: List<String> = emptyList()) =
        worldList(countries, listOf("ㄱ", "ㄷ", "ㅁ"), continent, query, pinned)

    private fun WorldList.codes() = sections.flatMap { section -> section.countries.map { it.iso2 } }

    @Test
    fun `나라가 있는 키만 색인 순서로 두고 색인 밖 키는 맨 뒤에 둔다`() {
        assertEquals(listOf("ㄱ", "ㄷ", "ㅁ", "E"), list().sections.map { it.key })
        assertEquals(listOf("MN", "MM"), list().sections[2].countries.map { it.iso2 })
    }

    @Test
    fun `고정한 나라는 고정한 순서로 위에 오고 아래 목록에서 빠진다`() {
        val list = list(pinned = listOf("MM", "GH"))
        assertEquals(listOf("MM", "GH"), list.pinned.map { it.iso2 })
        assertEquals(listOf("KR", "MN", "EG"), list.codes())
        assertEquals(5, list.count)
    }

    @Test
    fun `대륙과 검색은 고정한 나라에도 적용된다`() {
        val list = list(ASIA, "미얀", pinned = listOf("GH", "MM", "KR"))
        assertEquals(listOf("MM"), list.pinned.map { it.iso2 })
        assertEquals(1, list.count)
    }

    @Test
    fun `검색은 앞뒤 공백, 대소문자, 악센트를 가리지 않는다`() {
        listOf("egypte", "ÉGYPTE", " gyp ").forEach { assertEquals(it, listOf("EG"), list(query = it).codes()) }
        assertEquals(5, list(query = "  ").count)
        assertEquals(0, list(query = "maroc").count)
    }

    @Test
    fun `검색에서 한글은 음절 단위로 맞춘다`() {
        assertEquals(emptyList<String>(), list(query = "모").codes())
    }

    @Test
    fun `가려진 고정 나라는 순서를 지킨 채 뒤로 간다`() {
        assertEquals(listOf("C", "A", "B", "D"), reorderPinned(listOf("A", "B", "C", "D"), listOf("C", "A")))
    }

    @Test
    fun `그사이 고정을 푼 나라는 순서를 바꿔도 되살아나지 않는다`() {
        assertEquals(listOf("C", "A"), reorderPinned(listOf("A", "C"), listOf("C", "B", "A")))
    }

    @Test
    fun `색인 키의 자리는 현황, 검색, 고정한 나라를 센다`() {
        // 0 현황, 1 검색, 2 ㄱ, 3 가나, 4 ㄷ
        assertEquals(4, list().positionOf("ㄷ"))
        // 0 현황, 1 검색, 2 고정 제목, 3~4 고정, 5 ㄷ, 6 대한민국, 7 ㅁ
        assertEquals(7, list(pinned = listOf("GH", "MN")).positionOf("ㅁ"))
    }
}
