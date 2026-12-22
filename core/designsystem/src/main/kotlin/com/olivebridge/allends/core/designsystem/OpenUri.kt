package com.olivebridge.allends.core.designsystem

import androidx.compose.ui.platform.UriHandler

/** 다른 앱에서 연다. 열 앱이 없으면 아무 일도 하지 않는다. */
fun UriHandler.openOrIgnore(uri: String) {
    try {
        openUri(uri)
    } catch (_: IllegalArgumentException) {
        // 브라우저나 메일 앱이 없는 기기다.
    }
}
