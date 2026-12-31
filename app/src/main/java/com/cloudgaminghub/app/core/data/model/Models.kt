package com.cloudgaminghub.app.core.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class CloudProvider(
    val displayName: String,
    val badgeLabel: String,
    val baseUrl: String,
    val storeUrl: String,
    val bitFlag: Int,
    val cookieDomain: String,
    val authDomains: List<String>,
) {
    XBOX_CLOUD(
        displayName = "Xbox Cloud",
        badgeLabel = "XBOX CLOUD",
        baseUrl = "https://www.xbox.com/en-IN/play",
        storeUrl = "https://www.xbox.com/en-IN/play/gallery/all-games",
        bitFlag = 1 shl 0,
        cookieDomain = "https://www.xbox.com",
        authDomains = listOf(
            "https://www.xbox.com",
            "https://xbox.com/play",
            "https://login.live.com",
            "https://login.microsoftonline.com",
        ),
    ),
    GEFORCE_NOW(
        displayName = "GeForce NOW",
        badgeLabel = "GEFORCE NOW",
        baseUrl = "https://play.geforcenow.com",
        storeUrl = "https://play.geforcenow.com/mall/#/layout/games",
        bitFlag = 1 shl 1,
        cookieDomain = "https://play.geforcenow.com",
        authDomains = listOf(
            "https://play.geforcenow.com",
            "https://geforcenow.com",
            "https://login.nvidia.com",
            "https://id.nvidia.com",
            "https://www.nvidia.com",
        ),
    ),
    JIOGAMES(
        displayName = "JioGames",
        badgeLabel = "JIOGAMES",
        baseUrl = "https://cloudplay.jiogames.com",
        storeUrl = "https://jiogames.com/search",
        bitFlag = 1 shl 2,
        cookieDomain = "https://jiogames.com",
        authDomains = listOf(
            "https://jiogames.com",
            "https://cloudplay.jiogames.com",
            "https://www.jiogames.com",
        ),
    ),
    ONEPLAY(
        displayName = "OnePlay",
        badgeLabel = "ONEPLAY",
        baseUrl = "https://www.oneplay.in/dashboard/",
        storeUrl = "https://www.oneplay.in/dashboard/",
        bitFlag = 1 shl 3,
        cookieDomain = "https://www.oneplay.in",
        authDomains = listOf(
            "https://www.oneplay.in",
            "https://oneplay.in",
        ),
    );

    companion object {
        fun fromId(id: String): CloudProvider? = entries.firstOrNull {
            it.name.equals(id, ignoreCase = true) ||
                it.displayName.equals(id, ignoreCase = true) ||
                it.badgeLabel.equals(id, ignoreCase = true)
        }
    }
}

