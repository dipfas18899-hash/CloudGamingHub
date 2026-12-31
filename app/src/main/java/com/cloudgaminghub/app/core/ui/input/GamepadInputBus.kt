package com.cloudgaminghub.app.core.ui.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.cloudgaminghub.app.core.data.controller.ActiveControllerRepository
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.controller.GuideButtonRouter
import com.cloudgaminghub.app.core.data.controller.GuideDispatchResult
import com.cloudgaminghub.app.core.data.model.GuideButtonMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class GamepadAction {
    DPAD_UP,
    DPAD_DOWN,
    DPAD_LEFT,
    DPAD_RIGHT,
    CONFIRM_A,
    BACK_B,
    OPTIONS_X,
    SEARCH_Y,
    TAB_PREV_LB,
    TAB_NEXT_RB,
    SHELF_PREV_L2,
    SHELF_NEXT_R2,
    TOGGLE_QUICK_OVERLAY,
    SEND_PLATFORM_GUIDE_PULSE,
}

/**
 * Centralized X-Input gamepad bus powering BOTH Compose focus navigation AND streaming passthrough.
 *
 * Strict Invariants:
 * - Reads & writes single-source-of-truth state via [ActiveControllerRepository] (never guesses USB).
 * - Uses [GuideButtonRouter] supporting PLATFORM_FIRST (single tap -> Xbox Guide; long/double/View+Menu -> Quick Overlay)
 *   and APP_FIRST (single tap -> Quick Overlay; long-press / Quick Overlay action -> synthetic Guide pulse).
 * - NEVER consumes KEYCODE_BUTTON_START alone so games always open their own pause menu.
 * - Converts Left Analog Stick (AXIS_X/Y) & D-Pad Hat (AXIS_HAT_X/Y) with crisp 240ms initial / 110ms repeat timing.
 */
object GamepadInputBus {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _actions = MutableSharedFlow<GamepadAction>(extraBufferCapacity = 64)
    val actions: SharedFlow<GamepadAction> = _actions.asSharedFlow()

    private val fallbackState = MutableStateFlow(ActiveControllerState())
    var controllerRepo: ActiveControllerRepository? = null

    val state: StateFlow<ActiveControllerState>
        get() = controllerRepo?.state ?: fallbackState

    val guideRouter = GuideButtonRouter()

    var onMicroHaptic: (() -> Unit)? = null
    var onTriggerValuesChanged: ((left: Float, right: Float) -> Unit)? = null
    var onSendFocusDirection: ((GamepadAction) -> Boolean)? = null
    var isStreamingFullScreen: Boolean = false
    var isQuickOverlayOpen: Boolean = false
    var activeGuideMode: GuideButtonMode = GuideButtonMode.PLATFORM_FIRST

    private var selectHeld = false
    private var startHeld = false
    private var lastTriggerPulseL2 = false
    private var lastTriggerPulseR2 = false
    private var lastMotionTimestampNs = 0L
    private var longPressJob: Job? = null

    // Crisp stick/hat repeat tracker (240ms initial delay, 110ms continuous repeat)
    private var heldStickAction: GamepadAction? = null
    private var stickRepeatJob: Job? = null

    fun emitOverlayToggle() {
        _actions.tryEmit(GamepadAction.TOGGLE_QUICK_OVERLAY)
        onMicroHaptic?.invoke()
    }

    fun emitPlatformGuidePulse() {
        _actions.tryEmit(GamepadAction.SEND_PLATFORM_GUIDE_PULSE)
    }

    fun emitAction(action: GamepadAction) {
        _actions.tryEmit(action)
    }

    fun updateMotorLevels(leftHeavy: Float, rightFine: Float, impulseActive: Boolean = false) {
        controllerRepo?.updateMotorLevels(leftHeavy, rightFine, impulseActive)
    }

