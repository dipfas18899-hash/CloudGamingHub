package com.cloudgaminghub.app.core.data.network

import org.junit.Assert.assertEquals
import org.junit.Test

class WifiStandardClassifierTest {

    @Test
    fun classifiesWifi7OnAnyBand() {
        assertEquals("Wi-Fi 7", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11BE, 5180))
        assertEquals("Wi-Fi 7", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11BE, 6175))
    }

    @Test
    fun distinguishesWifi6EAndWifi6ByFrequency() {
        assertEquals("Wi-Fi 6E", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11AX, 5925))
        assertEquals("Wi-Fi 6E", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11AX, 6415))
        assertEquals("Wi-Fi 6", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11AX, 5180))
        assertEquals("Wi-Fi 6", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11AX, 2412))
    }

    @Test
    fun classifiesLegacyStandardsCorrectly() {
        assertEquals("Wi-Fi 5", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11AC, 5745))
        assertEquals("Wi-Fi 4", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_11N, 2437))
        assertEquals("Wi-Fi 6E", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_UNKNOWN, 5955))
        assertEquals("Wi-Fi", WifiStandardClassifier.classifyWifiStandard(WifiStandardClassifier.STANDARD_UNKNOWN, null))
    }

    @Test
    fun formatsFrequencyBandsAndComputesJitter() {
        assertEquals("6 GHz", WifiStandardClassifier.frequencyBandLabel(6115))
        assertEquals("5 GHz", WifiStandardClassifier.frequencyBandLabel(5220))
        assertEquals("2.4 GHz", WifiStandardClassifier.frequencyBandLabel(2462))
        assertEquals("--", WifiStandardClassifier.frequencyBandLabel(null))

        val jitter = WifiStandardClassifier.calculateJitterMs(listOf(22, 24, 21, 23))
        assertEquals((2f + 3f + 2f) / 3f, jitter, 0.01f)
        assertEquals(0f, WifiStandardClassifier.calculateJitterMs(listOf(22)), 0.001f)
    }
}
