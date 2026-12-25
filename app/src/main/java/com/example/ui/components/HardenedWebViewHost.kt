package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.I2pUrlPolicy
import com.example.core.RouterConfig
import com.example.core.SecureVault
import com.example.data.SecurityPreset
import com.example.data.SitePermission
import com.example.engine.HardeningScripts
import com.example.ui.BrowserTabState
import com.example.ui.WebCommand
import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicReference

private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
private const val DESKTOP_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HardenedWebViewHost(
    tab: BrowserTabState,
    routerConfig: RouterConfig,
    globalPreset: SecurityPreset,
    sitePermission: SitePermission?,
    webCommands: SharedFlow<WebCommand>,
    modifier: Modifier = Modifier,
    onPageStarted: (String) -> Unit,
    onPageProgress: (Int) -> Unit,
    onPageFinished: (url: String, title: String, canBack: Boolean, canForward: Boolean) -> Unit,
    onHistoryUpdate: (canBack: Boolean, canForward: Boolean) -> Unit,
    onSubresourceBlocked: () -> Unit,
    onNavigationBlocked: (url: String, reason: String) -> Unit,
    onRouterOffline: () -> Unit,
    onJumpLinkDetected: (String) -> Unit,
    onDownloadRequested: (url: String, contentDisposition: String?, mimeType: String?) -> Unit,
    onReaderExtracted: (title: String, text: String) -> Unit,
    onFindResult: (activeOrdinal: Int, total: Int) -> Unit,
) {
    val context = LocalContext.current
    val effectivePreset = remember(globalPreset, sitePermission) {
        when (sitePermission?.securityPreset) {
            "STANDARD" -> SecurityPreset.STANDARD
            "SAFER" -> SecurityPreset.SAFER
            "STRICTEST" -> SecurityPreset.STRICTEST
            else -> globalPreset
        }
    }
    val allowJs = sitePermission?.allowJavaScript ?: effectivePreset.allowJs
    val allowImages = sitePermission?.allowImages ?: true
    val allowCookies = (sitePermission?.allowCookies ?: true) && !tab.isPrivate
    val blockTrackers = sitePermission?.blockTrackers ?: effectivePreset.blockTrackers
    val blockThirdParty = sitePermission?.blockThirdParty ?: effectivePreset.blockThirdParty
    val blockPopups = !(sitePermission?.allowPopups ?: false) && effectivePreset.blockPopups
    val effectiveZoom = sitePermission?.zoomPercent ?: tab.zoomPercent
    val effectiveForceDark = sitePermission?.forceDark ?: tab.isForceDark

    val currentPageHost = remember(tab.id) { AtomicReference(I2pUrlPolicy.extractHost(tab.url)) }

    val webView = remember(tab.id) {
        WebView(context).apply {
            setBackgroundColor(android.graphics.Color.BLACK)
            settings.apply {
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                setGeolocationEnabled(false)
                @Suppress("DEPRECATION")
                databaseEnabled = false
                domStorageEnabled = !tab.isPrivate
                cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                mediaPlaybackRequiresUserGesture = true
                setSupportMultipleWindows(false)
                javaScriptCanOpenWindowsAutomatically = false
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    safeBrowsingEnabled = false
                }
                @Suppress("DEPRECATION")
                saveFormData = false
                textZoom = effectiveZoom
                javaScriptEnabled = allowJs
                loadsImagesAutomatically = allowImages
                blockNetworkImage = !allowImages
                userAgentString = if (tab.isDesktopMode) DESKTOP_UA else MOBILE_UA
            }
            runCatching {
                CookieManager.getInstance().setAcceptCookie(allowCookies)
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
            }

            setFindListener { activeOrdinal, count, _ ->
                onFindResult(if (count > 0) activeOrdinal + 1 else 0, count)
            }
            setDownloadListener { url, _, contentDisposition, mimeType, _ ->
                onDownloadRequested(url, contentDisposition, mimeType)
            }
        }
    }

    // Keep dynamic WebView settings synced with tab & site shield toggles
    LaunchedEffect(allowJs, allowImages, allowCookies, effectiveZoom, tab.isDesktopMode, tab.isPrivate) {
        webView.settings.apply {
            javaScriptEnabled = allowJs
            loadsImagesAutomatically = allowImages
            blockNetworkImage = !allowImages
            textZoom = effectiveZoom
            userAgentString = if (tab.isDesktopMode) DESKTOP_UA else MOBILE_UA
            domStorageEnabled = !tab.isPrivate
            cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        }
        runCatching {
            CookieManager.getInstance().setAcceptCookie(allowCookies)
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
        }
    }

    LaunchedEffect(webView, routerConfig, blockTrackers, blockThirdParty, blockPopups, effectiveForceDark) {
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                onPageProgress(newProgress)
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?,
            ): WebResourceResponse? {
                val reqUrl = request?.url?.toString() ?: return blockedResponse()
                val decision = I2pUrlPolicy.evaluate(reqUrl, routerConfig.consolePolicy())
                if (!decision.isAllowed) {
                    onSubresourceBlocked()
                    return blockedResponse()
                }
                if (blockTrackers && I2pUrlPolicy.isLikelyTrackerOrExternalCdn(reqUrl)) {
                    onSubresourceBlocked()
                    return blockedResponse()
                }
                val pageHost = currentPageHost.get().orEmpty()
                if (blockThirdParty && !request.isForMainFrame && pageHost.isNotEmpty()) {
                    val reqHost = decision.host
                    if (I2pUrlPolicy.isThirdPartySubresource(pageHost, reqHost)) {
                        onSubresourceBlocked()
                        return blockedResponse()
                    }
                }
                return null
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                val nextUrl = request?.url?.toString().orEmpty()
                val decision = I2pUrlPolicy.evaluate(nextUrl, routerConfig.consolePolicy())
                if (!decision.isAllowed) {
                    onNavigationBlocked(nextUrl, decision.reason)
                    return true
                }
                if (decision.jumpLinkParam != null) {
                    onJumpLinkDetected(decision.normalizedUrl)
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val safeUrl = url.orEmpty()
                if (safeUrl.startsWith("http")) {
                    currentPageHost.set(I2pUrlPolicy.extractHost(safeUrl))
                    onPageStarted(safeUrl)
                    val shieldJs = HardeningScripts.antiFingerprintScript(
                        sessionNoiseSeed = SecureVault.sessionNoiseSeed(),
                        blockPopups = blockPopups,
                    )
                    view?.evaluateJavascript(shieldJs, null)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val safeUrl = url.orEmpty()
                if (safeUrl.startsWith("http")) {
                    if (effectiveForceDark) {
                        view?.evaluateJavascript(HardeningScripts.forceDarkCssScript(true), null)
                    }
                    onPageFinished(
                        safeUrl,
                        view?.title.orEmpty(),
                        view?.canGoBack() ?: false,
                        view?.canGoForward() ?: false,
                    )
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?,
            ) {
                if (request?.isForMainFrame == true) {
                    val code = error?.errorCode ?: 0
                    // Fail closed immediately on proxy/connection failures
                    if (code == ERROR_CONNECT || code == ERROR_PROXY_AUTHENTICATION ||
                        code == ERROR_HOST_LOOKUP || code == ERROR_TIMEOUT ||
                        code == ERROR_IO || code == ERROR_UNKNOWN
                    ) {
                        onRouterOffline()
                    }
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?,
            ): Boolean {
                onRouterOffline()
                return true
            }
        }
    }

    LaunchedEffect(tab.id, webCommands) {
        webCommands.collect { cmd ->
            when (cmd) {
                is WebCommand.Load -> if (cmd.tabId == tab.id) {
                    val d = I2pUrlPolicy.evaluate(cmd.url, routerConfig.consolePolicy())
                    if (d.isAllowed && cmd.url.startsWith("http")) {
                        webView.loadUrl(
                            d.normalizedUrl,
                            mapOf(
                                "Accept-Language" to "en-US,en;q=0.5",
                                "DNT" to "1",
                                "Sec-GPC" to "1",
                            ),
                        )
                    }
                }
                is WebCommand.Back -> if (cmd.tabId == tab.id && webView.canGoBack()) {
                    webView.goBack()
                    onHistoryUpdate(webView.canGoBack(), webView.canGoForward())
                }
                is WebCommand.Forward -> if (cmd.tabId == tab.id && webView.canGoForward()) {
                    webView.goForward()
                    onHistoryUpdate(webView.canGoBack(), webView.canGoForward())
                }
                is WebCommand.Reload -> if (cmd.tabId == tab.id) webView.reload()
                is WebCommand.Stop -> if (cmd.tabId == tab.id) webView.stopLoading()
                is WebCommand.Find -> if (cmd.tabId == tab.id) webView.findAllAsync(cmd.query)
                is WebCommand.FindStep -> if (cmd.tabId == tab.id) webView.findNext(cmd.forward)
                is WebCommand.ClearFind -> if (cmd.tabId == tab.id) webView.clearMatches()
                is WebCommand.ApplyForceDark -> if (cmd.tabId == tab.id) {
                    webView.evaluateJavascript(HardeningScripts.forceDarkCssScript(cmd.enabled), null)
                }
                is WebCommand.ExtractReader -> if (cmd.tabId == tab.id) {
                    webView.evaluateJavascript(HardeningScripts.READER_EXTRACT_SCRIPT) { rawJson ->
                        val parsed = runCatching {
                            val unquoted = JSONObject("{\"v\":$rawJson}").getString("v")
                            JSONObject(unquoted)
                        }.getOrNull()
                        val title = parsed?.optString("title").orEmpty().ifBlank { tab.title }
                        val text = parsed?.optString("text").orEmpty()
                        onReaderExtracted(title, text)
                    }
                }
                is WebCommand.WipeAllWebViews -> {
                    webView.stopLoading()
                    webView.clearCache(true)
                    webView.clearFormData()
                    webView.clearHistory()
                    webView.loadUrl("about:blank")
                }
            }
        }
    }

    LaunchedEffect(tab.url) {
        if (tab.url.startsWith("http") && webView.url != tab.url) {
            val d = I2pUrlPolicy.evaluate(tab.url, routerConfig.consolePolicy())
            if (d.isAllowed) {
                currentPageHost.set(d.host)
                webView.loadUrl(
                    d.normalizedUrl,
                    mapOf("Accept-Language" to "en-US,en;q=0.5", "DNT" to "1", "Sec-GPC" to "1"),
                )
            }
        }
    }

    DisposableEffect(tab.id) {
        onDispose {
            if (tab.isPrivate) {
                webView.clearCache(true)
                webView.clearHistory()
                webView.clearFormData()
            }
            webView.destroy()
        }
    }

    AndroidView(
        factory = { webView },
        modifier = modifier,
    )
}

private fun blockedResponse(): WebResourceResponse = WebResourceResponse(
    "text/plain",
    "utf-8",
    403,
    "Blocked by i2p Browser fail-closed isolation",
    mapOf("X-I2P-Isolation" to "blocked"),
    ByteArrayInputStream(ByteArray(0)),
)
