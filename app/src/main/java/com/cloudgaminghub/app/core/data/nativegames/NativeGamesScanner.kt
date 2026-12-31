package com.cloudgaminghub.app.core.data.nativegames

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import com.cloudgaminghub.app.CloudGamingHubApp
import com.cloudgaminghub.app.core.data.db.GameEntity
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.HapticPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Scans installed native Android games via PackageManager (CATEGORY_GAME + manual whitelist).
 */
class NativeGamesScanner(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun scanInstalledGames(manualWhitelist: Set<String> = emptySet()): List<GameEntity> =
        withContext(Dispatchers.IO) {
            val apps = runCatching {
                pm.getInstalledApplications(PackageManager.GET_META_DATA)
            }.getOrDefault(emptyList())

            apps.filter { app ->
                app.packageName != context.packageName && (
                    app.category == ApplicationInfo.CATEGORY_GAME ||
                        app.packageName in manualWhitelist ||
                        KNOWN_GAME_PREFIXES.any { app.packageName.startsWith(it) }
                    )
            }.filter { app ->
                pm.getLaunchIntentForPackage(app.packageName) != null ||
                    pm.getLeanbackLaunchIntentForPackage(app.packageName) != null
            }.map { app ->
                val label = runCatching { pm.getApplicationLabel(app).toString() }
                    .getOrDefault(app.packageName)
                val genre = inferGenre(label)
                GameEntity(
                    id = "native_${app.packageName}",
                    title = label,
                    studio = "Installed on Device",
                    genre = genre,
                    description = "Native Android game launched directly from Cloud Gaming Hub.",
                    primaryProviderId = CloudProvider.NATIVE_ANDROID.name,
                    availableProvidersCsv = CloudProvider.NATIVE_ANDROID.name,
                    launchUrlsJson = GameEntity.encodeUrls(emptyMap()),
                    packageName = app.packageName,
                    heroUrl = "android-app-banner://${app.packageName}",
                    logoUrl = "",
                    coverUrl = "android-app-icon://${app.packageName}",
                    altCoverUrlsJson = GameEntity.encodeList(listOf("android-app-icon://${app.packageName}")),
                    selectedArtworkIndex = 0,
                    accentColorHex = 0xFF26B7E8L,
                    resolutionLabel = "NATIVE 120Hz",
                    regionLabel = "On Device",
                    estimatedPingMs = 0,
                    playtimeMinutes = 0,
                    lastPlayedEpochMs = 0L,
                    isFavorite = false,
                    isInstalled = true,
                    hapticPresetId = HapticPreset.forGenre(genre).name,
                )
            }
        }

    fun launchNativeGame(packageName: String): Boolean {
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun inferGenre(title: String): String {
        val t = title.lowercase()
        return when {
            "asphalt" in t || "racing" in t || "drift" in t || "car" in t || "f1" in t -> "Racing"
            "cod" in t || "call of duty" in t || "pubg" in t || "bgmi" in t || "valorant" in t || "free fire" in t -> "Shooter"
            "hades" in t || "dead cells" in t || "genshin" in t || "impact" in t || "hollow" in t -> "Action RPG"
            else -> "Action"
        }
    }

    companion object {
        private val KNOWN_GAME_PREFIXES = listOf(
            "com.supercell.",
            "com.pubg.",
            "com.activision.callofduty",
            "com.miHoYo.",
            "com.HoYoverse.",
            "com.gameloft.",
            "com.ea.game.",
            "com.motiontwin.deadcells",
            "com.playdigious.",
            "com.epicgames.fortnite",
            "com.innersloth.",
            "com.mojang.minecraft",
            "com.roblox.",
        )
    }
}

class PackageChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_PACKAGE_ADDED &&
            action != Intent.ACTION_PACKAGE_REMOVED &&
            action != Intent.ACTION_PACKAGE_REPLACED
        ) {
            return
        }
        val pkg = intent.data?.schemeSpecificPart ?: return
        val app = context.applicationContext as? CloudGamingHubApp ?: return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (action == Intent.ACTION_PACKAGE_REMOVED &&
                    !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
                ) {
                    app.container.gameDao.deleteInstalledGameById("native_$pkg")
                } else {
                    app.container.catalogSyncRepository.syncNativeGamesOnly()
                }
            } finally {
                pending.finish()
            }
        }
    }
}
