package com.cloudgaminghub.app.feature.controller

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus

/**
 * Optional lightweight Accessibility Service toggleable in Settings to catch
 * OEM-intercepted Home/Guide button (KEYCODE_BUTTON_MODE) at OS level.
 * Strictly leaves KEYCODE_BUTTON_START untouched for games.
 */
class OverlayAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BUTTON_MODE &&
            event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0
        ) {
            GamepadInputBus.emitOverlayToggle()
            return true
        }
        return false
    }
}
