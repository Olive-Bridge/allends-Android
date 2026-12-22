package com.olivebridge.allends.core.persistence

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.DateTimeException
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json

/**
 * [value] 를 JSON 파일 하나에 두는 저장소. 같은 [file] 에는 하나만 만들어 쓴다.
 *
 * @param onCorruption 파일을 해석하지 못할 때 대신 쓸 값. null 이면 읽기와 쓰기가 모두 [CorruptionException] 을
 *   던지고 파일은 그대로 남는다.
 */
fun <T> jsonDataStore(
    file: File,
    scope: CoroutineScope,
    serializer: KSerializer<T>,
    default: T,
    onCorruption: ((CorruptionException) -> T)?,
): DataStore<T> = DataStoreFactory.create(
    serializer = JsonSerializer(serializer, default),
    corruptionHandler = onCorruption?.let { ReplaceFileCorruptionHandler(it) },
    scope = scope,
    produceFile = { file },
)

private class JsonSerializer<T>(private val serializer: KSerializer<T>, override val defaultValue: T) : Serializer<T> {
    override suspend fun readFrom(input: InputStream): T = try {
        json.decodeFromString(serializer, input.readBytes().decodeToString())
    } catch (_: IllegalArgumentException) {
        // 원래 예외의 메시지에는 저장된 내용이 들어 있어 넘기지 않는다.
        throw CorruptionException("저장된 값을 해석할 수 없다")
    } catch (_: DateTimeException) {
        throw CorruptionException("저장된 날짜를 해석할 수 없다")
    }

    override suspend fun writeTo(t: T, output: OutputStream) =
        output.write(json.encodeToString(serializer, t).encodeToByteArray())

    private companion object {
        val json = Json { ignoreUnknownKeys = true }
    }
}

/** 날짜를 `yyyy-MM-dd` 로 저장한다. */
object LocalDateSerializer : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}
