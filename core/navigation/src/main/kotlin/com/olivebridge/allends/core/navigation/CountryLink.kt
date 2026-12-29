package com.olivebridge.allends.core.navigation

import com.olivebridge.allends.core.domain.AppLanguage
import java.net.URI
import java.net.URISyntaxException

// AndroidManifest.xml 의 앱 링크, iOS 앱, 웹페이지(서버 저장소의 share/)와 같아야 한다.
private const val HOST = "allends.olivebridge.net"
private val COUNTRY_PATH = Regex("/world/countries/([^/]+)/?")

/** 나라를 공유하는 웹 주소. 앱이 있으면 앱이, 없으면 웹페이지가 열린다. */
fun countryLink(iso2: String, language: AppLanguage): String =
    "https://$HOST/world/countries/${iso2.uppercase()}?lang=${language.tag}"

/** [countryLink] 형식의 주소가 가리키는 나라의 ISO2. 외부 입력이라 형식이 다르면 `null`. 앱은 앱 언어로 보이므로 `lang` 은 쓰지 않는다. */
fun linkedCountryOrNull(link: String): String? {
    val uri = try {
        // 메신저나 추적 도구가 뒤에 붙인 글자(`|`, 공백)를 URI 가 거절해 나라까지 놓치지 않게 앞부분만 읽는다.
        URI(link.substringBefore('?').substringBefore('#'))
    } catch (_: URISyntaxException) {
        return null
    }
    if (!uri.scheme.equals("https", ignoreCase = true) || !uri.host.equals(HOST, ignoreCase = true)) return null
    return COUNTRY_PATH.matchEntire(uri.rawPath)?.let { countryCodeOrNull(it.groupValues[1]) }
}
