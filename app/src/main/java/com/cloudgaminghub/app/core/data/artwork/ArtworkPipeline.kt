package com.cloudgaminghub.app.core.data.artwork

import com.cloudgaminghub.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ResolvedGameArtwork(
    val heroUrl: String,
    val logoUrl: String,
    val coverUrl: String,
    val altCoverUrls: List<String>,
)

@Serializable
private data class SgdbSearchResponse(val success: Boolean = false, val data: List<SgdbGame> = emptyList())

@Serializable
private data class SgdbGame(val id: Int = 0, val name: String = "")

@Serializable
private data class SgdbAssetsResponse(val success: Boolean = false, val data: List<SgdbAsset> = emptyList())

@Serializable
private data class SgdbAsset(val url: String = "")

@Serializable
private data class IgdbGame(
    val id: Int = 0,
    val cover: IgdbImage? = null,
    val artworks: List<IgdbImage> = emptyList(),
)

@Serializable
private data class IgdbImage(@SerialName("image_id") val imageId: String = "")

/**
 * Resolves 3 distinct high-resolution assets per game with strict platform-logo rejection:
 * Wide Hero (text-free banner), Transparent Logo PNG (wordmark), and Card Cover.
 * Uses SteamGridDB API first, then IGDB API fallback.
 */
class ArtworkPipeline(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchArtwork(
        gameTitle: String,
        steamGridDbKey: String = BuildConfig.STEAMGRIDDB_API_KEY,
        igdbClientId: String = BuildConfig.IGDB_CLIENT_ID,
        igdbAccessToken: String = BuildConfig.IGDB_ACCESS_TOKEN,
    ): ResolvedGameArtwork? = withContext(Dispatchers.IO) {
        if (steamGridDbKey.isNotBlank()) {
            fetchFromSteamGridDb(gameTitle, steamGridDbKey)?.let { return@withContext it }
        }
        if (igdbClientId.isNotBlank() && igdbAccessToken.isNotBlank()) {
            fetchFromIgdb(gameTitle, igdbClientId, igdbAccessToken)?.let { return@withContext it }
        }
        null
    }

    private fun fetchFromSteamGridDb(title: String, apiKey: String): ResolvedGameArtwork? = runCatching {
        val encoded = URLEncoder.encode(title, "UTF-8")
        val searchReq = Request.Builder()
            .url("https://www.steamgriddb.com/api/v2/search/autocomplete/$encoded")
            .header("Authorization", "Bearer $apiKey")
            .build()
        val gameId = okHttpClient.newCall(searchReq).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            json.decodeFromString<SgdbSearchResponse>(body).data.firstOrNull()?.id
        } ?: return null

        val heroes = fetchSgdbAssets("heroes/game/$gameId?dimensions=1920x620,3840x1240", apiKey)
        val logos = fetchSgdbAssets("logos/game/$gameId", apiKey)
        val grids = fetchSgdbAssets("grids/game/$gameId?dimensions=600x900,512x512,1024x1024", apiKey)

        if (heroes.isEmpty() && logos.isEmpty() && grids.isEmpty()) return null
        ResolvedGameArtwork(
            heroUrl = heroes.firstOrNull().orEmpty(),
            logoUrl = logos.firstOrNull().orEmpty(),
            coverUrl = grids.firstOrNull().orEmpty(),
            altCoverUrls = grids.take(6),
        )
    }.getOrNull()

    private fun fetchSgdbAssets(path: String, apiKey: String): List<String> = runCatching {
        val req = Request.Builder()
            .url("https://www.steamgriddb.com/api/v2/$path")
            .header("Authorization", "Bearer $apiKey")
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string().orEmpty()
            json.decodeFromString<SgdbAssetsResponse>(body).data
                .map { ArtworkLogoFilter.normalizeHttpsUrl(it.url) }
                .filter { ArtworkLogoFilter.isValidGameArtwork(it) }
        }
    }.getOrDefault(emptyList())

    private fun fetchFromIgdb(title: String, clientId: String, token: String): ResolvedGameArtwork? = runCatching {
        val query = """search "${title.replace("\"", "")}"; fields name, cover.image_id, artworks.image_id; limit 1;"""
        val req = Request.Builder()
            .url("https://api.igdb.com/v4/games")
            .header("Client-ID", clientId)
            .header("Authorization", "Bearer $token")
            .post(query.toRequestBody("text/plain".toMediaType()))
            .build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string().orEmpty()
            val game = json.decodeFromString<List<IgdbGame>>(body).firstOrNull() ?: return null
            val coverUrl = game.cover?.imageId?.takeIf { it.isNotBlank() }?.let {
                ArtworkLogoFilter.normalizeHttpsUrl("https://images.igdb.com/igdb/image/upload/t_cover_big_2x/$it.jpg")
            }.orEmpty()
            val heroUrls = game.artworks.mapNotNull { art ->
                art.imageId.takeIf { it.isNotBlank() }?.let {
                    ArtworkLogoFilter.normalizeHttpsUrl("https://images.igdb.com/igdb/image/upload/t_1080p/$it.jpg")
                }?.takeIf { it.isNotBlank() }
            }
            if (coverUrl.isBlank() && heroUrls.isEmpty()) return null
            ResolvedGameArtwork(
                heroUrl = heroUrls.firstOrNull() ?: coverUrl,
                logoUrl = "",
                coverUrl = coverUrl.ifBlank { heroUrls.firstOrNull().orEmpty() },
                altCoverUrls = (listOfNotNull(coverUrl.takeIf { it.isNotBlank() }) + heroUrls).distinct().take(6),
            )
        }
    }.getOrNull()
}
