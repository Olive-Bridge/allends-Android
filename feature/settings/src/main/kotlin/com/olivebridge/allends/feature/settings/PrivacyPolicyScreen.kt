package com.olivebridge.allends.feature.settings

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import com.olivebridge.allends.core.countryprofile.currentAppLanguage
import com.olivebridge.allends.core.designsystem.AppErrorView
import com.olivebridge.allends.core.designsystem.AppLoadingView
import com.olivebridge.allends.core.designsystem.AppOfflineView
import com.olivebridge.allends.core.designsystem.AppTopBar
import com.olivebridge.allends.core.designsystem.openOrIgnore
import kotlin.math.roundToInt

/** 개인정보 처리방침 웹 페이지. 다른 사이트와 메일 링크는 다른 앱이 연다. */
@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    val url = PrivacyPolicyLink.url(currentAppLanguage)
    val textZoom = (LocalDensity.current.fontScale * 100).roundToInt()
    val uriHandler = LocalUriHandler.current
    var page by remember { mutableStateOf(Page.LOADING) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    BackHandler(enabled = canGoBack) { webView?.goBack() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        AppTopBar(stringResource(R.string.settings_privacy), onBack)
        Box(Modifier.fillMaxSize()) {
            // 실패하면 웹 화면을 버리고, 다시 시도할 때 새로 만든다.
            if (page == Page.LOADING || page == Page.LOADED) {
                AndroidView(
                    factory = { context ->
                        val client = PolicyClient(
                            onPageChange = { page = it },
                            onHistoryChange = { canGoBack = it },
                            openOutside = uriHandler::openOrIgnore,
                        )
                        policyWebView(context, client, textZoom).also {
                            webView = it
                            it.loadUrl(url)
                        }
                    },
                    modifier = Modifier.fillMaxSize().alpha(if (page == Page.LOADED) 1f else 0f),
                    onRelease = {
                        webView = null
                        canGoBack = false
                        it.destroy()
                    },
                )
            }
            when (page) {
                Page.LOADING -> AppLoadingView()
                Page.LOADED -> Unit
                Page.OFFLINE -> AppOfflineView(onRetry = { page = Page.LOADING })
                Page.FAILED -> AppErrorView(onRetry = { page = Page.LOADING })
            }
        }
    }
}

private enum class Page { LOADING, LOADED, OFFLINE, FAILED }

// 처리방침 페이지는 언어를 스크립트로 고른다. 우리 사이트의 주소만 이 화면에서 열린다.
@SuppressLint("SetJavaScriptEnabled")
private fun policyWebView(context: Context, client: WebViewClient, zoom: Int) = WebView(context).apply {
    setBackgroundColor(Color.TRANSPARENT)
    webViewClient = client
    settings.apply {
        javaScriptEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        cacheMode = WebSettings.LOAD_NO_CACHE
        textZoom = zoom
    }
}

private class PolicyClient(
    private val onPageChange: (Page) -> Unit,
    private val onHistoryChange: (canGoBack: Boolean) -> Unit,
    private val openOutside: (String) -> Unit,
) : WebViewClient() {
    private var hasFailed = false

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        val url = request.url.toString()
        val target = PrivacyPolicyLink.target(url)
        if (target == LinkTarget.OUTSIDE) openOutside(url)
        return target != LinkTarget.INSIDE
    }

    override fun onPageFinished(view: WebView, url: String) {
        // 실패한 페이지도 끝났다고 알려 온다.
        if (!hasFailed) onPageChange(Page.LOADED)
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) =
        onHistoryChange(view.canGoBack())

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) fail(if (error.errorCode in OfflineErrors) Page.OFFLINE else Page.FAILED)
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
        if (request.isForMainFrame) fail(Page.FAILED)
    }

    /** 메모리가 모자라 웹 프로세스가 끝난 경우다. true 를 돌려주지 않으면 앱도 함께 끝난다. */
    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        fail(Page.FAILED)
        return true
    }

    private fun fail(page: Page) {
        hasFailed = true
        onPageChange(page)
    }

    private companion object {
        val OfflineErrors = setOf(ERROR_HOST_LOOKUP, ERROR_CONNECT)
    }
}
