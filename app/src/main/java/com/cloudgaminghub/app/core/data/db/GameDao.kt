package com.cloudgaminghub.app.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {
    @Query("SELECT * FROM games ORDER BY lastPlayedEpochMs DESC, isFreeToPlay DESC, title ASC")
    fun observeAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games")
    suspend fun getAllGamesSnapshot(): List<GameEntity>

    @Query("SELECT * FROM games WHERE id = :id LIMIT 1")
    suspend fun getGameById(id: String): GameEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGames(games: List<GameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGame(game: GameEntity)

    @Query("DELETE FROM games")
    suspend fun clearAllGames()

    @Query("UPDATE games SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE games SET primaryProviderId = :providerId, userOverrodeProvider = 1 WHERE id = :id")
    suspend fun setProvider(id: String, providerId: String)

    @Query("UPDATE games SET hapticPresetId = :presetId, userOverrodeHaptic = 1 WHERE id = :id")
    suspend fun setHapticPreset(id: String, presetId: String)

    @Query("UPDATE games SET selectedArtworkIndex = :index WHERE id = :id")
    suspend fun setSelectedArtworkIndex(id: String, index: Int)

    @Query("UPDATE games SET lastPlayedEpochMs = :timestampMs, playtimeMinutes = playtimeMinutes + :addedMinutes WHERE id = :id")
    suspend fun recordSession(id: String, timestampMs: Long, addedMinutes: Int)

    @Query("UPDATE games SET heroUrl = :heroUrl, logoUrl = :logoUrl, coverUrl = :coverUrl, altCoverUrlsJson = :altCoverUrlsJson WHERE id = :id")
    suspend fun updateArtwork(
        id: String,
        heroUrl: String,
        logoUrl: String,
        coverUrl: String,
        altCoverUrlsJson: String,
    )

    @Query("UPDATE games SET estimatedPingMs = :pingMs")
    suspend fun updateCloudEstimatedPing(pingMs: Int?)

    @Query("SELECT COUNT(*) FROM games")
    suspend fun countGames(): Int
}

@Dao
interface ControllerProfileDao {
    @Query("SELECT * FROM controller_profiles ORDER BY name ASC")
    fun observeProfiles(): Flow<List<ControllerProfileEntity>>

    @Query("SELECT * FROM controller_profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): ControllerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ControllerProfileEntity)
}
