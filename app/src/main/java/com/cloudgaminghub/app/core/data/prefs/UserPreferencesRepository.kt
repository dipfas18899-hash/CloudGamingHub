package com.cloudgaminghub.app.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.GuideButtonMode
import com.cloudgaminghub.app.core.data.model.PerformanceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cgh_prefs")

data class UserPrefs(
    val activeControllerProfileId: String = "default_xbox",
    val displayOverlayInGame: Boolean = true,
    val controllerCustomRemapEnabled: Boolean = false,
    val doNotDisturbInGame: Boolean = true,
    val performanceMode: PerformanceMode = PerformanceMode.HIGH_PERFORMANCE,
    val guideButtonModeGlobal: GuideButtonMode = GuideButtonMode.PLATFORM_FIRST,
    val guideButtonModePerProvider: Map<CloudProvider, GuideButtonMode> = mapOf(
        CloudProvider.XBOX_CLOUD to GuideButtonMode.PLATFORM_FIRST,
    ),
    val verifiedSignedInProviders: Set<String> = emptySet(),
    val steamGridDbApiKey: String = "",
    val igdbClientId: String = "",
    val igdbAccessToken: String = "",
    val lastCatalogSyncMs: Long = 0L,
    val dismissedUpdateTag: String = "",
    val brightnessOverride: Float = 0.65f,
    val wirelessPromptShown: Boolean = false,
) {
    fun effectiveGuideMode(provider: CloudProvider?): GuideButtonMode =
        provider?.let { guideButtonModePerProvider[it] } ?: guideButtonModeGlobal
}

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val DISPLAY_OVERLAY = booleanPreferencesKey("display_overlay_in_game")
        val CUSTOM_REMAP = booleanPreferencesKey("controller_custom_remap")
        val DND_IN_GAME = booleanPreferencesKey("dnd_in_game")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val GUIDE_MODE_GLOBAL = stringPreferencesKey("guide_button_mode_global")
        val GUIDE_MODE_XBOX = stringPreferencesKey("guide_button_mode_xbox")
        val GUIDE_MODE_GFN = stringPreferencesKey("guide_button_mode_gfn")
        val GUIDE_MODE_JIO = stringPreferencesKey("guide_button_mode_jio")
        val GUIDE_MODE_ONEPLAY = stringPreferencesKey("guide_button_mode_oneplay")
        val SIGNED_IN_PROVIDERS = stringSetPreferencesKey("verified_signed_in_providers")
        val STEAMGRIDDB_KEY = stringPreferencesKey("steamgriddb_api_key")
        val IGDB_CLIENT_ID = stringPreferencesKey("igdb_client_id")
        val IGDB_ACCESS_TOKEN = stringPreferencesKey("igdb_access_token")
        val LAST_CATALOG_SYNC = longPreferencesKey("last_catalog_sync_ms")
        val DISMISSED_UPDATE_TAG = stringPreferencesKey("dismissed_update_tag")
        val BRIGHTNESS_OVERRIDE = floatPreferencesKey("brightness_override")
        val WIRELESS_PROMPT_SHOWN = booleanPreferencesKey("wireless_prompt_shown")
    }

    val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        val perProvider = buildMap {
            p[Keys.GUIDE_MODE_XBOX]?.let { parseGuideMode(it) }?.let { put(CloudProvider.XBOX_CLOUD, it) }
            p[Keys.GUIDE_MODE_GFN]?.let { parseGuideMode(it) }?.let { put(CloudProvider.GEFORCE_NOW, it) }
            p[Keys.GUIDE_MODE_JIO]?.let { parseGuideMode(it) }?.let { put(CloudProvider.JIOGAMES, it) }
            p[Keys.GUIDE_MODE_ONEPLAY]?.let { parseGuideMode(it) }?.let { put(CloudProvider.ONEPLAY, it) }
        }
        UserPrefs(
            activeControllerProfileId = p[Keys.ACTIVE_PROFILE_ID] ?: "default_xbox",
            displayOverlayInGame = p[Keys.DISPLAY_OVERLAY] ?: true,
            controllerCustomRemapEnabled = p[Keys.CUSTOM_REMAP] ?: false,
            doNotDisturbInGame = p[Keys.DND_IN_GAME] ?: true,
            performanceMode = p[Keys.PERFORMANCE_MODE]?.let { name ->
                PerformanceMode.entries.firstOrNull { it.name == name }
            } ?: PerformanceMode.HIGH_PERFORMANCE,
            guideButtonModeGlobal = p[Keys.GUIDE_MODE_GLOBAL]?.let(::parseGuideMode)
                ?: GuideButtonMode.PLATFORM_FIRST,
            guideButtonModePerProvider = perProvider,
            verifiedSignedInProviders = p[Keys.SIGNED_IN_PROVIDERS] ?: emptySet(),
            steamGridDbApiKey = p[Keys.STEAMGRIDDB_KEY] ?: "",
            igdbClientId = p[Keys.IGDB_CLIENT_ID] ?: "",
            igdbAccessToken = p[Keys.IGDB_ACCESS_TOKEN] ?: "",
            lastCatalogSyncMs = p[Keys.LAST_CATALOG_SYNC] ?: 0L,
            dismissedUpdateTag = p[Keys.DISMISSED_UPDATE_TAG] ?: "",
            brightnessOverride = p[Keys.BRIGHTNESS_OVERRIDE] ?: 0.65f,
            wirelessPromptShown = p[Keys.WIRELESS_PROMPT_SHOWN] ?: false,
        )
    }

    private fun parseGuideMode(name: String): GuideButtonMode =
        GuideButtonMode.entries.firstOrNull { it.name == name } ?: GuideButtonMode.PLATFORM_FIRST

    suspend fun setActiveProfileId(id: String) = edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    suspend fun setDisplayOverlayInGame(enabled: Boolean) = edit { it[Keys.DISPLAY_OVERLAY] = enabled }
    suspend fun setCustomRemapEnabled(enabled: Boolean) = edit { it[Keys.CUSTOM_REMAP] = enabled }
    suspend fun setDoNotDisturbInGame(enabled: Boolean) = edit { it[Keys.DND_IN_GAME] = enabled }
    suspend fun setPerformanceMode(mode: PerformanceMode) = edit { it[Keys.PERFORMANCE_MODE] = mode.name }
    suspend fun setGlobalGuideButtonMode(mode: GuideButtonMode) = edit { it[Keys.GUIDE_MODE_GLOBAL] = mode.name }
    suspend fun setProviderGuideButtonMode(provider: CloudProvider, mode: GuideButtonMode) = edit {
        val key = when (provider) {
            CloudProvider.XBOX_CLOUD -> Keys.GUIDE_MODE_XBOX
            CloudProvider.GEFORCE_NOW -> Keys.GUIDE_MODE_GFN
            CloudProvider.JIOGAMES -> Keys.GUIDE_MODE_JIO
            CloudProvider.ONEPLAY -> Keys.GUIDE_MODE_ONEPLAY
        }
        it[key] = mode.name
    }

    suspend fun markProviderSignedIn(provider: CloudProvider, signedIn: Boolean) = edit { prefs ->
        val set = (prefs[Keys.SIGNED_IN_PROVIDERS] ?: emptySet()).toMutableSet()
        if (signedIn) set.add(provider.name) else set.remove(provider.name)
        prefs[Keys.SIGNED_IN_PROVIDERS] = set
    }

    suspend fun setSteamGridDbApiKey(key: String) = edit { it[Keys.STEAMGRIDDB_KEY] = key.trim() }
    suspend fun setIgdbCredentials(clientId: String, token: String) = edit {
        it[Keys.IGDB_CLIENT_ID] = clientId.trim()
        it[Keys.IGDB_ACCESS_TOKEN] = token.trim()
    }
    suspend fun setLastCatalogSyncMs(timestampMs: Long) = edit { it[Keys.LAST_CATALOG_SYNC] = timestampMs }
    suspend fun setDismissedUpdateTag(tag: String) = edit { it[Keys.DISMISSED_UPDATE_TAG] = tag }
    suspend fun setBrightnessOverride(value: Float) = edit { it[Keys.BRIGHTNESS_OVERRIDE] = value.coerceIn(0.05f, 1f) }
    suspend fun setWirelessPromptShown(shown: Boolean) = edit { it[Keys.WIRELESS_PROMPT_SHOWN] = shown }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
