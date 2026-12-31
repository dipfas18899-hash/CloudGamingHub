package com.cloudgaminghub.app.feature.controller

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class AudioHapticsFilterTest {

    private fun generateSine(freqHz: Float, amplitude: Float, sampleRateHz: Float = 48_000f, count: Int = 4096): FloatArray =
        FloatArray(count) { i ->
            (sin(2.0 * PI * freqHz * i / sampleRateHz) * amplitude).toFloat()
        }

    @Test
    fun silenceBelowNoiseFloorOutputsZero() {
        val filter = AudioHapticsFilter(sampleRateHz = 48_000f, cutoffHz = 120f)
        val quiet = generateSine(freqHz = 60f, amplitude = 0.01f)
        val drive = filter.processBlock(quiet)
        assertEquals(0f, drive.leftHeavy, 0.001f)
        assertEquals(0f, drive.rightFine, 0.001f)
    }

    @Test
    fun sub120HzBassProducesStrongerHeavyMotorThanHighFrequencyTreble() {
        val bassFilter = AudioHapticsFilter(sampleRateHz = 48_000f, cutoffHz = 120f)
        val trebleFilter = AudioHapticsFilter(sampleRateHz = 48_000f, cutoffHz = 120f)

        val bass = generateSine(freqHz = 60f, amplitude = 0.75f)
        val treble = generateSine(freqHz = 2400f, amplitude = 0.75f)

        val bassDrive = bassFilter.processBlock(bass, globalStrength = 1f)
        val trebleDrive = trebleFilter.processBlock(treble, globalStrength = 1f)

        assertTrue("Expected bass heavy motor (${bassDrive.leftHeavy}) > 0.35", bassDrive.leftHeavy > 0.35f)
        assertTrue(
            "Expected bass heavy motor (${bassDrive.leftHeavy}) >> treble (${trebleDrive.leftHeavy})",
            bassDrive.leftHeavy > trebleDrive.leftHeavy * 3f,
        )
    }

    @Test
    fun globalStrengthScalesPcm16OutputLinearly() {
        val sample = generateSine(freqHz = 70f, amplitude = 0.6f, count = 2048)
        val pcm = ShortArray(sample.size) { i -> (sample[i] * 32767f).toInt().toShort() }

        val full = AudioHapticsFilter().processPcm16(pcm, globalStrength = 1.0f)
        val half = AudioHapticsFilter().processPcm16(pcm, globalStrength = 0.5f)
        assertEquals(full.leftHeavy * 0.5f, half.leftHeavy, 0.02f)
        assertEquals(full.rightFine * 0.5f, half.rightFine, 0.02f)
    }
}
