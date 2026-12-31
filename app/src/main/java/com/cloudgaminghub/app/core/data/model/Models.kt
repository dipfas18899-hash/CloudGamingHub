package com.cloudgaminghub.app.core.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class CloudProvider(
    val displayName: String,
    val badgeLabel: String,
    val baseUrl: String,
    val cookieDomain: String,
    val authDomains: List<String>,
) {
    XBOX_CLOUD(
        displayName = "Xbox Cloud",
        badgeLabel = "XBOX CLOUD",
        baseUrl = "https://www.xbox.com/en-IN/play",
        cookieDomain = "https://www.xbox.com",
        authDomains = listOf("https://www.xbox.com", "https://login.live.com", "https://login.microsoftonline.com"),
    ),
    GEFORCE_NOW(
        displayName = "GeForce NOW",
        badgeLabel = "GEFORCE NOW",
        baseUrl = "https://play.geforcenow.com",
        cookieDomain = "https://play.geforcenow.com",
        authDomains = listOf("https://play.geforcenow.com", "https://login.nvidia.com", "https://www.nvidia.com"),
    ),
    ONEPLAY(
        displayName = "OnePlay",
        badgeLabel = "ONEPLAY",
        baseUrl = "https://www.oneplay.in/dashboard",
        cookieDomain = "https://www.oneplay.in",
        authDomains = listOf("https://www.oneplay.in", "https://oneplay.in"),
    ),
    JIOGAMES(
        displayName = "JioGames",
        badgeLabel = "JIOGAMES CLOUD",
        baseUrl = "https://cloud.jiogames.com",
        cookieDomain = "https://cloud.jiogames.com",
        authDomains = listOf("https://cloud.jiogames.com", "https://jiogames.com", "https://www.jiogames.com"),
    ),
    NATIVE_ANDROID(
        displayName = "Native Android",
        badgeLabel = "NATIVE",
        baseUrl = "",
        cookieDomain = "",
        authDomains = emptyList(),
    );

    val isCloud: Boolean get() = this != NATIVE_ANDROID

    companion object {
        fun fromId(id: String): CloudProvider = entries.firstOrNull {
            it.name.equals(id, ignoreCase = true) ||
                it.displayName.equals(id, ignoreCase = true)
        } ?: XBOX_CLOUD
    }
}

@Serializable
enum class HapticPreset(
    val displayName: String,
    val shortLabel: String,
    val heavyWeight: Float,
    val fineWeight: Float,
    val impulseEnabled: Boolean,
) {
    DYNAMIC_IMMERSION("Dynamic Immersion", "Dynamic", 0.85f, 0.72f, true),
    LINEAR("Linear", "Linear", 0.60f, 0.60f, false),
    TACTICAL_CLICK("Tactical Click", "Tactical", 0.42f, 0.94f, true),
    HEAVY_IMPACT("Heavy Impact", "Heavy", 1.00f, 0.55f, true);

    companion object {
        fun forGenre(genre: String): HapticPreset {
            val g = genre.lowercase()
            return when {
                "rac" in g || "driv" in g || "sim" in g || "sport" in g -> DYNAMIC_IMMERSION
                "shoot" in g || "fps" in g || "tps" in g || "tactic" in g -> TACTICAL_CLICK
                "action" in g || "rpg" in g || "souls" in g || "hack" in g || "fight" in g -> HEAVY_IMPACT
                else -> LINEAR
            }
        }

        fun fromId(id: String): HapticPreset =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) } ?: DYNAMIC_IMMERSION
    }
}

enum class PerformanceMode(val displayName: String) {
    HIGH_PERFORMANCE("High Performance"),
    BALANCED("Balanced"),
    BATTERY_SAVER("Battery Saver"),
}

enum class SortOption(val displayName: String) {
    RECENTLY_PLAYED("Recently Played"),
    TITLE_AZ("Title A–Z"),
    LOWEST_PING("Lowest Ping"),
    PLAYTIME("Most Played"),
    PROVIDER("Provider"),
}

enum class LibraryCategory(val label: String) {
    ALL_GAMES("All Games"),
    CLOUD_LIBRARY("Cloud Library"),
    INSTALLED("Installed"),
    FAVORITES("Favorites"),
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    CLOUD("Cloud"),
    INSTALLED("Installed"),
    FAVORITES("Favorites"),
    GEFORCE_NOW("GeForce NOW"),
    XBOX_CLOUD("Xbox Cloud"),
    ONEPLAY("OnePlay"),
    JIOGAMES("JioGames"),
    NATIVE("Native Android"),
}

enum class HubTab(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    CONTROLLER("Controller"),
    TELEMETRY("Telemetry"),
    SETTINGS("Settings"),
}

