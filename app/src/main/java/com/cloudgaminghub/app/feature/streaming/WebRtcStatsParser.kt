package com.cloudgaminghub.app.feature.streaming

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class WebRtcStatsPayload(
    val rttMs: Double? = null,
    val jitterMs: Double? = null,
    val packetsLost: Long? = null,
    val packetsReceived: Long? = null,
    val fps: Double? = null,
    val frameWidth: Int? = null,
    val frameHeight: Int? = null,
    val bitrateMbps: Double? = null,
    val codec: String? = null,
    val timestampMs: Long = 0L,
)

data class ParsedWebRtcStats(
    val pingMs: Int? = null,
    val jitterMs: Float? = null,
    val packetLossPct: Float? = null,
    val fps: Int? = null,
    val width: Int? = null,
    val height: Int? = null,
    val bitrateMbps: Float? = null,
    val codec: String? = null,
    val timestampMs: Long = 0L,
)

/**
 * Pure Kotlin parser for RTCPeerConnection.getStats() bridge JSON payloads (JVM unit-testable).
 */
object WebRtcStatsParser {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(rawJson: String): ParsedWebRtcStats? {
        if (rawJson.isBlank()) return null
        val payload = runCatching {
            json.decodeFromString<WebRtcStatsPayload>(rawJson)
        }.getOrNull() ?: return null

        val lossPct = if (payload.packetsLost != null && payload.packetsReceived != null) {
            val total = payload.packetsLost + payload.packetsReceived
            if (total > 0L) {
                ((payload.packetsLost.toFloat() / total.toFloat()) * 100f).coerceIn(0f, 100f)
            } else {
                0f
            }
        } else {
            null
        }

        return ParsedWebRtcStats(
            pingMs = payload.rttMs?.takeIf { it >= 0.0 }?.toInt(),
            jitterMs = payload.jitterMs?.takeIf { it >= 0.0 }?.toFloat(),
            packetLossPct = lossPct,
            fps = payload.fps?.takeIf { it >= 0.0 }?.toInt(),
            width = payload.frameWidth?.takeIf { it > 0 },
            height = payload.frameHeight?.takeIf { it > 0 },
            bitrateMbps = payload.bitrateMbps?.takeIf { it >= 0.0 }?.toFloat(),
            codec = payload.codec?.takeIf { it.isNotBlank() },
            timestampMs = payload.timestampMs,
        )
    }
}
