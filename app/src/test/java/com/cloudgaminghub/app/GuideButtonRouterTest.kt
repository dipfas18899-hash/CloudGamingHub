package com.cloudgaminghub.app.core.data.controller

import com.cloudgaminghub.app.core.data.model.GuideButtonMode
import org.junit.Assert.assertEquals
import org.junit.Test

class GuideButtonRouterTest {

    @Test
    fun platformFirstSingleTapPassesThroughToXboxGuide() {
        val router = GuideButtonRouter(longPressThresholdMs = 600L, doubleTapWindowMs = 350L)
        assertEquals(GuideDispatchResult.PENDING, router.onGuideDown(1000L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true))
        assertEquals(GuideDispatchResult.PASS_TO_PLATFORM, router.onGuideUp(1120L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true))
    }

    @Test
    fun platformFirstLongPressOpensQuickOverlay() {
        val router = GuideButtonRouter(longPressThresholdMs = 600L, doubleTapWindowMs = 350L)
        assertEquals(GuideDispatchResult.PENDING, router.onGuideDown(1000L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true))
        assertEquals(GuideDispatchResult.TOGGLE_APP_OVERLAY, router.onGuideTick(1650L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true))
    }

    @Test
    fun platformFirstDoubleTapOpensQuickOverlay() {
        val router = GuideButtonRouter(longPressThresholdMs = 600L, doubleTapWindowMs = 350L)
        router.onGuideDown(1000L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true)
        assertEquals(GuideDispatchResult.PASS_TO_PLATFORM, router.onGuideUp(1100L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true))
        assertEquals(GuideDispatchResult.TOGGLE_APP_OVERLAY, router.onGuideDown(1300L, GuideButtonMode.PLATFORM_FIRST, isStreaming = true))
    }

    @Test
    fun appFirstTapOpensOverlayAndLongPressSendsPlatformGuidePulse() {
        val router = GuideButtonRouter(longPressThresholdMs = 600L, doubleTapWindowMs = 350L)
        assertEquals(GuideDispatchResult.TOGGLE_APP_OVERLAY, router.onGuideDown(1000L, GuideButtonMode.APP_FIRST, isStreaming = true))
        assertEquals(GuideDispatchResult.PASS_TO_PLATFORM, router.onGuideTick(1650L, GuideButtonMode.APP_FIRST, isStreaming = true))
        assertEquals(GuideDispatchResult.TOGGLE_APP_OVERLAY, router.onViewMenuCombo())
    }
}
