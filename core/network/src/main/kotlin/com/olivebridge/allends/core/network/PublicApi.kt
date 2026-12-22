package com.olivebridge.allends.core.network

import java.io.IOException
import java.io.InterruptedIOException
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.coroutines.executeAsync

/**
 * 서버의 공개 API.
 *
 * HTTP 캐시는 두지 않는다. OkHttp 의 캐시는 디스크에 남는데, Joshua Project 수치는 기기에 며칠만 둘 수 있다.
 * 오프라인 대비와 오래된 것 정리는 `:core:data` 의 저장본이 맡는다.
 *
 * @param log 요청마다 한 줄. 어느 나라를 열었는지 남지 않게 주소 대신 요청 이름을 적는다.
 */
class PublicApi(
    baseUrl: String,
    private val log: (String) -> Unit,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val root = "$baseUrl/v1".toHttpUrl()
    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    suspend fun getToday(date: String): ApiResponse<TodayDto> =
        get("getToday", "today") { addQueryParameter("date", date) }

    suspend fun listCountries(): ApiResponse<CountryListDto> = get("listCountries", "countries")

    suspend fun getCountry(iso2: String, lang: String): ApiResponse<CountryDetailDto> = get("getCountry", "countries") {
        addPathSegment(iso2)
        addQueryParameter("lang", lang)
    }

    suspend fun getWorld(): ApiResponse<WorldDto> = get("getWorld", "world")

    suspend fun getConfig(platform: String, lang: String): ApiResponse<ConfigDto> = get("getConfig", "config") {
        addQueryParameter("platform", platform)
        addQueryParameter("lang", lang)
    }

    /** 두 번 접수되지 않게 실패해도 다시 보내지 않는다. */
    suspend fun createReport(report: ReportDto): ApiResponse<ReportCreatedDto> {
        val body = json.encodeToString(report).toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(root.newBuilder().addPathSegment("reports").build()).post(body)
        return send("createReport", request, serializer(), retries = 0)
    }

    private suspend inline fun <reified T> get(
        operation: String,
        path: String,
        build: HttpUrl.Builder.() -> Unit = {},
    ): ApiResponse<T> {
        val url = root.newBuilder().addPathSegment(path).apply(build).build()
        return send(operation, Request.Builder().url(url), serializer(), MAX_RETRIES)
    }

    /** 서버가 잠깐 답하지 못하면(502, 503, 연결 끊김) 간격을 두 배씩 늘리며 다시 보낸다. */
    private suspend fun <T> send(
        operation: String,
        request: Request.Builder,
        deserializer: DeserializationStrategy<T>,
        retries: Int,
    ): ApiResponse<T> {
        val requestId = UUID.randomUUID().toString()
        val identified = request.header("X-Request-ID", requestId).build()
        var attempt = 0
        while (true) {
            val response = sendOnce(operation, identified, deserializer, requestId)
            if (attempt >= retries || !response.isTransient()) return response
            delay(RETRY_DELAY * (1 shl attempt))
            attempt++
        }
    }

    private suspend fun <T> sendOnce(
        operation: String,
        request: Request,
        deserializer: DeserializationStrategy<T>,
        requestId: String,
    ): ApiResponse<T> {
        val started = TimeSource.Monotonic.markNow()
        val (response, result) = try {
            val (status, text) = client.newCall(request).executeAsync().use {
                withContext(ioDispatcher) { it.code to it.body.string() }
            }
            val response = if (status in 200..299) {
                ApiResponse.Success(json.decodeFromString(deserializer, text))
            } else {
                ApiResponse.Rejected(status, errorCode(text), requestId)
            }
            response to status.toString()
        } catch (exception: IOException) {
            ApiResponse.Failed(exception, requestId) to exception.javaClass.simpleName
        } catch (exception: SerializationException) {
            ApiResponse.Failed(exception, requestId) to exception.javaClass.simpleName
        }
        log("$operation $result ${started.elapsedNow().inWholeMilliseconds}ms rid=$requestId")
        return response
    }

    private fun errorCode(text: String): String? = try {
        json.decodeFromString<ErrorDto>(text).error.code
    } catch (_: SerializationException) {
        // 서버 앞단(Cloudflare)이 만든 HTML 등.
        null
    }

    private companion object {
        const val TIMEOUT_SECONDS = 15L
        const val CALL_TIMEOUT_SECONDS = 30L
        const val MAX_RETRIES = 2
        val RETRY_DELAY = 500.milliseconds
    }
}

private fun ApiResponse<*>.isTransient(): Boolean = when (this) {
    is ApiResponse.Success -> false

    is ApiResponse.Rejected -> status == 502 || status == 503

    // 시간 초과는 이미 오래 기다렸고, 주소를 찾지 못하면 오프라인이라 바로 알린다.
    is ApiResponse.Failed -> cause is IOException && cause !is InterruptedIOException && cause !is UnknownHostException
}
