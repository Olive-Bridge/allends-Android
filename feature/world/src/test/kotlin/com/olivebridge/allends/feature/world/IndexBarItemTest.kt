package com.olivebridge.allends.feature.world

import androidx.compose.ui.unit.dp
import com.olivebridge.allends.core.countryprofile.indexKeys
import com.olivebridge.allends.core.domain.AppLanguage
import com.olivebridge.allends.feature.world.IndexBarItem.Fold
import com.olivebridge.allends.feature.world.IndexBarItem.Key
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IndexBarItemTest {
    private val latin = AppLanguage.ENGLISH.indexKeys

    private fun fold(capacity: Int, available: Set<String> = latin.toSet()) = indexBarItems(latin, available, capacity)

    @Test
    fun `언어에 맞는 색인을 쓴다`() {
        val sizes = AppLanguage.entries.associate { it.tag to it.indexKeys.size }
        val expected = mapOf(
            "ko" to 14,
            "en" to 26,
            "es" to 26,
            "pt" to 26,
            "zh-Hans" to 23,
            "zh-Hant" to 23,
            "fr" to 26,
        )
        assertEquals(expected, sizes)
    }

    @Test
    fun `칸이 충분하면 나라가 없는 키도 둔다`() {
        assertEquals(latin.map(::Key), fold(26, setOf("A")))
    }

    @Test
    fun `칸이 모자라면 나라가 없는 키부터 뺀다`() {
        assertEquals(listOf(Key("B"), Key("M"), Key("Z")), fold(11, setOf("B", "M", "Z")))
        assertEquals(emptyList<IndexBarItem>(), fold(5, emptySet()))
    }

    @Test
    fun `그래도 넘치면 키와 점을 번갈아 칸 안에 넣는다`() {
        (3..25).forEach { capacity ->
            val items = fold(capacity)
            assertTrue("$capacity", items.size <= capacity)
            assertEquals(Key("A"), items.first())
            assertEquals(Key("Z"), items.last())
            assertEquals("$capacity", items.map { it.key }.distinct().sorted(), items.map { it.key })
            assertTrue("$capacity", items.zipWithNext().none { (a, b) -> a is Fold && b is Fold })
        }
    }

    @Test
    fun `점은 접힌 키의 가운데로 간다`() {
        assertEquals(listOf(Key("A"), Fold("M"), Key("Z")), fold(3))
    }

    @Test
    fun `칸이 아주 적어도 처음과 점과 마지막은 남긴다`() {
        (0..2).forEach { assertEquals(3, fold(it).size) }
    }

    @Test
    fun `높이에 들어가는 칸을 센다`() {
        val expected = mapOf(0 to 0, 22 to 1, 46 to 2, 621 to 25, 622 to 26, -10 to 0)
        assertEquals(expected, expected.mapValues { indexCapacity(it.key.dp) })
    }
}
