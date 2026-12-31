package com.cloudgaminghub.app.core.data.catalog

import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.CloudProviderEntry
import com.cloudgaminghub.app.core.data.model.Game
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogFreeFilterTest {

    @Test
    fun verifiesPerPlatformFreeFilteringAndCloudOnlyProviders() {
        val fortnite = Game(
            id = "fortnite",
            title = "Fortnite",
            studio = "Epic Games",
            genre = "Shooter",
            description = "",
            primaryProvider = CloudProvider.XBOX_CLOUD,
            providerEntries = listOf(
                CloudProviderEntry("XBOX_CLOUD", "https://www.xbox.com/en-IN/play/launch/fortnite/BT5P2X999VH2", isFreeToPlay = true, tierLabel = "FREE"),
                CloudProviderEntry("GEFORCE_NOW", "https://play.geforcenow.com", isFreeToPlay = true, tierLabel = "FREE"),
            ),
            isFreeToPlay = true,
        )

        val forza = Game(
            id = "forza-horizon-5",
            title = "Forza Horizon 5",
            studio = "Playground Games",
            genre = "Racing",
            description = "",
            primaryProvider = CloudProvider.XBOX_CLOUD,
            providerEntries = listOf(
                CloudProviderEntry("XBOX_CLOUD", "https://www.xbox.com/en-IN/play/launch/forza-horizon-5/9NKX70BBCDRN", isFreeToPlay = false, tierLabel = "GAME_PASS"),
            ),
            isFreeToPlay = false,
        )

        assertTrue(fortnite.isFreeOn(CloudProvider.XBOX_CLOUD))
        assertTrue(fortnite.isFreeOn(CloudProvider.GEFORCE_NOW))
        assertFalse(fortnite.isFreeOn(CloudProvider.JIOGAMES))
        assertFalse(forza.isFreeOn(CloudProvider.XBOX_CLOUD))

        // Verify CloudProvider contains strictly the 4 cloud platforms (no NATIVE_ANDROID)
        val providerNames = CloudProvider.entries.map { it.name }.toSet()
        assertFalse("NATIVE_ANDROID" in providerNames)
        assertTrue(providerNames == setOf("XBOX_CLOUD", "GEFORCE_NOW", "JIOGAMES", "ONEPLAY"))
    }
}
