package com.cloudgaminghub.app.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.CloudProviderEntry
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.HapticPreset
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val dbJson = Json { ignoreUnknownKeys = true }

@Entity(
    tableName = "games",
    indices = [
        Index(value = ["title"]),
        Index(value = ["normalizedTitle"]),
        Index(value = ["isFreeToPlay"]),
        Index(value = ["providerMask"]),
        Index(value = ["isFavorite"]),
        Index(value = ["lastPlayedEpochMs"]),
    ],
)
data class GameEntity(
    @PrimaryKey val id: String,
    val title: String,
    val normalizedTitle: String,
    val studio: String,
    val genre: String,
    val description: String,
    val primaryProviderId: String,
    val providerMask: Int,
    val providerEntriesJson: String,
    val isFreeToPlay: Boolean,
    val heroUrl: String,
    val logoUrl: String,
    val coverUrl: String,
    val altCoverUrlsJson: String,
    val selectedArtworkIndex: Int,
    val accentColorHex: Long,
    val resolutionLabel: String,
    val regionLabel: String,
    val steamAppId: Int?,
    val xboxBigId: String?,
    val estimatedPingMs: Int?,
    val playtimeMinutes: Int,
    val lastPlayedEpochMs: Long,
    val isFavorite: Boolean,
    val hapticPresetId: String,
    val userOverrodeProvider: Boolean = false,
    val userOverrodeHaptic: Boolean = false,
) {
    fun toDomain(): Game {
        val entries: List<CloudProviderEntry> = runCatching {
            dbJson.decodeFromString<List<CloudProviderEntry>>(providerEntriesJson)
        }.getOrDefault(emptyList())

        val altUrls: List<String> = runCatching {
            dbJson.decodeFromString<List<String>>(altCoverUrlsJson)
        }.getOrDefault(emptyList())

        val resolvedProvider = CloudProvider.fromId(primaryProviderId)
            ?: entries.firstNotNullOfOrNull { it.provider }
            ?: CloudProvider.XBOX_CLOUD

        return Game(
            id = id,
            title = title,
            normalizedTitle = normalizedTitle,
            studio = studio,
            genre = genre,
            description = description,
            primaryProvider = resolvedProvider,
            providerEntries = entries.ifEmpty {
                listOf(CloudProviderEntry(resolvedProvider.name, resolvedProvider.baseUrl, isFreeToPlay))
            },
            isFreeToPlay = isFreeToPlay,
            heroUrl = heroUrl,
            logoUrl = logoUrl,
            coverUrl = coverUrl,
            altCoverUrls = altUrls,
            selectedArtworkIndex = selectedArtworkIndex,
            accentColorHex = accentColorHex,
            resolutionLabel = resolutionLabel,
            regionLabel = regionLabel,
            steamAppId = steamAppId,
            xboxBigId = xboxBigId,
            estimatedPingMs = estimatedPingMs,
            playtimeMinutes = playtimeMinutes,
            lastPlayedEpochMs = lastPlayedEpochMs,
            isFavorite = isFavorite,
            hapticPreset = HapticPreset.fromId(hapticPresetId),
        )
    }

    companion object {
        fun encodeProviders(entries: List<CloudProviderEntry>): String = dbJson.encodeToString(entries)
        fun encodeList(list: List<String>): String = dbJson.encodeToString(list)
        fun computeProviderMask(entries: List<CloudProviderEntry>): Int {
            var mask = 0
            for (e in entries) {
                e.provider?.let { mask = mask or it.bitFlag }
            }
            return mask
        }
    }
}

@Entity(tableName = "controller_profiles")
data class ControllerProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val globalHapticStrength: Float,
    val triggerImpulseEnabled: Boolean,
    val triggerImpulseStrength: Float,
    val vibrationProfileId: String,
    val leftStickDeadzone: Float,
    val rightStickDeadzone: Float,
    val triggerSensitivity: Float,
    val invertAxes: Boolean,
    val audioToHapticsEnabled: Boolean,
    val audioCutoffHz: Float,
) {
    fun toDomain() = ControllerProfile(
        id = id,
        name = name,
        globalHapticStrength = globalHapticStrength,
        triggerImpulseEnabled = triggerImpulseEnabled,
        triggerImpulseStrength = triggerImpulseStrength,
        vibrationProfile = HapticPreset.fromId(vibrationProfileId),
        leftStickDeadzone = leftStickDeadzone,
        rightStickDeadzone = rightStickDeadzone,
        triggerSensitivity = triggerSensitivity,
        invertAxes = invertAxes,
        audioToHapticsEnabled = audioToHapticsEnabled,
        audioCutoffHz = audioCutoffHz,
    )

    companion object {
        fun fromDomain(profile: ControllerProfile) = ControllerProfileEntity(
            id = profile.id,
            name = profile.name,
            globalHapticStrength = profile.globalHapticStrength,
            triggerImpulseEnabled = profile.triggerImpulseEnabled,
            triggerImpulseStrength = profile.triggerImpulseStrength,
            vibrationProfileId = profile.vibrationProfile.name,
            leftStickDeadzone = profile.leftStickDeadzone,
            rightStickDeadzone = profile.rightStickDeadzone,
            triggerSensitivity = profile.triggerSensitivity,
            invertAxes = profile.invertAxes,
            audioToHapticsEnabled = profile.audioToHapticsEnabled,
            audioCutoffHz = profile.audioCutoffHz,
        )
    }
}