    fun refreshConnectedControllers() {
        controllerRepo?.refresh()
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val keyCode = event.keyCode
        val isDown = event.action == KeyEvent.ACTION_DOWN
        val isUp = event.action == KeyEvent.ACTION_UP

        if (isDown || isUp) {
            controllerRepo?.updateButton(keyCode, isDown, event.deviceId)
        }

        if (isDown) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) selectHeld = true
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) startHeld = true

            // Fallback chord: SELECT/VIEW + START/MENU together ALWAYS opens Quick Overlay
            if (selectHeld && startHeld && event.repeatCount == 0 &&
                (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_BUTTON_START)
            ) {
                emitOverlayToggle()
                return true
            }

            // Guide / Home button (KEYCODE_BUTTON_MODE) routed via GuideButtonRouter
            if (keyCode == KeyEvent.KEYCODE_BUTTON_MODE && event.repeatCount == 0) {
                val now = System.currentTimeMillis()
                val res = guideRouter.onGuideDown(
                    nowMs = now,
                    mode = activeGuideMode,
                    isStreaming = isStreamingFullScreen && !isQuickOverlayOpen,
                )
                return when (res) {
                    GuideDispatchResult.TOGGLE_APP_OVERLAY -> {
                        emitOverlayToggle()
                        true
                    }
                    GuideDispatchResult.PASS_TO_PLATFORM -> false
                    GuideDispatchResult.PENDING -> {
                        // Start 600ms long-press watcher while passing short taps cleanly on UP
                        longPressJob?.cancel()
                        longPressJob = scope.launch {
                            delay(guideRouter.longPressThresholdMs)
                            val tickRes = guideRouter.onGuideTick(
                                nowMs = System.currentTimeMillis(),
                                mode = activeGuideMode,
                                isStreaming = isStreamingFullScreen && !isQuickOverlayOpen,
                            )
                            if (tickRes == GuideDispatchResult.TOGGLE_APP_OVERLAY) {
                                emitOverlayToggle()
                            } else if (tickRes == GuideDispatchResult.PASS_TO_PLATFORM) {
                                emitPlatformGuidePulse()
                            }
                        }
                        true
                    }
                }
            }

            // STRICT INVARIANT: Never consume Menu/Start alone so games open their own pause menu
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) {
                return false
            }

            // When streaming full-screen and Quick Overlay is closed, forward inputs straight to WebView
            if (isStreamingFullScreen && !isQuickOverlayOpen) {
                return false
            }

            val isRepeatAllowed = keyCode in setOf(
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
            )
            if (event.repeatCount > 0 && !isRepeatAllowed) {
                return false
            }

            // Intercept global shortcut face/bumper buttons; let D-Pad + A/B work directly with Compose Focus!
            val action = when (keyCode) {
                KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> GamepadAction.BACK_B
                KeyEvent.KEYCODE_BUTTON_X -> GamepadAction.OPTIONS_X
                KeyEvent.KEYCODE_BUTTON_Y -> GamepadAction.SEARCH_Y
                KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.TAB_PREV_LB
                KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.TAB_NEXT_RB
                KeyEvent.KEYCODE_BUTTON_L2 -> GamepadAction.SHELF_PREV_L2
                KeyEvent.KEYCODE_BUTTON_R2 -> GamepadAction.SHELF_NEXT_R2
                KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.DPAD_UP
                KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DPAD_DOWN
                KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.DPAD_LEFT
                KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.DPAD_RIGHT
                KeyEvent.KEYCODE_BUTTON_A -> GamepadAction.CONFIRM_A
                else -> null
            } ?: return false

            if (action in setOf(GamepadAction.DPAD_UP, GamepadAction.DPAD_DOWN, GamepadAction.DPAD_LEFT, GamepadAction.DPAD_RIGHT)) {
                // Allow focused sliders/controls to intercept horizontal keys FIRST via onPreviewKeyEvent,
                // otherwise dispatch real Compose FocusManager moveFocus with dead-focus recovery!
                val handled = onSendFocusDirection?.invoke(action) ?: false
                if (handled) {
                    onMicroHaptic?.invoke()
                    return true
                }
                return false
            }

            if (action == GamepadAction.CONFIRM_A) {
                // Let focused Compose node handle A activation if available, else emit action
                _actions.tryEmit(action)
                return false
            }

            _actions.tryEmit(action)
            onMicroHaptic?.invoke()
            return true
        } else if (isUp) {
            if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) selectHeld = false
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) startHeld = false

            if (keyCode == KeyEvent.KEYCODE_BUTTON_MODE) {
                longPressJob?.cancel()
                val res = guideRouter.onGuideUp(
                    nowMs = System.currentTimeMillis(),
                    mode = activeGuideMode,
                    isStreaming = isStreamingFullScreen && !isQuickOverlayOpen,
                )
                return when (res) {
                    GuideDispatchResult.PASS_TO_PLATFORM -> {
                        // Emit synthetic HTML5 Guide pulse (buttons[16]) so Xbox Guide ALWAYS opens!
                        emitPlatformGuidePulse()
                        true
                    }
                    GuideDispatchResult.TOGGLE_APP_OVERLAY -> {
                        emitOverlayToggle()
                        true
                    }
                    GuideDispatchResult.PENDING -> false
                }
            }
        }
        return false
    }

    fun handleMotionEvent(
        event: MotionEvent,
        leftDeadzone: Float = 0.08f,
        rightDeadzone: Float = 0.08f,
        invertAxes: Boolean = false,
    ): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK &&
            (event.source and InputDevice.SOURCE_GAMEPAD) != InputDevice.SOURCE_GAMEPAD
        ) {
            return false
        }

        val nowNs = event.eventTime * 1_000_000L
        val pollMs = if (lastMotionTimestampNs in 1 until nowNs) {
            val diffMs = ((nowNs - lastMotionTimestampNs) / 1_000_000L).toInt()
            if (diffMs in 1..250) diffMs else state.value.pollingRateMs
        } else {
            state.value.pollingRateMs
        }
        lastMotionTimestampNs = nowNs

        val rawLx = event.getAxisValue(MotionEvent.AXIS_X)
        val rawLy = event.getAxisValue(MotionEvent.AXIS_Y)
        val rawRx = event.getAxisValue(MotionEvent.AXIS_Z)
        val rawRy = event.getAxisValue(MotionEvent.AXIS_RZ)
        val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
            .coerceAtLeast(event.getAxisValue(MotionEvent.AXIS_BRAKE))
            .coerceIn(0f, 1f)
        val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)
            .coerceAtLeast(event.getAxisValue(MotionEvent.AXIS_GAS))
            .coerceIn(0f, 1f)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X).toInt()
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y).toInt()

        val lx = applyDeadzone(rawLx, leftDeadzone)
        val ly = applyDeadzone(if (invertAxes) -rawLy else rawLy, leftDeadzone)
        val rx = applyDeadzone(rawRx, rightDeadzone)
        val ry = applyDeadzone(if (invertAxes) -rawRy else rawRy, rightDeadzone)

        controllerRepo?.updateMotion(
            deviceId = event.deviceId,
            lx = lx,
            ly = ly,
            rx = rx,
            ry = ry,
            lt = lt,
            rt = rt,
            hatX = hatX,
            hatY = hatY,
            pollMs = pollMs,
        )

        onTriggerValuesChanged?.invoke(lt, rt)

        // When streaming full-screen without Quick Overlay open, forward motion straight to WebView
        if (isStreamingFullScreen && !isQuickOverlayOpen) {
            cancelStickRepeat()
            return false
        }

        // Convert Hat Switch & Left Stick (0.35f UI deadzone) to crisp Compose Focus Navigation
        val uiThreshold = 0.35f
        val desired = when {
            hatX < 0 || rawLx < -uiThreshold -> GamepadAction.DPAD_LEFT
            hatX > 0 || rawLx > uiThreshold -> GamepadAction.DPAD_RIGHT
            hatY < 0 || rawLy < -uiThreshold -> GamepadAction.DPAD_UP
            hatY > 0 || rawLy > uiThreshold -> GamepadAction.DPAD_DOWN
            else -> null
        }

        if (desired != heldStickAction) {
            cancelStickRepeat()
            heldStickAction = desired
            if (desired != null) {
                dispatchNavStep(desired)
                stickRepeatJob = scope.launch {
                    delay(240L) // Crisp initial repeat delay
                    while (heldStickAction == desired) {
                        dispatchNavStep(desired)
                        delay(110L) // Smooth continuous repeat
                    }
                }
            }
        }

        val l2Pressed = lt > 0.65f
        val r2Pressed = rt > 0.65f
        if (l2Pressed && !lastTriggerPulseL2) {
            _actions.tryEmit(GamepadAction.SHELF_PREV_L2)
            onMicroHaptic?.invoke()
        }
        if (r2Pressed && !lastTriggerPulseR2) {
            _actions.tryEmit(GamepadAction.SHELF_NEXT_R2)
            onMicroHaptic?.invoke()
        }
        lastTriggerPulseL2 = l2Pressed
        lastTriggerPulseR2 = r2Pressed
        return true
    }

    private fun dispatchNavStep(action: GamepadAction) {
        val handled = onSendFocusDirection?.invoke(action) ?: false
        if (!handled) {
            _actions.tryEmit(action)
        }
        onMicroHaptic?.invoke()
    }

    private fun cancelStickRepeat() {
        stickRepeatJob?.cancel()
        stickRepeatJob = null
        heldStickAction = null
    }

    private fun applyDeadzone(value: Float, deadzone: Float): Float =
        if (abs(value) <= deadzone) 0f else ((abs(value) - deadzone) / (1f - deadzone)) * if (value < 0) -1f else 1f
}
