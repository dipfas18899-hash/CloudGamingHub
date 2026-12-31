package com.cloudgaminghub.app.core.data.artwork

/**
 * Pure JVM filter rejecting generic platform/store logos, avatars, and placeholder artwork URLs.
 */
object ArtworkLogoFilter {
    private val blockedTokens = listOf(
        "nvidia",
        "geforce",
        "gfn_logo",
        "gfn-logo",
        "xbox_logo",
        "xbox-logo",
        "xbox_brand",
        "xbox-brand",
        "gamepass_logo",
        "jiogames_logo",
        "jiogames-logo",
        "jiogames.com/assets/logo",
        "oneplay_logo",
        "oneplay-logo",
        "placeholder",
        "default_avatar",
        "default-avatar",
        "no_image",
        "no-image",
        "missing_cover",
    )

    fun isValidGameArtwork(url: String?): Boolean {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return false
        if (!raw.startsWith("https://", ignoreCase = true) && !raw.startsWith("http://", ignoreCase = true)) {
            return false
        }
        val lower = raw.lowercase()
        return blockedTokens.none { it in lower }
    }

    fun normalizeHttpsUrl(url: String?): String {
        val raw = url?.trim().orEmpty()
        if (raw.isEmpty()) return ""
        val fixed = when {
            raw.startsWith("//") -> "https:$raw"
            raw.startsWith("http://", ignoreCase = true) -> "https://" + raw.removePrefix("http://")
            else -> raw
        }
        return if (isValidGameArtwork(fixed)) fixed else ""
    }

    fun steamHeroUrl(appId: Int): String =
        "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/$appId/library_hero.jpg"

    fun steamLogoUrl(appId: Int): String =
        "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/$appId/logo.png"

    fun steamCoverCandidates(appId: Int): List<String> = listOf(
        "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg",
        "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900_2x.jpg",
        "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg",
        "https://cdn.akamai.steamstatic.com/steam/apps/$appId/header.jpg",
    )
}
