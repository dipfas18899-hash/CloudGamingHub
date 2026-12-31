package com.cloudgaminghub.app.core.data.search

import com.cloudgaminghub.app.core.data.model.Game
import kotlin.math.min

/**
 * Typo-tolerant FuzzySearchEngine combining:
 * 1. Normalized substring & token-prefix matching (strips ™ ® : ' - punctuation)
 * 2. Common gaming abbreviation aliases (e.g., cod, gta, fh5, gow, rdr2, cs2)
 * 3. Damerau-Levenshtein edit distance (1 edit for 4-6 chars, 2 edits for 7+ chars)
 */
object FuzzySearchEngine {
    private val stripRegex = Regex("""[™®©:'’\-_.,!?/\\()\[\]+&]+""")
    private val spaceRegex = Regex("""\s+""")

    private val aliases = mapOf(
        "cod" to listOf("call of duty"),
        "gta" to listOf("grand theft auto"),
        "fh5" to listOf("forza horizon 5"),
        "fh4" to listOf("forza horizon 4"),
        "rdr2" to listOf("red dead redemption 2"),
        "cs2" to listOf("counter strike 2"),
        "csgo" to listOf("counter strike"),
        "bg3" to listOf("baldur s gate 3", "baldurs gate 3"),
        "fc25" to listOf("ea sports fc 25", "fc 25"),
        "fc24" to listOf("ea sports fc 24", "fc 24"),
        "spiderman" to listOf("spider man"),
        "fornite" to listOf("fortnite"),
    )

    fun normalize(input: String): String =
        input.lowercase()
            .replace(stripRegex, " ")
            .replace(spaceRegex, " ")
            .trim()

    fun compact(input: String): String = normalize(input).replace(" ", "")

    fun search(games: List<Game>, rawQuery: String): List<Game> {
        val qNorm = normalize(rawQuery)
        if (qNorm.isEmpty()) return games
        val qCompact = qNorm.replace(" ", "")
        val qTokens = qNorm.split(" ").filter { it.isNotEmpty() }
        val expandedAliases = aliases[qCompact].orEmpty()

        val scored = ArrayList<Pair<Game, Int>>(games.size.coerceAtMost(256))
        for (game in games) {
            val score = scoreGame(game, qNorm, qCompact, qTokens, expandedAliases)
            if (score > 0) scored.add(game to score)
        }
        scored.sortWith(compareByDescending<Pair<Game, Int>> { it.second }.thenBy { it.first.title.lowercase() })
        return scored.map { it.first }
    }

    private fun scoreGame(
        game: Game,
        qNorm: String,
        qCompact: String,
        qTokens: List<String>,
        aliasTargets: List<String>,
    ): Int {
        val titleNorm = game.normalizedTitle.ifBlank { normalize(game.title) }
        val titleCompact = titleNorm.replace(" ", "")

        // Exact & prefix matches (highest priority)
        if (titleNorm == qNorm || titleCompact == qCompact) return 1000
        if (titleNorm.startsWith(qNorm) || titleCompact.startsWith(qCompact)) return 900
        if (aliasTargets.any { it in titleNorm }) return 850
        if (qNorm in titleNorm || qCompact in titleCompact) return 800

        // Multi-token match (e.g. "forza 5" -> "forza horizon 5")
        val titleTokens = titleNorm.split(" ").filter { it.isNotEmpty() }
        if (qTokens.size > 1 && qTokens.all { qt ->
                titleTokens.any { tt -> tt.startsWith(qt) || isFuzzyTokenMatch(qt, tt) }
            }
        ) {
            return 720
        }

        // Provider / studio / genre substring match
        if (game.genre.lowercase().contains(qNorm) ||
            game.studio.lowercase().contains(qNorm) ||
            game.availableProviders.any { it.displayName.lowercase().contains(qNorm) }
        ) {
            return 520
        }

        // Typo-tolerant Damerau-Levenshtein on full compact title or any single title token
        val maxDist = allowedEdits(qCompact.length)
        if (maxDist > 0) {
            val fullDist = damerauLevenshtein(qCompact, titleCompact, maxDist)
            if (fullDist <= maxDist) return 680 - fullDist * 40

            // Also compare against prefix of equal length for longer titles
            if (titleCompact.length > qCompact.length) {
                val prefixDist = damerauLevenshtein(qCompact, titleCompact.take(qCompact.length), maxDist)
                if (prefixDist <= maxDist) return 620 - prefixDist * 40
            }

            if (qTokens.size == 1) {
                val qt = qTokens[0]
                for (tt in titleTokens) {
                    val d = damerauLevenshtein(qt, tt, allowedEdits(qt.length))
                    if (d <= allowedEdits(qt.length)) return 640 - d * 40
                }
            }
        }
        return 0
    }

    private fun isFuzzyTokenMatch(queryToken: String, titleToken: String): Boolean {
        val max = allowedEdits(queryToken.length)
        if (max == 0) return queryToken == titleToken
        return damerauLevenshtein(queryToken, titleToken, max) <= max
    }

    fun allowedEdits(length: Int): Int = when {
        length <= 3 -> 0
        length <= 6 -> 1
        else -> 2
    }

    /**
     * Damerau-Levenshtein distance with early-exit cap.
     */
    fun damerauLevenshtein(a: String, b: String, maxAllowed: Int = Int.MAX_VALUE): Int {
        val lenA = a.length
        val lenB = b.length
        if (kotlin.math.abs(lenA - lenB) > maxAllowed) return maxAllowed + 1
        if (lenA == 0) return lenB
        if (lenB == 0) return lenA

        val dp = Array(lenA + 1) { IntArray(lenB + 1) }
        for (i in 0..lenA) dp[i][0] = i
        for (j in 0..lenB) dp[0][j] = j

        for (i in 1..lenA) {
            var rowMin = Int.MAX_VALUE
            for (j in 1..lenB) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var value = min(
                    min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                    dp[i - 1][j - 1] + cost,
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    value = min(value, dp[i - 2][j - 2] + 1)
                }
                dp[i][j] = value
                if (value < rowMin) rowMin = value
            }
            if (rowMin > maxAllowed) return maxAllowed + 1
        }
        return dp[lenA][lenB]
    }
}
