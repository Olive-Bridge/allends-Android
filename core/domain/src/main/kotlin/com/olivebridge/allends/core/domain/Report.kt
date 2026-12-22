package com.olivebridge.allends.core.domain

enum class ReportCategory(val key: String) {
    APP_PROBLEM("app_problem"),

    /** 나라 정보가 틀렸다. 이때만 나라를 고를 수 있다. */
    WRONG_INFO("wrong_info"),
}

/** 보낼 오류 신고. 내용은 서버와 같은 규칙으로 정리해 둔다. */
class ReportDraft(val category: ReportCategory, iso2: String?, body: String) {
    /** 잘못된 정보일 때만 값이 있다. */
    val iso2: String? = iso2.takeIf { category == ReportCategory.WRONG_INFO }
    val body: String = normalize(body)

    /** 앱이 보낼 수 있는 내용인지. 서버가 더 거절할 수 있다([ReportError.INVALID]). */
    val isValid: Boolean get() = lengthOf(body) in BODY_LENGTH

    companion object {
        val BODY_LENGTH = 10..1000

        /** 입력 중인 글을 정리했을 때의 글자 수. 서버처럼 유니코드 코드 포인트로 센다. */
        fun lengthOf(input: String): Int = normalize(input).let { it.codePointCount(0, it.length) }

        // 서버는 줄바꿈 말고는 제어 문자를 거절한다. 붙여 넣은 글의 보이지 않는 글자라 지운다.
        private fun normalize(text: String): String = text
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\t', ' ')
            .filter { it == '\n' || !it.isISOControl() }
            .trim()
    }
}

/** 신고에 함께 보내는 기기 정보. 서버가 받는 형식으로 맞춰 둔다. */
data class ReportDevice(val appVersion: String, val osVersion: String, val deviceModel: String) {
    companion object {
        /**
         * @param osRelease `Build.VERSION.RELEASE`. 미리보기 버전은 숫자가 아니라서 [sdkInt] 를 대신 보낸다.
         * @param model `Build.MODEL`. 제조사가 정한 이름이라 서버가 받지 않는 글자가 들어 있을 수 있다.
         */
        fun of(appVersion: String, osRelease: String, sdkInt: Int, model: String) = ReportDevice(
            appVersion = appVersion,
            osVersion = osRelease.takeIf { Regex("[0-9.]{1,20}").matches(it) } ?: sdkInt.toString(),
            deviceModel = model
                .replace(Regex("[^A-Za-z0-9 ,._()+/-]"), "")
                .trimStart { it !in 'A'..'Z' && it !in 'a'..'z' && it !in '0'..'9' }
                .take(40)
                .trimEnd()
                .ifEmpty { "unknown" },
        )
    }
}

enum class ReportError {
    /** 서버가 내용을 받지 않았다. */
    INVALID,

    /** 보낸 횟수가 많다. */
    RATE_LIMITED,
    NETWORK,

    /** 서버 오류이거나 예상 밖의 응답. */
    SERVER,
}
