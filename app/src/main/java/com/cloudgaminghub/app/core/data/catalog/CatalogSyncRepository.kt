package com.cloudgaminghub.app.core.data.catalog

import android.content.Context
import com.cloudgaminghub.app.BuildConfig
import com.cloudgaminghub.app.core.data.artwork.ArtworkLogoFilter
import com.cloudgaminghub.app.core.data.artwork.ArtworkPipeline
import com.cloudgaminghub.app.core.data.db.GameDao
import com.cloudgaminghub.app.core.data.db.GameEntity
import com.cloudgaminghub.app.core.data.model.CatalogGameDto
import com.cloudgaminghub.app.core.data.model.CatalogPayload
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.data.prefs.UserPreferencesRepository
import com.cloudgaminghub.app.core.data.search.FuzzySearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class CatalogSyncResult(
    val totalGames: Int,
    val freeToPlayCount: Int,
    val sourceLabel: String,
    val syncedAtMs: Long,
)

/**
 * Cloud-only CatalogSyncRepository (zero local Android apps).
 * Seeds instantly from bundled assets/catalog/games.json (2,000+ real cloud games),
 * syncs live updates from GitHub raw catalog/games.json, and optionally enriches artwork
 * via SteamGridDB / IGDB while preserving user favorites, playtime, provider & haptic choices.
 */
