package com.olivebridge.allends.feature.world

import com.olivebridge.allends.core.countryprofile.FALLBACK_KEY
import com.olivebridge.allends.core.countryprofile.NameOrder
import com.olivebridge.allends.core.countryprofile.indexKeys
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.core.domain.AppLanguage.ENGLISH
import com.olivebridge.allends.core.domain.AppLanguage.FRENCH
import com.olivebridge.allends.core.domain.AppLanguage.KOREAN
import com.olivebridge.allends.core.domain.AppLanguage.SIMPLIFIED_CHINESE
import com.olivebridge.allends.core.domain.AppLanguage.TRADITIONAL_CHINESE
import com.olivebridge.allends.core.domain.CountrySummary
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 지원하는 가장 낮은 버전과 대상 버전의 언어 데이터로 모두 본다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 36])
class NameOrderTest {
    private fun keys(language: AppLanguage, vararg names: String) = NameOrder(language).let { names.map(it::key) }

    private fun sorted(language: AppLanguage, vararg names: String) = names.sortedWith(NameOrder(language).comparator)

    /** 에뮬레이터에서 뽑아 둔 실제 나라 이름을 화면에 보이는 순서로 묶는다. */
    private fun sections(language: AppLanguage): Map<String, List<String>> {
        val names = File("../../Scripts/fonts/country-names.tsv").readLines().map { it.split("\t") }
            .filter { it[0] == language.tag }.associate { it[1] to it[2] }
        assertEquals(197, names.size)
        val named = sortedByName(names.keys.map { CountrySummary(it, null) }, language, names::getValue)
        val list = worldList(named, language.indexKeys, continent = null, query = "", pinned = emptyList())
        // 묶은 뒤에도 전체 사전순이 그대로여야 색인을 눌러 간 자리가 맞는다.
        assertEquals(named, list.sections.flatMap { it.countries })
        return list.sections.associate { section -> section.key to section.countries.map { it.name } }
    }

    @Test
    fun `일곱 언어의 모든 나라가 색인 안에 들어가고 순서가 사전순과 같다`() {
        AppLanguage.entries.forEach { language ->
            assertEquals(language.tag, emptySet<String>(), sections(language).keys - language.indexKeys.toSet())
        }
    }

    @Test
    fun `중국어 나라는 병음 첫 글자로 묶인다`() {
        val simplified = sections(SIMPLIFIED_CHINESE)
        val traditional = sections(TRADITIONAL_CHINESE)
        val expected = mapOf("阿富汗" to "A", "秘鲁" to "B", "韩国" to "H", "美国" to "M", "中国" to "Z", "乍得" to "Z")
        assertEquals(expected, expected.mapValues { (name, _) -> simplified.entries.find { name in it.value }?.key })
        val expectedTraditional = mapOf("阿富汗" to "A", "秘魯" to "B", "南韓" to "N", "美國" to "M", "中國" to "Z")
        assertEquals(
            expectedTraditional,
            expectedTraditional.mapValues { (name, _) -> traditional.entries.find { name in it.value }?.key },
        )
    }

    @Test
    fun `한글은 초성이고 쌍자음은 기본 자음에 합친다`() {
        val names = arrayOf("가나", "미얀마", "헝가리", "인도", "까", "뚜", "빠", "싸", "짜")
        assertEquals("ㄱㅁㅎㅇㄱㄷㅂㅅㅈ".map(Char::toString), keys(KOREAN, *names))
    }

    @Test
    fun `라틴 문자는 악센트를 지운 대문자다`() {
        assertEquals(listOf("E", "B", "N"), keys(FRENCH, "éthiopie", "Brazil", "ñandú"))
    }

    @Test
    fun `글자로 시작하지 않으면 기본 키다`() {
        assertEquals(List(3) { FALLBACK_KEY }, keys(ENGLISH, "", "1", " "))
        assertEquals(List(2) { FALLBACK_KEY }, keys(SIMPLIFIED_CHINESE, "", "1"))
    }

    @Test
    fun `프랑스어는 악센트가 있는 글자를 같은 글자 자리에 둔다`() {
        val expected = listOf("Égypte", "Équateur", "Érythrée", "Espagne")
        assertEquals(expected, sorted(FRENCH, *expected.reversed().toTypedArray()))
    }

    @Test
    fun `번체도 획순이 아니라 병음순이고 秘 는 bi 자리에 온다`() {
        val expected = listOf("巴拿馬", "巴西", "秘魯", "不丹")
        assertEquals(expected, sorted(TRADITIONAL_CHINESE, *expected.reversed().toTypedArray()))
    }
}
