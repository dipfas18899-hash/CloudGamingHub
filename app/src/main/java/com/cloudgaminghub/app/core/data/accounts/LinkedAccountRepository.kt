package com.cloudgaminghub.app.core.data.accounts

import android.webkit.CookieManager
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.LinkedAccountStatus
import com.cloudgaminghub.app.core.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.flow.first

/**
 * Multi-domain CookieManager + WebView JS session detector persisted in DataStore.
 * Replaces Chrome Custom Tabs OAuth (which did not share cookies with WebView).
 */
class LinkedAccountRepository(
    private val prefsRepo: UserPreferencesRepository,
) {
    suspend fun inspectAccounts(): List<LinkedAccountStatus> {
        val signedInFlags = prefsRepo.prefs.first().verifiedSignedInProviders
        val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull()

        return CloudProvider.entries.map { provider ->
            var totalCookies = 0
            var hasAuthCookie = false

            for (domain in provider.authDomains) {
                val raw = runCatching { cookieManager?.getCookie(domain) }.getOrNull().orEmpty()
                if (raw.isNotBlank()) {
                    val pairs = raw.split(";").filter { it.contains("=") }
                    totalCookies += pairs.size
                    if (AUTH_COOKIE_HINTS[provider].orEmpty().any { hint -> raw.contains(hint, ignoreCase = true) } ||
                        GENERIC_AUTH_HINTS.any { hint -> raw.contains(hint, ignoreCase = true) }
                    ) {
                        hasAuthCookie = true
                    }
                }
            }

            val hasSessionFlag = provider.name in signedInFlags
            val isConnected = hasSessionFlag || hasAuthCookie || totalCookies >= 6

            LinkedAccountStatus(
                provider = provider,
                isConnected = isConnected,
                cookieCount = totalCookies,
                hasSessionFlag = hasSessionFlag,
                detail = when {
                    isConnected && hasSessionFlag -> "Active Session • $totalCookies cookies"
                    isConnected -> "Active Session ($totalCookies cookies)"
                    else -> "Not linked"
                },
            )
        }
    }

    suspend fun markSessionDetected(provider: CloudProvider, isSignedIn: Boolean) {
        prefsRepo.markProviderSignedIn(provider, isSignedIn)
        flushCookies()
    }

    suspend fun signOut(provider: CloudProvider) {
        val cookieManager = runCatching { CookieManager.getInstance() }.getOrNull()
        for (domain in provider.authDomains) {
            val raw = runCatching { cookieManager?.getCookie(domain) }.getOrNull().orEmpty()
            raw.split(";").forEach { part ->
                val name = part.substringBefore("=").trim()
                if (name.isNotEmpty()) {
                    cookieManager?.setCookie(domain, "$name=; Max-Age=0; Path=/")
                }
            }
        }
        flushCookies()
        prefsRepo.markProviderSignedIn(provider, false)
    }

    fun flushCookies() {
        runCatching { CookieManager.getInstance().flush() }
    }

    companion object {
        private val GENERIC_AUTH_HINTS = listOf(
            "access_token",
            "id_token",
            "refresh_token",
            "session",
            "auth",
            "jwt",
            "sid",
            "logged",
            "sso",
        )

        private val AUTH_COOKIE_HINTS = mapOf(
            CloudProvider.XBOX_CLOUD to listOf("MSPSoftVis", "MSPAuth", "XBXXtk", "XBL", "ESTSAUTH", "WLSSC", "MUIDB", "RPSSecAuth"),
            CloudProvider.GEFORCE_NOW to listOf("nv_token", "gfn_auth", "jarvis", "starfleet", "nv-auth", "OIDC", "idp_session", "NVUID"),
            CloudProvider.JIOGAMES to listOf("jio_token", "ssoToken", "jgc", "user_id", "authToken"),
            CloudProvider.ONEPLAY to listOf("oneplay", "session_id", "token", "user", "uid"),
        )
    }
}
