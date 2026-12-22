package com.olivebridge.allends.feature.settings

import com.olivebridge.allends.core.domain.AppVersion
import com.olivebridge.allends.core.domain.UpdatePolicy

/** 앱 버전 줄에 보일 것. */
sealed interface VersionStatus {
    /** 새 버전이 있다. 누르면 스토어를 연다. */
    data class UpdateAvailable(val latest: String, val storeUrl: String) : VersionStatus

    data object UpToDate : VersionStatus

    /** 정책을 아직 받지 못했거나 설치된 버전을 해석하지 못했다. */
    data object Unknown : VersionStatus

    companion object {
        fun of(installed: String, policy: UpdatePolicy?): VersionStatus {
            val version = AppVersion.parse(installed)
            return when {
                policy == null || version == null -> Unknown
                version < policy.latestVersion -> UpdateAvailable(display(policy.latestVersion), policy.storeUrl)
                else -> UpToDate
            }
        }

        /** [AppVersion] 은 끝의 0 을 지우므로("1.1") 세 자리까지 채운다. */
        private fun display(version: AppVersion): String {
            val parts = version.toString().split(".")
            return (parts + List(maxOf(0, 3 - parts.size)) { "0" }).joinToString(".")
        }
    }
}
