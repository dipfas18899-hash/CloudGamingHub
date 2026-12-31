package com.cloudgaminghub.app.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
    val steamGridDbApiKey: String = "",
    val igdbClientId: String = "",
    val igdbAccessToken: String = "",
    val lastCatalogSyncMs: Long = 0L,
    val dismissedUpdateTag: String = "",
    val manualGameWhitelistCsv: String = "",
    val brightnessOverride: Float = 0.65f,
    val guideButtonFallbackHintDismissed: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val DISPLAY_OVERLAY = booleanPreferencesKey("display_overlay_in_game")
        val CUSTOM_REMAP = booleanPreferencesKey("controller_custom_remap")
        val DND_IN_GAME = booleanPreferencesKey("dnd_in_game")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val STEAMGRIDDB_KEY = stringPreferencesKey("steamgriddb_api_key")
        val IGDB_CLIENT_ID = stringPreferencesKey("igdb_client_id")
        val IGDB_ACCESS_TOKEN = stringPreferencesKey("igdb_access_token")
        val LAST_CATALOG_SYNC = longPreferencesKey("last_catalog_sync_ms")
        val DISMISSED_UPDATE_TAG = stringPreferencesKey("dismissed_update_tag")
        val MANUAL_WHITELIST = stringPreferencesKey("manual_game_whitelist")
        val BRIGHTNESS_OVERRIDE = floatPreferencesKey("brightness_override")
        val GUIDE_HINT_DISMISSED = booleanPreferencesKey("guide_hint_dismissed")
    }

    val prefs: Flow<UserPrefs> = context.dataStore.data.map { p ->
        UserPrefs(
            activeControllerProfileId = p[Keys.ACTIVE_PROFILE_ID] ?: "default_xbox",
            displayOverlayInGame = p[Keys.DISPLAY_OVERLAY] ?: true,
            controllerCustomRemapEnabled = p[Keys.CUSTOM_REMAP] ?: false,
            doNotDisturbInGame = p[Keys.DND_IN_GAME] ?: true,
            performanceMode = p[Keys.PERFORMANCE_MODE]?.let { name ->
                PerformanceMode.entries.firstOrNull { it.name == name }
            } ?: PerformanceMode.HIGH_PERFORMANCE,
            steamGridDbApiKey = p[Keys.STEAMGRIDDB_KEY] ?: "",
            igdbClientId = p[Keys.IGDB_CLIENT_ID] ?: "",
            igdbAccessToken = p[Keys.IGDB_ACCESS_TOKEN] ?: "",
            lastCatalogSyncMs = p[Keys.LAST_CATALOG_SYNC] ?: 0L,
            dismissedUpdateTag = p[Keys.DISMISSED_UPDATE_TAG] ?: "",
            manualGameWhitelistCsv = p[Keys.MANUAL_WHITELIST] ?: "",
            brightnessOverride = p[Keys.BRIGHTNESS_OVERRIDE] ?: 0.65f,
            guideButtonFallbackHintDismissed = p[Keys.GUIDE_HINT_DISMISSED] ?: false,
        )
    }

    suspend fun setActiveProfileId(id: String) = edit { it[Keys.ACTIVE_PROFILE_ID] = id }
    suspend fun setDisplayOverlayInGame(enabled: Boolean) = edit { it[Keys.DISPLAY_OVERLAY] = enabled }
    suspend fun setCustomRemapEnabled(enabled: Boolean) = edit { it[Keys.CUSTOM_REMAP] = enabled }
    suspend fun setDoNotDisturbInGame(enabled: Boolean) = edit { it[Keys.DND_IN_GAME] = enabled }
    suspend fun setPerformanceMode(mode: PerformanceMode) = edit { it[Keys.PERFORMANCE_MODE] = mode.name }
    suspend fun setSteamGridDbApiKey(key: String) = edit { it[Keys.STEAMGRIDDB_KEY] = key.trim() }
    suspend fun setIgdbCredentials(clientId: String, token: String) = edit {
        it[Keys.IGDB_CLIENT_ID] = clientId.trim()
        it[Keys.IGDB_ACCESS_TOKEN] = token.trim()
    }
    suspend fun setLastCatalogSyncMs(timestampMs: Long) = edit { it[Keys.LAST_CATALOG_SYNC] = timestampMs }
    suspend fun setDismissedUpdateTag(tag: String) = edit { it[Keys.DISMISSED_UPDATE_TAG] = tag }
    suspend fun setBrightnessOverride(value: Float) = edit { it[Keys.BRIGHTNESS_OVERRIDE] = value.coerceIn(0.05f, 1f) }
    suspend fun addManualWhitelistPackage(pkg: String) = edit { prefs ->
        val set = prefs[Keys.MANUAL_WHITELIST].orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableSet()
        set.add(pkg.trim())
        prefs[Keys.MANUAL_WHITELIST] = set.joinToString(",")
    }

    private suspend fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.dataStore.edit(block)
    }
}
