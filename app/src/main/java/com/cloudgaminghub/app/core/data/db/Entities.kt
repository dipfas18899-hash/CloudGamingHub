package com.cloudgaminghub.app.core.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.HapticPreset
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val dbJson = Json { ignoreUnknownKeys = true }

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val id: String,
    val title: String,
    val studio: String,
    val genre: String,
    val description: String,
    val primaryProviderId: String,
    val availableProvidersCsv: String,
    val launchUrlsJson: String,
    val packageName: String?,
    val heroUrl: String,
    val logoUrl: String,
    val coverUrl: String,
    val altCoverUrlsJson: String,
    val selectedArtworkIndex: Int,
    val accentColorHex: Long,
    val resolutionLabel: String,
    val regionLabel: String,
    val estimatedPingMs: Int?,
    val playtimeMinutes: Int,
    val lastPlayedEpochMs: Long,
    val isFavorite: Boolean,
    val isInstalled: Boolean,
    val hapticPresetId: String,
    val userOverrodeProvider: Boolean = false,
    val userOverrodeHaptic: Boolean = false,
) {
    fun toDomain(): Game {
        val providers = availableProvidersCsv.split(",")
            .mapNotNull { token -> token.trim().takeIf { it.isNotEmpty() }?.let(CloudProvider::fromId) }
            .distinct()
            .ifEmpty { listOf(CloudProvider.fromId(primaryProviderId)) }

        val urlsMap: Map<String, String> = runCatching {
            dbJson.decodeFromString<Map<String, String>>(launchUrlsJson)
        }.getOrDefault(emptyMap())

        val altUrls: List<String> = runCatching {
            dbJson.decodeFromString<List<String>>(altCoverUrlsJson)
        }.getOrDefault(emptyList())

        val resolvedProvider = CloudProvider.fromId(primaryProviderId)

        return Game(
            id = id,
            title = title,
            studio = studio,
            genre = genre,
            description = description,
            primaryProvider = resolvedProvider,
            availableProviders = providers,
            launchUrls = urlsMap.mapKeys { (k, _) -> CloudProvider.fromId(k) },
            packageName = packageName,
            heroUrl = heroUrl,
            logoUrl = logoUrl,
            coverUrl = coverUrl,
            altCoverUrls = altUrls,
            selectedArtworkIndex = selectedArtworkIndex,
            accentColorHex = accentColorHex,
            resolutionLabel = resolutionLabel,
            regionLabel = regionLabel,
            estimatedPingMs = estimatedPingMs,
            playtimeMinutes = playtimeMinutes,
            lastPlayedEpochMs = lastPlayedEpochMs,
            isFavorite = isFavorite,
            isInstalled = isInstalled,
            hapticPreset = HapticPreset.fromId(hapticPresetId),
        )
    }

    companion object {
        fun encodeUrls(map: Map<String, String>): String = dbJson.encodeToString(map)
        fun encodeList(list: List<String>): String = dbJson.encodeToString(list)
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
