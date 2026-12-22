package com.olivebridge.allends.core.persistence

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * 서버 응답 저장본. 키 하나가 [directory] 안의 파일 하나다.
 *
 * 읽기와 쓰기를 한 번에 하나씩 해서, 정리하는 사이에 새로 저장된 값을 지우지 않는다. 실패하면 [IOException] 을 던진다.
 * 같은 폴더에는 하나만 만들어 쓴다.
 */
class SnapshotStore(private val directory: File, private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {
    private val mutex = Mutex()

    /** 저장된 값. 없으면 null. */
    suspend fun read(key: String): String? = locked { file(key).takeIf(File::exists)?.readText() }

    suspend fun write(key: String, text: String) = locked {
        Files.createDirectories(directory.toPath())
        // 쓰다가 앱이 꺼져도 반쯤 쓴 파일이 남지 않게 다 쓴 뒤 바꿔 넣는다.
        val temporary = File(directory, "$key.tmp")
        temporary.writeText(text)
        Files.move(
            temporary.toPath(),
            file(key).toPath(),
            StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING,
        )
        Unit
    }

    suspend fun keys(): List<String> = locked {
        directory.listFiles().orEmpty().filter { it.extension == EXTENSION }.map { it.nameWithoutExtension }
    }

    suspend fun remove(key: String) = locked {
        Files.deleteIfExists(file(key).toPath())
        Unit
    }

    /** 저장된 값이 [condition] 에 맞으면 지운다. */
    suspend fun removeIf(key: String, condition: (String) -> Boolean) = locked {
        val file = file(key)
        if (file.exists() && condition(file.readText())) Files.delete(file.toPath())
    }

    private suspend fun <T> locked(block: () -> T): T = withContext(ioDispatcher) { mutex.withLock { block() } }

    private fun file(key: String): File {
        require(KEY.matches(key)) { "저장본 키에 쓸 수 없는 글자가 있다" }
        return File(directory, "$key.$EXTENSION")
    }

    private companion object {
        const val EXTENSION = "json"
        val KEY = Regex("[A-Za-z0-9_-]+")
    }
}