class CatalogSyncRepository(
    private val context: Context,
    private val gameDao: GameDao,
    private val prefsRepo: UserPreferencesRepository,
    private val artworkPipeline: ArtworkPipeline,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val remoteCatalogUrl: String =
        "https://raw.githubusercontent.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/${BuildConfig.CATALOG_BRANCH}/catalog/games.json"

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val currentCount = gameDao.countGames()
        if (currentCount < 100) {
            // Seed full real cloud catalog bundle immediately
            val seedPayload = loadBundledSeed()
            if (seedPayload != null && seedPayload.games.isNotEmpty()) {
                upsertCatalogGames(seedPayload.games)
            }
        }
    }

    suspend fun syncAll(enrichArtwork: Boolean = false): CatalogSyncResult = withContext(Dispatchers.IO) {
        var sourceLabel = "Bundled Real Catalog"
        val remotePayload = fetchRemoteCatalog()
        val payload = if (remotePayload != null && remotePayload.games.size >= 100) {
            sourceLabel = "GitHub Live Catalog"
            remotePayload
        } else {
            loadBundledSeed()
        }

        val games = payload?.games.orEmpty()
        if (games.isNotEmpty()) {
            upsertCatalogGames(games)
        }

        if (enrichArtwork) {
            enrichMissingArtwork()
        }

        val now = System.currentTimeMillis()
        prefsRepo.setLastCatalogSyncMs(now)
        CatalogSyncResult(
            totalGames = games.size,
            freeToPlayCount = games.count { it.isFreeToPlay },
            sourceLabel = sourceLabel,
            syncedAtMs = now,
        )
    }

    private suspend fun upsertCatalogGames(dtos: List<CatalogGameDto>) {
        // Read existing rows in one fast map query to preserve user overrides across 2,000+ games
        val existingById = gameDao.getAllGamesSnapshot().associateBy { it.id }

        val entities = dtos.mapNotNull { dto ->
            val validProviders = dto.providers.filter { it.provider != null }
            if (validProviders.isEmpty()) return@mapNotNull null

            val existing = existingById[dto.id]
            val primaryProvider = if (existing != null && existing.userOverrodeProvider) {
                CloudProvider.fromId(existing.primaryProviderId) ?: validProviders.first().provider!!
            } else {
                // Prefer Free-to-Play provider entry first, then Xbox/GFN/Jio/OnePlay
                validProviders.firstOrNull { it.isFreeToPlay }?.provider
                    ?: validProviders.first().provider!!
            }

            val defaultHaptic = HapticPreset.forGenre(dto.genre).name
            val hapticId = if (existing != null && existing.userOverrodeHaptic) {
                existing.hapticPresetId
            } else {
                defaultHaptic
            }

            val heroUrl = ArtworkLogoFilter.normalizeHttpsUrl(dto.heroUrl)
                .ifBlank { dto.steamAppId?.let(ArtworkLogoFilter::steamHeroUrl).orEmpty() }
                .ifBlank { existing?.heroUrl.orEmpty() }

            val logoUrl = ArtworkLogoFilter.normalizeHttpsUrl(dto.logoUrl)
                .ifBlank { dto.steamAppId?.let(ArtworkLogoFilter::steamLogoUrl).orEmpty() }
                .ifBlank { existing?.logoUrl.orEmpty() }

            val coverUrl = ArtworkLogoFilter.normalizeHttpsUrl(dto.coverUrl)
                .ifBlank { dto.steamAppId?.let { ArtworkLogoFilter.steamCoverCandidates(it).first() }.orEmpty() }
                .ifBlank { heroUrl }
                .ifBlank { existing?.coverUrl.orEmpty() }

            val altUrls = (
                dto.altCoverUrls.map(ArtworkLogoFilter::normalizeHttpsUrl) +
                    listOf(coverUrl) +
                    (dto.steamAppId?.let(ArtworkLogoFilter::steamCoverCandidates).orEmpty())
                ).filter { ArtworkLogoFilter.isValidGameArtwork(it) }.distinct().take(6)

            val isF2p = dto.isFreeToPlay || validProviders.any { it.isFreeToPlay }

            GameEntity(
                id = dto.id,
                title = dto.title,
                normalizedTitle = FuzzySearchEngine.normalize(dto.title),
                studio = dto.studio,
                genre = dto.genre,
                description = dto.description,
                primaryProviderId = primaryProvider.name,
                providerMask = GameEntity.computeProviderMask(validProviders),
                providerEntriesJson = GameEntity.encodeProviders(validProviders),
                isFreeToPlay = isF2p,
                heroUrl = heroUrl,
                logoUrl = logoUrl,
                coverUrl = coverUrl,
                altCoverUrlsJson = GameEntity.encodeList(altUrls),
                selectedArtworkIndex = existing?.selectedArtworkIndex ?: 0,
                accentColorHex = parseColorHex(dto.accentColorHex),
                resolutionLabel = dto.resolutionLabel,
                regionLabel = dto.regionLabel,
                steamAppId = dto.steamAppId,
                xboxBigId = dto.xboxBigId,
                estimatedPingMs = existing?.estimatedPingMs,
                playtimeMinutes = existing?.playtimeMinutes ?: 0,
                lastPlayedEpochMs = existing?.lastPlayedEpochMs ?: 0L,
                isFavorite = existing?.isFavorite ?: false,
                hapticPresetId = hapticId,
                userOverrodeProvider = existing?.userOverrodeProvider ?: false,
                userOverrodeHaptic = existing?.userOverrodeHaptic ?: false,
            )
        }

        // Batch upsert cleanly in chunks of 250 for smooth SQLite transactions
        entities.chunked(250).forEach { batch ->
            gameDao.upsertGames(batch)
        }
    }

    private suspend fun enrichMissingArtwork() {
        val prefs = prefsRepo.prefs.first()
        val sgdbKey = prefs.steamGridDbApiKey.ifBlank { BuildConfig.STEAMGRIDDB_API_KEY }
        val igdbId = prefs.igdbClientId.ifBlank { BuildConfig.IGDB_CLIENT_ID }
        val igdbToken = prefs.igdbAccessToken.ifBlank { BuildConfig.IGDB_ACCESS_TOKEN }
        if (sgdbKey.isBlank() && (igdbId.isBlank() || igdbToken.isBlank())) return

        val missing = gameDao.getAllGamesSnapshot()
            .filter { !ArtworkLogoFilter.isValidGameArtwork(it.coverUrl) || !ArtworkLogoFilter.isValidGameArtwork(it.heroUrl) }
            .take(25)
        for (game in missing) {
            val resolved = artworkPipeline.fetchArtwork(game.title, sgdbKey, igdbId, igdbToken) ?: continue
            val mergedAlts = (resolved.altCoverUrls + listOf(game.coverUrl))
                .filter { ArtworkLogoFilter.isValidGameArtwork(it) }
                .distinct()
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
        context.assets.open("catalog/games.json").bufferedReader().use { reader ->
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
