package com.cloudgaminghub.app.feature.controller

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.cloudgaminghub.app.core.data.controller.GuideDispatchResult
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus

/**
 * Optional lightweight Accessibility Service toggleable in Settings to catch
 * OEM-intercepted Home/Guide button (KEYCODE_BUTTON_MODE) at OS level, honoring
 * the user's GuideButtonMode (PLATFORM_FIRST vs APP_FIRST) cleanly.
 */
class OverlayAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BUTTON_MODE) return false
        val isStreaming = GamepadInputBus.isStreamingFullScreen && !GamepadInputBus.isQuickOverlayOpen
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val res = GamepadInputBus.guideRouter.onGuideDown(
                nowMs = System.currentTimeMillis(),
                mode = GamepadInputBus.activeGuideMode,
                isStreaming = isStreaming,
            )
            if (res == GuideDispatchResult.TOGGLE_APP_OVERLAY) {
                GamepadInputBus.emitOverlayToggle()
                return true
            }
        }
        return false
    }
}
