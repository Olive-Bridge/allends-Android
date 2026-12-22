package com.olivebridge.allends.core.persistence

import androidx.datastore.core.CorruptionException
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.SetSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PersistenceTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val day = LocalDate.parse("2026-11-28")

    @Test
    fun `저장본을 쓰고 읽고 지운다`() = runTest {
        val directory = File(folder.root, "a/b")
        val store = SnapshotStore(directory)
        assertNull(store.read("world"))
        assertEquals(emptyList<String>(), store.keys())

        store.write("world", "처음")
        store.write("world", "나중")
        assertEquals("나중", SnapshotStore(directory).read("world"))
        assertEquals(listOf("world.json"), directory.list().orEmpty().toList())

        store.remove("world")
        store.remove("world")
        assertNull(store.read("world"))
    }

    @Test
    fun `조건에 맞는 저장본만 지운다`() = runTest {
        val store = SnapshotStore(folder.root)
        store.write("a", "old")
        store.write("b", "new")
        for (key in listOf("a", "b", "missing")) store.removeIf(key) { it == "old" }
        assertEquals(listOf("b"), store.keys())
    }

    @Test
    fun `폴더 밖을 가리키는 키는 받지 않는다`() {
        assertThrows(IllegalArgumentException::class.java) {
            runTest { SnapshotStore(folder.root).read("../secret") }
        }
    }

    private fun dates(
        file: File,
        scope: CoroutineScope,
        onCorruption: ((CorruptionException) -> Set<LocalDate>)? = null,
    ) = jsonDataStore(file, scope, SetSerializer(LocalDateSerializer), emptySet(), onCorruption)

    @Test
    fun `값을 JSON 으로 남긴다`() = runTest {
        val file = File(folder.root, "dates")
        val store = dates(file, backgroundScope)
        assertEquals(emptySet<LocalDate>(), store.data.first())
        store.updateData { it + day }
        assertEquals(setOf(day), store.data.first())
        assertEquals("""["2026-11-28"]""", file.readText())
    }

    @Test
    fun `해석하지 못하는 파일은 읽지도 덮어쓰지도 않는다`() = runTest {
        for (broken in listOf("not json", """["2026-02-30"]""")) {
            val file = folder.newFile().apply { writeText(broken) }
            val store = dates(file, backgroundScope)
            assertTrue(runCatching { store.data.first() }.exceptionOrNull() is CorruptionException)
            assertTrue(runCatching { store.updateData { it + day } }.exceptionOrNull() is CorruptionException)
            assertEquals(broken, file.readText())
        }
    }

    @Test
    fun `대신할 값을 주면 해석하지 못하는 파일을 바꾼다`() = runTest {
        val file = folder.newFile().apply { writeText("not json") }
        assertEquals(setOf(day), dates(file, backgroundScope) { setOf(day) }.data.first())
    }
}
