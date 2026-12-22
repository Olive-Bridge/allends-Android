package com.olivebridge.allends.core.network

/** 요청 하나의 결과. */
sealed interface ApiResponse<out T> {
    data class Success<T>(val body: T) : ApiResponse<T>

    /** 서버가 2xx 가 아닌 답을 줬다. */
    data class Rejected(
        val status: Int,
        /** 응답 본문의 `error.code`. 서버의 오류 형식이 아니면 null. */
        val code: String?,
        val requestId: String,
    ) : ApiResponse<Nothing>

    /** 답을 받지 못했거나 2xx 답을 읽지 못했다. */
    data class Failed(val cause: Exception, val requestId: String) : ApiResponse<Nothing>
}
