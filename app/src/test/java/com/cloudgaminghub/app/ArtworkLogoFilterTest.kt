package com.cloudgaminghub.app.core.data.artwork

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtworkLogoFilterTest {

    @Test
    fun rejectsGenericPlatformLogosAndPlaceholders() {
        assertFalse(ArtworkLogoFilter.isValidGameArtwork("https://images.nvidia.com/geforce-now/gfn_logo.png"))
        assertFalse(ArtworkLogoFilter.isValidGameArtwork("https://cdn.example.com/xbox_logo.webp"))
        assertFalse(ArtworkLogoFilter.isValidGameArtwork("https://jiogames.com/assets/logo.svg"))
        assertFalse(ArtworkLogoFilter.isValidGameArtwork("https://cdn.oneplay.in/oneplay_logo.png"))
        assertFalse(ArtworkLogoFilter.isValidGameArtwork("https://example.com/placeholder_cover.jpg"))
        assertFalse(ArtworkLogoFilter.isValidGameArtwork("https://example.com/default_avatar.png"))
    }

    @Test
    fun acceptsCleanOfficialGameArtworkUrlsAndNormalizesProtocol() {
        assertTrue(ArtworkLogoFilter.isValidGameArtwork("https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1551360/library_hero.jpg"))
        assertTrue(ArtworkLogoFilter.isValidGameArtwork("https://cdn.jiogames.com/Webg_icons/PureFarming2018_Poster.webp"))
        assertEquals(
            "https://store-images.s-microsoft.com/image/apps.123.jpg",
            ArtworkLogoFilter.normalizeHttpsUrl("//store-images.s-microsoft.com/image/apps.123.jpg"),
        )
    }
}
