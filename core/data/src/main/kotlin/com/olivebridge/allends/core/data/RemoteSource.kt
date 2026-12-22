package com.olivebridge.allends.core.data

import com.olivebridge.allends.core.diagnostics.DiagnosticFailure
import com.olivebridge.allends.core.diagnostics.DiagnosticReporter
import com.olivebridge.allends.core.domain.FetchError
import com.olivebridge.allends.core.domain.Outcome
import com.olivebridge.allends.core.network.ApiResponse
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException
import kotlinx.serialization.KSerializer

/** 서버 응답 한 종류를 받아 저장하고 도메인으로 바꾼다. 읽기 저장소들이 함께 쓴다. */
internal class RemoteSource<Dto, T : Any>(
    private val operation: String,
    private val serializer: KSerializer<Dto>,
    private val snapshots: Snapshots,
    private val reporter: DiagnosticReporter,
    /** 정상 흐름에서 올 수 있는 서버 오류 코드. 보고하지 않는다. */
    private val expectedErrors: Map<String, FetchError> = emptyMap(),
    private val toDomain: (Dto) -> T,
) {
    suspend fun cached(key: String?): T? {
        val dto = snapshots.read(key ?: return null, serializer) ?: return null
        val value = mapOrNull { toDomain(dto) }
        if (value == null) snapshots.reportUnreadable()
        return value
    }

    /** @param key 저장할 이름. null 이면 저장하지 않는다. */
    suspend fun refresh(key: String?, request: suspend () -> ApiResponse<Dto>): Outcome<T, FetchError> =
        when (val response = request()) {
            is ApiResponse.Success -> {
                val value = mapOrNull { toDomain(response.body) }
                if (value == null) {
                    // 서버 로그에는 성공으로 남아 앱만 알 수 있다.
                    reporter.report(DiagnosticFailure(operation, MAPPING_ERROR))
                    Outcome.Failure(FetchError.INVALID_DATA)
                } else {
                    if (key != null) snapshots.write(key, serializer, response.body)
                    Outcome.Success(value)
                }
            }

            is ApiResponse.Rejected -> Outcome.Failure(errorFor(response))

            is ApiResponse.Failed -> {
                reporter.reportFailed(operation, response)
                Outcome.Failure(FetchError.UNAVAILABLE)
            }
        }

    private fun errorFor(response: ApiResponse.Rejected): FetchError {
        if (response.status >= 500) return FetchError.UNAVAILABLE
        return expectedErrors[response.code] ?: run {
            reporter.reportRejected(operation, response)
            FetchError.INVALID_DATA
        }
    }
}

internal const val MAPPING_ERROR = "MappingError"

/** 앱이 요청을 잘못 만들었을 때의 거절. 서버에는 정상 거절로 남는다. */
internal fun DiagnosticReporter.reportRejected(operation: String, response: ApiResponse.Rejected) = report(
    DiagnosticFailure(operation, "ServerError", "${response.status} ${response.code ?: "-"}", response.requestId),
)

/** 오프라인은 흔한 일이라 보고하지 않는다. */
internal fun DiagnosticReporter.reportFailed(operation: String, response: ApiResponse.Failed) {
    val cause = response.cause
    if (cause is IOException && (cause is UnknownHostException || cause is ConnectException)) return
    // 직렬화 예외는 비공개 하위 타입으로 던져질 수 있어 이름을 하나로 맞춘다.
    val type = if (cause is IOException) cause.javaClass.simpleName else "DecodingError"
    report(DiagnosticFailure(operation, type, requestId = response.requestId))
}
