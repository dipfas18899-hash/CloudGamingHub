package com.cloudgaminghub.app.core.data.catalog

import android.content.Context
import com.cloudgaminghub.app.BuildConfig
import com.cloudgaminghub.app.core.data.artwork.ArtworkPipeline
import com.cloudgaminghub.app.core.data.db.GameDao
import com.cloudgaminghub.app.core.data.db.GameEntity
import com.cloudgaminghub.app.core.data.model.CatalogGameDto
import com.cloudgaminghub.app.core.data.model.CatalogPayload
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.data.nativegames.NativeGamesScanner
import com.cloudgaminghub.app.core.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class CatalogSyncResult(
    val cloudGamesSynced: Int,
    val nativeGamesSynced: Int,
    val sourceLabel: String,
    val syncedAtMs: Long,
)

/**
 * Fetches unified cloud catalog from GitHub-hosted catalog/games.json (with bundled asset seed
 * fallback), enriches artwork via SteamGridDB/IGDB when configured, and merges installed Android games.
 */
class CatalogSyncRepository(
    private val context: Context,
    private val gameDao: GameDao,
    private val prefsRepo: UserPreferencesRepository,
    private val nativeScanner: NativeGamesScanner,
    private val artworkPipeline: ArtworkPipeline,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val remoteCatalogUrl: String =
        "https://raw.githubusercontent.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/${BuildConfig.CATALOG_BRANCH}/catalog/games.json"

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (gameDao.countGames() == 0) {
            val seedPayload = loadBundledSeed()
            if (seedPayload != null) {
                upsertCatalogGames(seedPayload.games)
            }
            syncNativeGamesOnly()
        }
    }

    suspend fun syncAll(enrichArtwork: Boolean = false): CatalogSyncResult = withContext(Dispatchers.IO) {
        var sourceLabel = "Bundled Catalog"
        val remotePayload = fetchRemoteCatalog()
        val payload = if (remotePayload != null && remotePayload.games.isNotEmpty()) {
            sourceLabel = "GitHub Live Catalog"
            remotePayload
        } else {
            loadBundledSeed()
        }

        val cloudCount = payload?.games?.let { games ->
            upsertCatalogGames(games)
            games.size
        } ?: 0

        val nativeCount = syncNativeGamesOnly()

        if (enrichArtwork) {
            enrichMissingArtwork()
        }

        val now = System.currentTimeMillis()
        prefsRepo.setLastCatalogSyncMs(now)
        CatalogSyncResult(
            cloudGamesSynced = cloudCount,
            nativeGamesSynced = nativeCount,
            sourceLabel = sourceLabel,
            syncedAtMs = now,
        )
    }

    suspend fun syncNativeGamesOnly(): Int = withContext(Dispatchers.IO) {
        val prefs = prefsRepo.prefs.first()
        val whitelist = prefs.manualGameWhitelistCsv
            .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val scanned = nativeScanner.scanInstalledGames(whitelist)
        val merged = scanned.map { entity ->
            val existing = gameDao.getGameById(entity.id)
            if (existing != null) {
                entity.copy(
                    isFavorite = existing.isFavorite,
                    playtimeMinutes = existing.playtimeMinutes,
                    lastPlayedEpochMs = existing.lastPlayedEpochMs,
                    hapticPresetId = if (existing.userOverrodeHaptic) existing.hapticPresetId else entity.hapticPresetId,
                    userOverrodeHaptic = existing.userOverrodeHaptic,
                )
            } else {
                entity
            }
        }
        if (merged.isNotEmpty()) gameDao.upsertGames(merged)
        merged.size
    }

    private suspend fun upsertCatalogGames(dtos: List<CatalogGameDto>) {
        val entities = dtos.map { dto ->
            val existing = gameDao.getGameById(dto.id)
            val parsedProviders = dto.providers.map(CloudProvider::fromId).distinct()
                .ifEmpty { listOf(CloudProvider.XBOX_CLOUD) }
            val primaryProvider = if (existing != null && existing.userOverrodeProvider) {
                existing.primaryProviderId
            } else {
                parsedProviders.first().name
            }
            val defaultHaptic = HapticPreset.forGenre(dto.genre).name
            val hapticId = if (existing != null && existing.userOverrodeHaptic) {
                existing.hapticPresetId
            } else {
                defaultHaptic
            }
            val accentLong = parseColorHex(dto.accentColorHex)

            GameEntity(
                id = dto.id,
                title = dto.title,
                studio = dto.studio,
                genre = dto.genre,
                description = dto.description,
                primaryProviderId = primaryProvider,
                availableProvidersCsv = parsedProviders.joinToString(",") { it.name },
                launchUrlsJson = GameEntity.encodeUrls(dto.launchUrls),
                packageName = null,
                heroUrl = dto.heroUrl.ifBlank { existing?.heroUrl.orEmpty() },
                logoUrl = dto.logoUrl.ifBlank { existing?.logoUrl.orEmpty() },
                coverUrl = dto.coverUrl.ifBlank { existing?.coverUrl.orEmpty() },
                altCoverUrlsJson = GameEntity.encodeList(
                    dto.altCoverUrls.ifEmpty { listOfNotNull(dto.coverUrl.takeIf { it.isNotBlank() }) },
                ),
                selectedArtworkIndex = existing?.selectedArtworkIndex ?: 0,
                accentColorHex = accentLong,
                resolutionLabel = dto.resolutionLabel,
                regionLabel = dto.regionLabel,
                estimatedPingMs = existing?.estimatedPingMs,
                playtimeMinutes = existing?.playtimeMinutes ?: 0,
                lastPlayedEpochMs = existing?.lastPlayedEpochMs ?: 0L,
                isFavorite = existing?.isFavorite ?: false,
                isInstalled = false,
                hapticPresetId = hapticId,
                userOverrodeProvider = existing?.userOverrodeProvider ?: false,
                userOverrodeHaptic = existing?.userOverrodeHaptic ?: false,
            )
        }
        gameDao.upsertGames(entities)
    }

    private suspend fun enrichMissingArtwork() {
        val prefs = prefsRepo.prefs.first()
        val sgdbKey = prefs.steamGridDbApiKey.ifBlank { BuildConfig.STEAMGRIDDB_API_KEY }
        val igdbId = prefs.igdbClientId.ifBlank { BuildConfig.IGDB_CLIENT_ID }
        val igdbToken = prefs.igdbAccessToken.ifBlank { BuildConfig.IGDB_ACCESS_TOKEN }
        if (sgdbKey.isBlank() && (igdbId.isBlank() || igdbToken.isBlank())) return

        val games = gameDao.observeAllGames().first().filter { !it.isInstalled }.take(15)
        for (game in games) {
            val resolved = artworkPipeline.fetchArtwork(game.title, sgdbKey, igdbId, igdbToken) ?: continue
            val mergedAlts = (resolved.altCoverUrls + listOf(game.coverUrl)).filter { it.isNotBlank() }.distinct()
            gameDao.updateArtwork(
                id = game.id,
                heroUrl = resolved.heroUrl.ifBlank { game.heroUrl },
                logoUrl = resolved.logoUrl.ifBlank { game.logoUrl },
                coverUrl = resolved.coverUrl.ifBlank { game.coverUrl },
                altCoverUrlsJson = GameEntity.encodeList(mergedAlts),
            )
        }
    }

    private fun fetchRemoteCatalog(): CatalogPayload? = runCatching {
        val req = Request.Builder()
            .url(remoteCatalogUrl)
            .header("User-Agent", "CloudGamingHub-Android/${BuildConfig.VERSION_NAME}")
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string().orEmpty()
            json.decodeFromString<CatalogPayload>(raw)
        }
    }.getOrNull()

    private fun loadBundledSeed(): CatalogPayload? = runCatching {
        context.assets.open("catalog_seed.json").bufferedReader().use { reader ->
            json.decodeFromString<CatalogPayload>(reader.readText())
        }
    }.getOrNull()

    private fun parseColorHex(hex: String): Long {
        val clean = hex.removePrefix("#")
        return when (clean.length) {
            6 -> ("FF$clean").toLongOrNull(16) ?: 0xFFFF6342L
            8 -> clean.toLongOrNull(16) ?: 0xFFFF6342L
            else -> 0xFFFF6342L
        }
    }
}
