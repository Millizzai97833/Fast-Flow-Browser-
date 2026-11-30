package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.BrowserSettings
import com.example.data.model.BrowserTab
import com.example.data.model.DESKTOP_USER_AGENT
import com.example.data.model.HOME_URL
import com.example.network.AdBlockFilterEngine
import com.example.network.FilterDecision
import com.example.ui.BrowserViewModel
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserWebView(
    tab: BrowserTab,
    settings: BrowserSettings,
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    LaunchedEffect(
        tab.id,
        settings.desktopMode,
        settings.javascriptEnabled,
        settings.blockThirdPartyCookies
    ) {
        viewModel.getActiveWebView()?.let { wv ->
            applyWebSettings(wv, tab.isIncognito, settings)
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            viewModel.getOrRegisterWebView(tab.id) {
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    applyWebSettings(this, tab.isIncognito, settings)

                    setDownloadListener { url, _, contentDisposition, mimetype, _ ->
                        viewModel.downloadManager.enqueueDownload(
                            url = url,
                            contentDisposition = contentDisposition,
                            mimeType = mimetype,
                            requestedThreads = settings.downloadThreads
                        )
                        viewModel.showMessage("Downloading with ${settings.downloadThreads} threads...")
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            viewModel.updateTab(tab.id) {
                                it.copy(
                                    progress = newProgress,
                                    isLoading = newProgress in 1..99
                                )
                            }
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) {
                                viewModel.updateTab(tab.id) { it.copy(title = title) }
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val reqUrl = request?.url?.toString() ?: return null
                            if (request.isForMainFrame) return null
                            val currentSettings = viewModel.settings.value
                            val pageHost = viewModel.tabs.value
                                .find { it.id == tab.id }
                                ?.url
                                ?.let { runCatching { Uri.parse(it).host?.lowercase() }.getOrNull() }

                            val decision = AdBlockFilterEngine.evaluate(
                                url = reqUrl,
                                pageHost = pageHost,
                                adBlockEnabled = currentSettings.adBlockEnabled,
                                trackerBlockEnabled = currentSettings.trackerBlockEnabled
                            )
                            if (decision != FilterDecision.ALLOWED) {
                                viewModel.onResourceEvaluated(tab.id, decision)
                                return WebResourceResponse(
                                    "text/plain",
                                    "utf-8",
                                    ByteArrayInputStream(ByteArray(0))
                                )
                            }
                            return null
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val reqUri = request?.url ?: return false
                            val scheme = reqUri.scheme?.lowercase() ?: ""
                            if (scheme == "http" || scheme == "https") {
                                val target = if (viewModel.settings.value.httpsOnly && scheme == "http") {
                                    "https://" + reqUri.toString().removePrefix("http://")
                                } else {
                                    reqUri.toString()
                                }
                                if (target != reqUri.toString()) {
                                    view?.loadUrl(target)
                                    return true
                                }
                                return false
                            }
                            // Handle external schemes (mailto, tel, etc.) safely
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, reqUri).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                            return true
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            val u = url ?: return
                            viewModel.updateTab(tab.id) {
                                it.copy(
                                    url = u,
                                    isLoading = true,
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            val u = url ?: return
                            val pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: u
                            viewModel.updateTab(tab.id) {
                                it.copy(
                                    url = u,
                                    title = pageTitle,
                                    isLoading = false,
                                    progress = 100,
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )
                            }
                            viewModel.onPageCommitted(tab.id, pageTitle, u)
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            if (request?.isForMainFrame != true) return
                            val failedUrl = request.url?.toString() ?: return
                            val code = error?.errorCode ?: 0
                            // Automatic DNS Switching without VPN when ISP/system DNS fails
                            if ((code == ERROR_HOST_LOOKUP || code == ERROR_CONNECT || code == ERROR_TIMEOUT) &&
                                viewModel.settings.value.autoDnsSwitchEnabled
                            ) {
                                scope.launch {
                                    val recovered = viewModel.attemptAutomaticDnsBypass(tab.id, failedUrl)
                                    if (recovered != null) {
                                        view?.loadDataWithBaseURL(
                                            recovered.first,
                                            recovered.second,
                                            "text/html",
                                            "UTF-8",
                                            recovered.first
                                        )
                                        viewModel.showMessage("Auto-switched to DoH to bypass DNS block")
                                    }
                                }
                            }
                        }
                    }

                    if (tab.url != HOME_URL) {
                        val headers = if (settings.doNotTrack) mapOf("DNT" to "1") else emptyMap()
                        loadUrl(tab.url, headers)
                    }
                }
            }
        },
        update = { webView ->
            applyWebSettings(webView, tab.isIncognito, settings)
            if (tab.url != HOME_URL && webView.url != tab.url && !tab.isLoading) {
                val headers = if (settings.doNotTrack) mapOf("DNT" to "1") else emptyMap()
                webView.loadUrl(tab.url, headers)
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun applyWebSettings(
    webView: WebView,
    isIncognito: Boolean,
    settings: BrowserSettings
) {
    val ws = webView.settings
    ws.javaScriptEnabled = settings.javascriptEnabled
    ws.domStorageEnabled = !isIncognito
    ws.databaseEnabled = !isIncognito
    ws.useWideViewPort = true
    ws.loadWithOverviewMode = settings.desktopMode
    ws.builtInZoomControls = true
    ws.displayZoomControls = false
    ws.setSupportZoom(true)
    ws.mixedContentMode = if (settings.httpsOnly) {
        WebSettings.MIXED_CONTENT_NEVER_ALLOW
    } else {
        WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    }
    ws.cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
    ws.userAgentString = if (settings.desktopMode) DESKTOP_USER_AGENT else null

    val cookieManager = CookieManager.getInstance()
    cookieManager.setAcceptCookie(!isIncognito)
    cookieManager.setAcceptThirdPartyCookies(webView, !isIncognito && !settings.blockThirdPartyCookies)
}
