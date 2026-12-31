package com.cloudgaminghub.app.feature.controller

import kotlin.math.PI
import kotlin.math.sqrt

data class MotorDrive(
    val leftHeavy: Float,
    val rightFine: Float,
)

/**
 * Pure JVM DSP filter for Audio-to-Haptics synthesis:
 * Applies a single-pole RC low-pass filter (default 120Hz cutoff) to PCM 16-bit mono/stereo audio
 * and maps bass RMS energy to dual-motor intensities (Left Heavy + Right Fine).
 */
class AudioHapticsFilter(
    private val sampleRateHz: Float = 48_000f,
    cutoffHz: Float = 120f,
    private val noiseFloor: Float = 0.035f,
) {
    private var alpha: Float = computeAlpha(sampleRateHz, cutoffHz)
    private var prevLowPass: Float = 0f

    fun updateCutoff(cutoffHz: Float) {
        alpha = computeAlpha(sampleRateHz, cutoffHz.coerceIn(40f, 300f))
    }

    fun reset() {
        prevLowPass = 0f
    }

    /**
     * Filters a block of normalized PCM samples in [-1f, 1f] and returns dual-motor drive levels.
     */
    fun processBlock(
        samples: FloatArray,
        globalStrength: Float = 1f,
        heavyWeight: Float = 0.85f,
        fineWeight: Float = 0.60f,
    ): MotorDrive {
        if (samples.isEmpty()) return MotorDrive(0f, 0f)

        var sumSqLow = 0.0
        var sumSqHigh = 0.0
        for (sample in samples) {
            val clamped = sample.coerceIn(-1f, 1f)
            val low = prevLowPass + alpha * (clamped - prevLowPass)
            prevLowPass = low
            val high = clamped - low
            sumSqLow += (low * low).toDouble()
            sumSqHigh += (high * high).toDouble()
        }

        val rmsLow = sqrt(sumSqLow / samples.size).toFloat()
        val rmsHigh = sqrt(sumSqHigh / samples.size).toFloat()

        val bassEnvelope = normalizeEnvelope(rmsLow, noiseFloor, gain = 3.2f)
        val transientEnvelope = normalizeEnvelope(rmsHigh, noiseFloor * 1.4f, gain = 2.0f)
        val scale = globalStrength.coerceIn(0f, 1f)

        val leftHeavy = (bassEnvelope * heavyWeight * scale).coerceIn(0f, 1f)
        val rightFine = ((bassEnvelope * 0.45f + transientEnvelope * 0.55f) * fineWeight * scale).coerceIn(0f, 1f)
        return MotorDrive(leftHeavy = leftHeavy, rightFine = rightFine)
    }

    /**
     * Converts raw 16-bit signed PCM buffer into normalized [-1f, 1f] floats and processes it.
     */
    fun processPcm16(
        pcm: ShortArray,
        count: Int = pcm.size,
        globalStrength: Float = 1f,
        heavyWeight: Float = 0.85f,
        fineWeight: Float = 0.60f,
    ): MotorDrive {
        if (count <= 0) return MotorDrive(0f, 0f)
        val norm = FloatArray(count) { i -> pcm[i] / 32768f }
        return processBlock(norm, globalStrength, heavyWeight, fineWeight)
    }

    private fun normalizeEnvelope(rms: Float, floor: Float, gain: Float): Float {
        if (rms <= floor) return 0f
        return ((rms - floor) * gain).coerceIn(0f, 1f)
    }

    companion object {
        fun computeAlpha(sampleRateHz: Float, cutoffHz: Float): Float {
            val dt = 1f / sampleRateHz.coerceAtLeast(8000f)
            val rc = 1f / (2f * PI.toFloat() * cutoffHz.coerceAtLeast(20f))
            return (dt / (rc + dt)).coerceIn(0.001f, 1f)
        }
    }
}