data class Game(
    val id: String,
    val title: String,
    val studio: String,
    val genre: String,
    val description: String,
    val primaryProvider: CloudProvider,
    val availableProviders: List<CloudProvider>,
    val launchUrls: Map<CloudProvider, String>,
    val packageName: String? = null,
    val heroUrl: String = "",
    val logoUrl: String = "",
    val coverUrl: String = "",
    val altCoverUrls: List<String> = emptyList(),
    val selectedArtworkIndex: Int = 0,
    val accentColorHex: Long = 0xFFFF6342L,
    val resolutionLabel: String = "1080p 60FPS",
    val regionLabel: String = "India",
    val estimatedPingMs: Int? = null,
    val playtimeMinutes: Int = 0,
    val lastPlayedEpochMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isInstalled: Boolean = false,
    val hapticPreset: HapticPreset = HapticPreset.DYNAMIC_IMMERSION,
) {
    val activeCoverUrl: String
        get() = if (selectedArtworkIndex in altCoverUrls.indices) altCoverUrls[selectedArtworkIndex] else coverUrl

    val launchUrl: String
        get() = launchUrls[primaryProvider]?.takeIf { it.isNotBlank() } ?: primaryProvider.baseUrl

    val playtimeLabel: String
        get() {
            if (playtimeMinutes <= 0) return "New"
            val hours = playtimeMinutes / 60
            return if (hours >= 1) "${hours}h" else "${playtimeMinutes}m"
        }

    val playtimeLongLabel: String
        get() {
            if (playtimeMinutes <= 0) return "Ready"
            val hours = playtimeMinutes / 60
            return if (hours >= 1) "${hours}h played" else "${playtimeMinutes}m played"
        }
}

data class ControllerProfile(
    val id: String = "default_xbox",
    val name: String = "DEFAULT XBOX ONE",
    val globalHapticStrength: Float = 0.80f,
    val triggerImpulseEnabled: Boolean = true,
    val triggerImpulseStrength: Float = 0.90f,
    val vibrationProfile: HapticPreset = HapticPreset.DYNAMIC_IMMERSION,
    val leftStickDeadzone: Float = 0.06f,
    val rightStickDeadzone: Float = 0.08f,
    val triggerSensitivity: Float = 0.72f,
    val invertAxes: Boolean = false,
    val audioToHapticsEnabled: Boolean = true,
    val audioCutoffHz: Float = 120f,
)

data class LiveTelemetrySnapshot(
    val connected: Boolean = false,
    val fps: Int? = null,
    val pingMs: Int? = null,
    val jitterMs: Float? = null,
    val packetLossPct: Float? = null,
    val resolutionWidth: Int? = null,
    val resolutionHeight: Int? = null,
    val bitrateMbps: Float? = null,
    val codec: String? = null,
    val refreshRateHz: Int = 60,
    val timestampMs: Long = 0L,
    val fpsHistory: List<Float> = emptyList(),
    val pingHistory: List<Float> = emptyList(),
) {
    val resolutionBadge: String
        get() {
            val w = resolutionWidth ?: return "--"
            val h = resolutionHeight ?: return "--"
            return when {
                w >= 3840 || h >= 2160 -> "4K"
                w >= 2560 || h >= 1440 -> "1440p"
                w >= 1920 || h >= 1080 -> "1080p"
                h >= 720 -> "720p"
                else -> "${h}p"
            }
        }
}

data class EdgeNodeStatus(
    val id: String,
    val regionName: String,
    val city: String,
    val providerHint: String,
    val endpointHost: String,
    val pingMs: Int?,
    val jitterMs: Float?,
    val reachable: Boolean,
    val lastCheckedMs: Long,
)

data class NetworkDiagnostics(
    val isConnected: Boolean = false,
    val transportLabel: String = "Offline",
    val wifiStandardLabel: String = "No Wi-Fi",
    val frequencyMhz: Int? = null,
    val rssiDbm: Int? = null,
    val linkSpeedMbps: Int? = null,
    val ssid: String? = null,
    val bestPingMs: Int? = null,
    val estimatedJitterMs: Float? = null,
    val audioCodecLabel: String = "System Output",
    val nodeStatuses: List<EdgeNodeStatus> = emptyList(),
    val pingHistory: List<Float> = emptyList(),
)

data class LinkedAccountStatus(
    val provider: CloudProvider,
    val isConnected: Boolean,
    val cookieCount: Int,
    val detail: String,
)

data class AppReleaseInfo(
    val tagName: String,
    val versionName: String,
    val releaseNotes: String,
    val apkDownloadUrl: String?,
    val apkAssetName: String?,
    val apkSizeBytes: Long,
    val htmlUrl: String,
    val publishedAt: String,
)

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object Checking : AppUpdateState
    data class UpToDate(val currentVersion: String) : AppUpdateState
    data class Available(val release: AppReleaseInfo) : AppUpdateState
    data class Downloading(
        val release: AppReleaseInfo,
        val progress: Float,
        val bytesRead: Long,
        val totalBytes: Long,
    ) : AppUpdateState
    data class ReadyToInstall(val release: AppReleaseInfo, val apkPath: String) : AppUpdateState
    data class NeedsInstallPermission(val release: AppReleaseInfo, val apkPath: String) : AppUpdateState
    data class Error(val message: String) : AppUpdateState
}

@Serializable
data class CatalogPayload(
    val version: Int = 1,
    val updatedAt: String = "",
    val sourceSummary: String = "",
    val games: List<CatalogGameDto> = emptyList(),
)

@Serializable
data class CatalogGameDto(
    val id: String,
    val title: String,
    val studio: String = "Unknown Studio",
    val genre: String = "Action",
    val description: String = "",
    val providers: List<String> = emptyList(),
    val launchUrls: Map<String, String> = emptyMap(),
    val heroUrl: String = "",
    val logoUrl: String = "",
    val coverUrl: String = "",
    val altCoverUrls: List<String> = emptyList(),
    val accentColorHex: String = "#FF6342",
    val resolutionLabel: String = "1080p 60FPS",
    val regionLabel: String = "India",
    val steamAppId: Int? = null,
    val igdbId: Int? = null,
)
