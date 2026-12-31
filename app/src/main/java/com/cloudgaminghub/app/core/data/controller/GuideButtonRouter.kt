package com.cloudgaminghub.app.core.data.controller

import com.cloudgaminghub.app.core.data.model.GuideButtonMode

enum class GuideDispatchResult {
    /** Do NOT intercept — forward KEYCODE_BUTTON_MODE directly to WebView / Xbox Guide */
    PASS_TO_PLATFORM,
    /** Consume and toggle Cloud Gaming Hub Quick Overlay */
    TOGGLE_APP_OVERLAY,
    /** Wait briefly for double-tap / long-press disambiguation */
    PENDING,
}

/**
 * Pure JVM router governing Home/Guide button (KEYCODE_BUTTON_MODE) behavior:
 * - PLATFORM_FIRST (default for Xbox Cloud): single tap passes through to Xbox's internal Guide;
 *   long-press (600ms), double-tap (<=350ms), or View+Menu combo opens Quick Overlay.
 * - APP_FIRST: single tap opens Quick Overlay immediately; long-press sends synthetic Guide pulse.
 */
class GuideButtonRouter(
    var longPressThresholdMs: Long = 600L,
    var doubleTapWindowMs: Long = 350L,
) {
    private var pressDownTimestampMs: Long = -1L
    private var lastTapUpTimestampMs: Long = -1L
    private var longPressTriggered: Boolean = false

    fun reset() {
        pressDownTimestampMs = -1L
        lastTapUpTimestampMs = -1L
        longPressTriggered = false
    }

    fun onGuideDown(nowMs: Long, mode: GuideButtonMode, isStreaming: Boolean): GuideDispatchResult {
        pressDownTimestampMs = nowMs
        longPressTriggered = false
        if (!isStreaming) {
            return GuideDispatchResult.TOGGLE_APP_OVERLAY
        }
        return when (mode) {
            GuideButtonMode.APP_FIRST -> GuideDispatchResult.TOGGLE_APP_OVERLAY
            GuideButtonMode.PLATFORM_FIRST -> {
                if (lastTapUpTimestampMs > 0L && (nowMs - lastTapUpTimestampMs) <= doubleTapWindowMs) {
                    lastTapUpTimestampMs = -1L
                    longPressTriggered = true
                    GuideDispatchResult.TOGGLE_APP_OVERLAY
                } else {
                    GuideDispatchResult.PENDING
                }
            }
        }
    }

    fun onGuideTick(nowMs: Long, mode: GuideButtonMode, isStreaming: Boolean): GuideDispatchResult {
        if (!isStreaming || pressDownTimestampMs <= 0L || longPressTriggered) return GuideDispatchResult.PENDING
        if ((nowMs - pressDownTimestampMs) >= longPressThresholdMs) {
            longPressTriggered = true
            return when (mode) {
                GuideButtonMode.PLATFORM_FIRST -> GuideDispatchResult.TOGGLE_APP_OVERLAY
                GuideButtonMode.APP_FIRST -> GuideDispatchResult.PASS_TO_PLATFORM
            }
        }
        return GuideDispatchResult.PENDING
    }

    fun onGuideUp(nowMs: Long, mode: GuideButtonMode, isStreaming: Boolean): GuideDispatchResult {
        if (pressDownTimestampMs <= 0L) return GuideDispatchResult.PENDING
        val heldMs = nowMs - pressDownTimestampMs
        val wasLong = longPressTriggered
        pressDownTimestampMs = -1L
        longPressTriggered = false

        if (!isStreaming) return GuideDispatchResult.PENDING
        if (wasLong) return GuideDispatchResult.PENDING

        return when (mode) {
            GuideButtonMode.APP_FIRST -> GuideDispatchResult.PENDING
            GuideButtonMode.PLATFORM_FIRST -> {
                if (heldMs >= longPressThresholdMs) {
                    GuideDispatchResult.TOGGLE_APP_OVERLAY
                } else {
                    lastTapUpTimestampMs = nowMs
                    GuideDispatchResult.PASS_TO_PLATFORM
                }
            }
        }
    }

    fun onViewMenuCombo(): GuideDispatchResult = GuideDispatchResult.TOGGLE_APP_OVERLAY
}
