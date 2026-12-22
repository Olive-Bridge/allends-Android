package com.olivebridge.allends.core.domain

import java.time.Instant

/** 서버가 내려 주는 앱 설정. */
data class AppConfig(
    /** 정책이 없으면 null(업데이트 요구 없음). */
    val update: UpdatePolicy?,
    /** 서버가 준 공지 전체. 보일 것만 고르려면 [ConfigRepository.visibleNotices]. */
    val notices: List<Notice>,
)

data class UpdatePolicy(val minimumVersion: AppVersion, val latestVersion: AppVersion, val storeUrl: String) {
    fun requirementFor(current: AppVersion): UpdateRequirement = when {
        current < minimumVersion -> UpdateRequirement.REQUIRED
        current < latestVersion -> UpdateRequirement.RECOMMENDED
        else -> UpdateRequirement.NONE
    }
}

enum class UpdateRequirement {
    NONE,

    /** 닫을 수 있는 안내를 보인다. */
    RECOMMENDED,

    /** 업데이트 전에는 앱을 쓸 수 없다. */
    REQUIRED,
}

data class Notice(
    val id: Int,
    val title: String,
    val body: String,
    /** 자세히 보기 링크. */
    val url: String?,
    /** false 면 기간이 끝날 때까지 앱을 막는다. */
    val isDismissible: Boolean,
    val startsAt: Instant,
    /** 끝나는 시각(포함하지 않음). 없으면 계속 보인다. */
    val endsAt: Instant?,
) {
    fun isActiveAt(now: Instant): Boolean = startsAt <= now && (endsAt == null || now < endsAt)
}

/** 점으로 나눈 숫자 버전. 자리마다 숫자로 비교하고 빠진 자리는 0 이다. */
class AppVersion private constructor(private val components: List<Int>) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int {
        for (index in 0 until maxOf(components.size, other.components.size)) {
            val order = components.getOrElse(index) { 0 }.compareTo(other.components.getOrElse(index) { 0 })
            if (order != 0) return order
        }
        return 0
    }

    override fun equals(other: Any?): Boolean = other is AppVersion && components == other.components

    override fun hashCode(): Int = components.hashCode()

    override fun toString(): String = components.joinToString(".").ifEmpty { "0" }

    companion object {
        /** 숫자와 점만 받는다. 다른 형식이면 null. */
        fun parse(text: String): AppVersion? {
            val numbers = text.split(".").map { part ->
                if (part.isEmpty() || part.any { it !in '0'..'9' }) return null
                part.toIntOrNull() ?: return null
            }
            return AppVersion(numbers.dropLastWhile { it == 0 })
        }
    }
}
