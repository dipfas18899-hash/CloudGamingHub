package com.cloudgaminghub.app.core.data.accounts

import android.content.Context
import android.net.Uri
import android.webkit.CookieManager
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.LinkedAccountStatus

/**
 * Inspects real persisted WebView cookies per cloud provider domain and opens Chrome Custom Tabs
 * fallback for Google OAuth sign-in flows to avoid disallowed_useragent errors.
 */
class CookieAccountMonitor(private val context: Context) {

    fun inspectAccounts(): List<LinkedAccountStatus> {
        val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull()
        return CloudProvider.entries
            .filter { it.isCloud }
            .map { provider ->
                val cookieCount = provider.authDomains.sumOf { domain ->
                    val raw = runCatching { cookieManager?.getCookie(domain) }.getOrNull().orEmpty()
                    if (raw.isBlank()) 0 else raw.split(";").count { it.contains("=") }
                }
                val hasAuthCookie = provider.authDomains.any { domain ->
                    val raw = runCatching { cookieManager?.getCookie(domain) }.getOrNull().orEmpty()
                    AUTH_COOKIE_HINTS.any { hint -> raw.contains(hint, ignoreCase = true) }
                }
                val connected = hasAuthCookie || cookieCount >= 3
                LinkedAccountStatus(
                    provider = provider,
                    isConnected = connected,
                    cookieCount = cookieCount,
                    detail = if (connected) {
                        "Session persisted ($cookieCount cookies)"
                    } else {
                        "Sign in once to link account"
                    },
                )
            }
    }

    fun openOAuthCustomTab(url: String) {
        val params = CustomTabColorSchemeParams.Builder()
            .setToolbarColor(0xFF12141C.toInt())
            .setNavigationBarColor(0xFF0A0B0F.toInt())
            .build()
        val intent = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
            .setDefaultColorSchemeParams(params)
            .build()
        runCatching { intent.launchUrl(context, Uri.parse(url)) }
    }

    fun flushCookies() {
        runCatching { CookieManager.getInstance().flush() }
    }

    companion object {
        private val AUTH_COOKIE_HINTS = listOf(
            "MSPSoftVis",
            "MSPAuth",
            "XBXXtk",
            "XBL",
            "nv_token",
            "session",
            "auth",
            "access_token",
            "id_token",
            "jwt",
            "sid",
            "logged",
            "token",
        )
    }
}
