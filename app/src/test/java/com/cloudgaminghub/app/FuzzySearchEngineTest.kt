package com.cloudgaminghub.app.core.data.search

import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.CloudProviderEntry
import com.cloudgaminghub.app.core.data.model.Game
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzySearchEngineTest {

    private fun game(id: String, title: String, prov: CloudProvider = CloudProvider.XBOX_CLOUD) = Game(
        id = id,
        title = title,
        normalizedTitle = FuzzySearchEngine.normalize(title),
        studio = "Studio",
        genre = "Action",
        description = "",
        primaryProvider = prov,
        providerEntries = listOf(CloudProviderEntry(prov.name, prov.baseUrl, isFreeToPlay = false)),
    )

    private val sampleCatalog = listOf(
        game("fortnite", "Fortnite"),
        game("forza-5", "Forza Horizon 5"),
        game("spider-man", "Marvel's Spider-Man Remastered", CloudProvider.ONEPLAY),
        game("warzone", "Call of Duty®: Warzone™", CloudProvider.GEFORCE_NOW),
        game("elden-ring", "Elden Ring", CloudProvider.ONEPLAY),
        game("cyberpunk", "Cyberpunk 2077®", CloudProvider.GEFORCE_NOW),
    )

    @Test
    fun matchesVoiceTypoForniteToFortnite() {
        val hits = FuzzySearchEngine.search(sampleCatalog, "fornite")
        assertTrue("Expected Fortnite in hits: ${hits.map { it.title }}", hits.isNotEmpty())
        assertEquals("Fortnite", hits.first().title)
    }

    @Test
    fun matchesMultiTokenAndAliases() {
        assertEquals("Forza Horizon 5", FuzzySearchEngine.search(sampleCatalog, "forza 5").first().title)
        assertEquals("Marvel's Spider-Man Remastered", FuzzySearchEngine.search(sampleCatalog, "spiderman").first().title)
        assertEquals("Call of Duty®: Warzone™", FuzzySearchEngine.search(sampleCatalog, "cod").first().title)
    }

    @Test
    fun matchesTwoEditsOnLongQueries() {
        val hits = FuzzySearchEngine.search(sampleCatalog, "cyberpuk")
        assertEquals("Cyberpunk 2077®", hits.first().title)
    }
}
