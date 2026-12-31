package com.cloudgaminghub.app.feature.streaming

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WebRtcStatsParserTest {

    @Test
    fun parsesCompleteWebRtcStatsPayload() {
        val raw = """
            {
              "rttMs": 22.4,
              "jitterMs": 1.15,
              "packetsLost": 2,
              "packetsReceived": 998,
              "fps": 60.0,
              "frameWidth": 3840,
              "frameHeight": 2160,
              "bitrateMbps": 42.5,
              "codec": "video/AV1",
              "timestampMs": 1735660000000
            }
        """.trimIndent()

        val parsed = WebRtcStatsParser.parse(raw)
        assertNotNull(parsed)
        assertEquals(22, parsed!!.pingMs)
        assertEquals(1.15f, parsed.jitterMs!!, 0.01f)
        assertEquals(0.2f, parsed.packetLossPct!!, 0.01f)
        assertEquals(60, parsed.fps)
        assertEquals(3840, parsed.width)
        assertEquals(2160, parsed.height)
        assertEquals(42.5f, parsed.bitrateMbps!!, 0.01f)
        assertEquals("video/AV1", parsed.codec)
    }

    @Test
    fun handlesPartialAndEdgeValuesGracefully() {
        val parsed = WebRtcStatsParser.parse("""{"rttMs": -5, "packetsLost": 0, "packetsReceived": 0, "fps": 59.9}""")
        assertNotNull(parsed)
        assertNull(parsed!!.pingMs)
        assertEquals(0f, parsed.packetLossPct!!, 0.001f)
        assertEquals(59, parsed.fps)
        assertNull(parsed.width)
    }

    @Test
    fun returnsNullOnMalformedOrEmptyJson() {
        assertNull(WebRtcStatsParser.parse(""))
        assertNull(WebRtcStatsParser.parse("   "))
        assertNull(WebRtcStatsParser.parse("{not-valid-json"))
    }
}