@Serializable
data class CloudProviderEntry(
    val providerId: String,
    val launchUrl: String = "",
    val isFreeToPlay: Boolean = false,
    val tierLabel: String = "CLOUD", // FREE, CLOUD_PASS, GAME_PASS, OWN_GAME, CLOUD
    val store: String = "",
) {
    val provider: CloudProvider? get() = CloudProvider.fromId(providerId)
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

enum class GuideButtonMode(val displayName: String, val subtitle: String) {
    PLATFORM_FIRST(
        displayName = "Platform Guide First",
        subtitle = "Tap opens Xbox/Game Guide • Long-press, double-tap, or View+Menu opens Quick Overlay",
    ),
    APP_FIRST(
        displayName = "App Overlay First",
        subtitle = "Tap opens Quick Overlay • Use Open Xbox Guide button or long-press for platform menu",
    ),
}

enum class ControllerTransport(val label: String) {
    BLUETOOTH("Bluetooth"),
    USB("USB"),
    WIRELESS_2_4GHZ("2.4GHz Wireless"),
    INTEGRATED("Built-in"),
    DISCONNECTED("Disconnected"),
}

enum class PerformanceMode(val displayName: String) {
    HIGH_PERFORMANCE("High Performance"),
    BALANCED("Balanced"),
    BATTERY_SAVER("Battery Saver"),
}

enum class SortOption(val displayName: String) {
    RECENTLY_PLAYED("Recently Played"),
    TITLE_AZ("Title A–Z"),
    FREE_FIRST("Free-to-Play First"),
    LOWEST_PING("Lowest Ping"),
    PLAYTIME("Most Played"),
    PROVIDER("Provider"),
}

enum class LibraryCategory(val label: String) {
    ALL_CLOUD("All Cloud"),
    FREE_GAMES("Free Games"),
    XBOX_CLOUD("Xbox Cloud"),
    GEFORCE_NOW("GeForce NOW"),
    JIOGAMES("JioGames"),
    ONEPLAY("OnePlay"),
    FAVORITES("Favorites"),
}

enum class LibraryFilter(val label: String) {
    ALL("All"),
    FREE_TO_PLAY("Free-to-Play"),
    FREE_ON_XBOX("Free on Xbox"),
    FREE_ON_GFN("Free on GeForce NOW"),
    FREE_ON_JIOGAMES("Free on JioGames"),
    FREE_ON_ONEPLAY("Free on OnePlay"),
    XBOX_CLOUD("Xbox Cloud"),
    GEFORCE_NOW("GeForce NOW"),
    JIOGAMES("JioGames"),
    ONEPLAY("OnePlay"),
    FAVORITES("Favorites"),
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
    val normalizedTitle: String = "",
    val studio: String,
    val genre: String,
    val description: String,
    val primaryProvider: CloudProvider,
    val providerEntries: List<CloudProviderEntry>,
    val isFreeToPlay: Boolean = false,
    val heroUrl: String = "",
    val logoUrl: String = "",
    val coverUrl: String = "",
    val altCoverUrls: List<String> = emptyList(),
    val selectedArtworkIndex: Int = 0,
    val accentColorHex: Long = 0xFFFF6342L,
    val resolutionLabel: String = "1080p 60FPS",
    val regionLabel: String = "India",
    val steamAppId: Int? = null,
    val xboxBigId: String? = null,
    val estimatedPingMs: Int? = null,
    val playtimeMinutes: Int = 0,
    val lastPlayedEpochMs: Long = 0L,
    val isFavorite: Boolean = false,
    val hapticPreset: HapticPreset = HapticPreset.DYNAMIC_IMMERSION,
) {
    val availableProviders: List<CloudProvider>
        get() = providerEntries.mapNotNull { it.provider }.distinct().ifEmpty { listOf(primaryProvider) }

    val activeCoverUrl: String
        get() = if (selectedArtworkIndex in altCoverUrls.indices) altCoverUrls[selectedArtworkIndex] else coverUrl

    val launchUrl: String
        get() = providerEntries.firstOrNull { it.provider == primaryProvider }?.launchUrl?.takeIf { it.isNotBlank() }
            ?: primaryProvider.baseUrl

    fun isFreeOn(provider: CloudProvider): Boolean =
        providerEntries.any { it.provider == provider && it.isFreeToPlay }

    val subtitleBadges: String
        get() {
            val prefix = if (isFreeToPlay) "FREE" else "CLOUD"
            val provs = availableProviders.take(2).joinToString(" • ") { it.badgeLabel }
            return "$prefix • $provs"
        }

    val playtimeLabel: String
        get() {
            if (playtimeMinutes <= 0) return ""
            val hours = playtimeMinutes / 60
            return if (hours >= 1) "${hours}h" else "${playtimeMinutes}m"
        }

    val launchCtaLabel: String
        get() = when {
            isFreeToPlay -> "LAUNCH • FREE TO PLAY"
            playtimeMinutes > 0 -> "LAUNCH • ${playtimeLabel} played"
            else -> "LAUNCH"
        }
}

data class ControllerProfile(
    val id: String = "default_xbox",
    val name: String = "COSMIC BYTE X-INPUT",
    val globalHapticStrength: Float = 0.80f,
    val triggerImpulseEnabled: Boolean = true,
    val triggerImpulseStrength: Float = 0.90f,
    val vibrationProfile: HapticPreset = HapticPreset.DYNAMIC_IMMERSION,
    val leftStickDeadzone: Float = 0.08f,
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
    val hasSessionFlag: Boolean,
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
    val version: Int = 2,
    val updatedAt: String = "",
    val sourceSummary: String = "",
    val counts: Map<String, Int> = emptyMap(),
    val games: List<CatalogGameDto> = emptyList(),
)

@Serializable
data class CatalogGameDto(
    val id: String,
    val title: String,
    val studio: String = "Unknown Studio",
    val genre: String = "Action",
    val description: String = "",
    val isFreeToPlay: Boolean = false,
    val providers: List<CloudProviderEntry> = emptyList(),
    val heroUrl: String = "",
    val logoUrl: String = "",
    val coverUrl: String = "",
    val altCoverUrls: List<String> = emptyList(),
    val accentColorHex: String = "#FF6342",
    val resolutionLabel: String = "1080p 60FPS",
    val regionLabel: String = "India",
    val steamAppId: Int? = null,
    val xboxBigId: String? = null,
)
