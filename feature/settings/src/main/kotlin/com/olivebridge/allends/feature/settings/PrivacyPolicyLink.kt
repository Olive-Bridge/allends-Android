package com.olivebridge.allends.feature.settings

import com.olivebridge.allends.core.domain.AppLanguage
import java.net.URI
import java.net.URISyntaxException

internal enum class LinkTarget {
    /** 처리방침 화면 안에서 연다. */
    INSIDE,

    /** 브라우저나 메일 앱에 넘긴다. */
    OUTSIDE,

    /** 열지 않는다. */
    BLOCKED,
}

internal object PrivacyPolicyLink {
    private const val HOST = "olivebridge.net"
    private val ExternalSchemes = setOf("https", "http", "mailto")

    fun url(language: AppLanguage) = "https://$HOST/allends/privacy?lang=${language.tag}"

    /** 언어 바꾸기와 지원 페이지처럼 같은 사이트의 https 주소만 안에서 연다. */
    fun target(url: String): LinkTarget {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return LinkTarget.BLOCKED
        }
        val scheme = uri.scheme?.lowercase()
        return when {
            scheme == "https" && uri.host.equals(HOST, ignoreCase = true) -> LinkTarget.INSIDE
            scheme in ExternalSchemes -> LinkTarget.OUTSIDE
            else -> LinkTarget.BLOCKED
        }
    }
}
