package com.cloudgaminghub.app.feature.streaming

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.cloudgaminghub.app.core.data.model.CloudProvider

class WebRtcJsBridge(
    private val onStatsReceived: (ParsedWebRtcStats) -> Unit,
    private val onRumbleReceived: (strong: Float, weak: Float, durationMs: Int) -> Unit,
    private val onAuthDetected: (CloudProvider, Boolean) -> Unit,
) {
    @JavascriptInterface
    fun onWebRtcStats(statsJson: String) {
        WebRtcStatsParser.parse(statsJson)?.let(onStatsReceived)
    }

    @JavascriptInterface
    fun onGamepadRumble(strong: Double, weak: Double, durationMs: Int) {
        onRumbleReceived(
            strong.toFloat().coerceIn(0f, 1f),
            weak.toFloat().coerceIn(0f, 1f),
            durationMs.coerceIn(0, 5000),
        )
    }

    @JavascriptInterface
    fun onAuthStateDetected(providerId: String, isSignedIn: Boolean) {
        CloudProvider.fromId(providerId)?.let { onAuthDetected(it, isSignedIn) }
    }
}

/**
 * Hardware-accelerated full-screen WebRTC streaming engine with persistent cookies,
 * JS auth observer, Desktop Chrome UA spoofing, and synthetic Guide button pulse injection.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CloudStreamWebView(
    url: String,
    provider: CloudProvider,
    isStoreOrLoginMode: Boolean,
    guidePulseCounter: Int,
    onStatsReceived: (ParsedWebRtcStats) -> Unit,
    onRumbleReceived: (strong: Float, weak: Float, durationMs: Int) -> Unit,
    onAuthStateDetected: (CloudProvider, Boolean) -> Unit,
    onLoadingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val webViewHolder = remember { arrayOfNulls<WebView>(1) }

    LaunchedEffect(guidePulseCounter) {
        if (guidePulseCounter > 0) {
            webViewHolder[0]?.evaluateJavascript(StreamingScripts.TRIGGER_GUIDE_PULSE_JS, null)
            webViewHolder[0]?.requestFocus()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { CookieManager.getInstance().flush() }
            webViewHolder[0]?.let { wv ->
                wv.onPause()
                wv.removeJavascriptInterface("CghBridge")
                wv.destroy()
            }
            webViewHolder[0] = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx: Context ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(AndroidColor.parseColor("#0A0B0F"))
                isFocusable = true
                isFocusableInTouchMode = true
                setLayerType(WebView.LAYER_TYPE_HARDWARE, null)

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    databaseEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    javaScriptCanOpenWindowsAutomatically = true
                    setSupportMultipleWindows(false)
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    userAgentString = StreamingScripts.DESKTOP_CHROME_UA
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    allowFileAccess = false
                    allowContentAccess = false
                }

                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)
                cookieManager.setAcceptThirdPartyCookies(this, true)

                addJavascriptInterface(
                    WebRtcJsBridge(onStatsReceived, onRumbleReceived, onAuthStateDetected),
                    "CghBridge",
                )

                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest) {
                        val origin = request.origin?.host.orEmpty()
                        val allowed = TRUSTED_CLOUD_HOSTS.any { origin.endsWith(it, ignoreCase = true) }
                        if (allowed) {
                            val granted = request.resources.filter { res ->
                                res == PermissionRequest.RESOURCE_AUDIO_CAPTURE ||
                                    res == PermissionRequest.RESOURCE_VIDEO_CAPTURE ||
                                    res == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID
                            }.toTypedArray()
                            if (granted.isNotEmpty()) request.grant(granted) else request.deny()
                        } else {
                            request.deny()
                        }
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        runCatching { CookieManager.getInstance().flush() }
                        val scheme = request?.url?.scheme.orEmpty()
                        return scheme != "https" && scheme != "http"
                    }

                    override fun onPageStarted(
                        view: WebView?,
                        url: String?,
                        favicon: android.graphics.Bitmap?,
                    ) {
                        onLoadingChanged(true)
                        view?.evaluateJavascript(StreamingScripts.TELEMETRY_AND_RUMBLE_BRIDGE_JS, null)
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        onLoadingChanged(false)
                        view?.evaluateJavascript(StreamingScripts.TELEMETRY_AND_RUMBLE_BRIDGE_JS, null)
                        val chromeJs = StreamingScripts.chromeHidingJs(provider, hideChrome = !isStoreOrLoginMode)
                        if (chromeJs.isNotBlank()) view?.evaluateJavascript(chromeJs, null)
                        runCatching { CookieManager.getInstance().flush() }
                        view?.requestFocus()
                    }
                }

                webViewHolder[0] = this
                loadUrl(url)
            }
        },
        update = { wv ->
            if (wv.url != url && wv.originalUrl != url) {
                wv.loadUrl(url)
            }
        },
    )
}

private val TRUSTED_CLOUD_HOSTS = listOf(
    "xbox.com",
    "microsoft.com",
    "live.com",
    "microsoftonline.com",
    "geforcenow.com",
    "nvidia.com",
    "oneplay.in",
    "jiogames.com",
    "jio.com",
)
