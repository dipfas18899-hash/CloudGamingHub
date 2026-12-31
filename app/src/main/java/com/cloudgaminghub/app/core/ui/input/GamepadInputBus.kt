package com.cloudgaminghub.app.core.ui.input

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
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
}

data class ControllerLiveState(
    val isConnected: Boolean = false,
    val deviceName: String = "No Controller",
    val deviceId: Int = -1,
    val connectionLabel: String = "Disconnected",
    val pollingRateMs: Int? = null,
    val batteryPercent: Int? = null,
    val leftStickX: Float = 0f,
    val leftStickY: Float = 0f,
    val rightStickX: Float = 0f,
    val rightStickY: Float = 0f,
    val leftTrigger: Float = 0f,
    val rightTrigger: Float = 0f,
    val pressedButtons: Set<Int> = emptySet(),
    val dpadX: Int = 0,
    val dpadY: Int = 0,
    val lastEventTimestampMs: Long = 0L,
    val leftMotorLevel: Float = 0f,
    val rightMotorLevel: Float = 0f,
    val triggerImpulseActive: Boolean = false,
)

/**
 * Centralized X-Input gamepad bus handling Cosmic Byte / Xbox controllers.
 *
 * Strict Invariant:
 * - KEYCODE_BUTTON_MODE toggles Quick Overlay.
 * - KEYCODE_BUTTON_START is NEVER consumed alone so games always open their own pause menu.
 * - SELECT + START pressed together acts as an OS-intercept fallback for Quick Overlay.
 */
object GamepadInputBus {
    private val _actions = MutableSharedFlow<GamepadAction>(extraBufferCapacity = 32)
    val actions: SharedFlow<GamepadAction> = _actions.asSharedFlow()

    private val _state = MutableStateFlow(ControllerLiveState())
    val state: StateFlow<ControllerLiveState> = _state.asStateFlow()

    var onMicroHaptic: (() -> Unit)? = null
    var onTriggerValuesChanged: ((left: Float, right: Float) -> Unit)? = null
    var isStreamingFullScreen: Boolean = false
    var isQuickOverlayOpen: Boolean = false

    private var selectHeld = false
    private var startHeld = false
    private var lastStickNavMs = 0L
    private var lastTriggerPulseL2 = false
    private var lastTriggerPulseR2 = false
    private var lastMotionTimestampNs = 0L

    fun emitOverlayToggle() {
        _actions.tryEmit(GamepadAction.TOGGLE_QUICK_OVERLAY)
        onMicroHaptic?.invoke()
    }

    fun emitAction(action: GamepadAction) {
        _actions.tryEmit(action)
    }

    fun updateMotorLevels(leftHeavy: Float, rightFine: Float, impulseActive: Boolean = false) {
        _state.value = _state.value.copy(
            leftMotorLevel = leftHeavy.coerceIn(0f, 1f),
            rightMotorLevel = rightFine.coerceIn(0f, 1f),
            triggerImpulseActive = impulseActive,
        )
    }

    fun refreshConnectedControllers() {
        val deviceIds = InputDevice.getDeviceIds()
        var gamepad: InputDevice? = null
        for (id in deviceIds) {
            val dev = InputDevice.getDevice(id) ?: continue
            if (isGamepadDevice(dev)) {
                gamepad = dev
                break
            }
        }

        if (gamepad == null) {
            _state.value = ControllerLiveState(isConnected = false, deviceName = "No Controller")
            return
        }

        val battery = readBatteryPercent(gamepad)
        val connLabel = when {
            gamepad.isExternal -> {
                if (gamepad.name.contains("USB", ignoreCase = true) ||
                    gamepad.descriptor.contains("usb", ignoreCase = true)
                ) {
                    "USB Wired"
                } else {
                    "Bluetooth X-Input"
                }
            }
            else -> "Integrated"
        }

        _state.value = _state.value.copy(
            isConnected = true,
            deviceName = gamepad.name ?: "Xbox Controller",
            deviceId = gamepad.id,
            connectionLabel = connLabel,
            batteryPercent = battery,
        )
    }

    private fun readBatteryPercent(device: InputDevice): Int? {
        val batteryState = runCatching { device.batteryState }.getOrNull() ?: return null
        if (!batteryState.isPresent) return null
        val capacity = batteryState.capacity
        if (capacity.isNaN() || capacity < 0f) return null
        return (capacity * 100f).toInt().coerceIn(0, 100)
    }

    fun handleKeyEvent(event: KeyEvent): Boolean {
        val isFromGamepad = (event.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (event.source and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD

        if (event.deviceId > 0 && isFromGamepad) {
            val current = _state.value
            if (!current.isConnected || current.deviceId != event.deviceId) {
                refreshConnectedControllers()
            }
        }

        val keyCode = event.keyCode
        if (event.action == KeyEvent.ACTION_DOWN) {
            val newSet = _state.value.pressedButtons + keyCode
            _state.value = _state.value.copy(
                pressedButtons = newSet,
                lastEventTimestampMs = System.currentTimeMillis(),
            )
            if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) selectHeld = true
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) startHeld = true

            // Guide / Home button ALWAYS toggles Quick Overlay
            if (keyCode == KeyEvent.KEYCODE_BUTTON_MODE && event.repeatCount == 0) {
                emitOverlayToggle()
                return true
            }

            // Fallback chord: SELECT + START pressed together toggles Quick Overlay
            if (selectHeld && startHeld && event.repeatCount == 0 &&
                (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_BUTTON_START)
            ) {
                emitOverlayToggle()
                return true
            }

            // STRICT RULE: Never consume Start/Menu alone during gameplay
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) {
                return false
            }

            // When streaming full-screen and Quick Overlay is closed, forward all inputs to WebRTC game!
            if (isStreamingFullScreen && !isQuickOverlayOpen) {
                return false
            }

            if (event.repeatCount > 0 &&
                keyCode !in setOf(
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_DPAD_RIGHT,
                )
            ) {
                return false
            }

            val mapped = when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> GamepadAction.DPAD_UP
                KeyEvent.KEYCODE_DPAD_DOWN -> GamepadAction.DPAD_DOWN
                KeyEvent.KEYCODE_DPAD_LEFT -> GamepadAction.DPAD_LEFT
                KeyEvent.KEYCODE_DPAD_RIGHT -> GamepadAction.DPAD_RIGHT
                KeyEvent.KEYCODE_BUTTON_A -> GamepadAction.CONFIRM_A
                KeyEvent.KEYCODE_BUTTON_B -> GamepadAction.BACK_B
                KeyEvent.KEYCODE_BUTTON_X -> GamepadAction.OPTIONS_X
                KeyEvent.KEYCODE_BUTTON_Y -> GamepadAction.SEARCH_Y
                KeyEvent.KEYCODE_BUTTON_L1 -> GamepadAction.TAB_PREV_LB
                KeyEvent.KEYCODE_BUTTON_R1 -> GamepadAction.TAB_NEXT_RB
                KeyEvent.KEYCODE_BUTTON_L2 -> GamepadAction.SHELF_PREV_L2
                KeyEvent.KEYCODE_BUTTON_R2 -> GamepadAction.SHELF_NEXT_R2
                else -> null
            } ?: return false

            _actions.tryEmit(mapped)
            onMicroHaptic?.invoke()
            return true
        } else if (event.action == KeyEvent.ACTION_UP) {
            _state.value = _state.value.copy(
                pressedButtons = _state.value.pressedButtons - keyCode,
                lastEventTimestampMs = System.currentTimeMillis(),
            )
            if (keyCode == KeyEvent.KEYCODE_BUTTON_SELECT) selectHeld = false
            if (keyCode == KeyEvent.KEYCODE_BUTTON_START) startHeld = false
        }
        return false
    }

    fun handleMotionEvent(
        event: MotionEvent,
        leftDeadzone: Float = 0.06f,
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
            if (diffMs in 1..250) diffMs else _state.value.pollingRateMs
        } else {
            _state.value.pollingRateMs
        }
        lastMotionTimestampNs = nowNs

        val rawLx = event.getAxisValue(MotionEvent.AXIS_X)
        val rawLy = event.getAxisValue(MotionEvent.AXIS_Y)
        val rawRx = event.getAxisValue(MotionEvent.AXIS_Z)
        val rawRy = event.getAxisValue(MotionEvent.AXIS_RZ)
        val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER).coerceAtLeast(
            event.getAxisValue(MotionEvent.AXIS_BRAKE),
        ).coerceIn(0f, 1f)
        val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER).coerceAtLeast(
            event.getAxisValue(MotionEvent.AXIS_GAS),
        ).coerceIn(0f, 1f)
        val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X).toInt()
        val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y).toInt()

        val lx = applyDeadzone(rawLx, leftDeadzone)
        val ly = applyDeadzone(if (invertAxes) -rawLy else rawLy, leftDeadzone)
        val rx = applyDeadzone(rawRx, rightDeadzone)
        val ry = applyDeadzone(if (invertAxes) -rawRy else rawRy, rightDeadzone)

        _state.value = _state.value.copy(
            isConnected = true,
            deviceId = event.deviceId,
            leftStickX = lx,
            leftStickY = ly,
            rightStickX = rx,
            rightStickY = ry,
            leftTrigger = lt,
            rightTrigger = rt,
            dpadX = hatX,
            dpadY = hatY,
            pollingRateMs = pollMs,
            lastEventTimestampMs = System.currentTimeMillis(),
        )

        // Feed analog triggers into simulated trigger impulse haptics layer
        onTriggerValuesChanged?.invoke(lt, rt)

        // When streaming full-screen without Quick Overlay open, leave motion events for WebRTC
        if (isStreamingFullScreen && !isQuickOverlayOpen) {
            return false
        }

        val now = System.currentTimeMillis()
        if (now - lastStickNavMs >= 165L) {
            val navAction = when {
                hatX < 0 || lx < -0.58f -> GamepadAction.DPAD_LEFT
                hatX > 0 || lx > 0.58f -> GamepadAction.DPAD_RIGHT
                hatY < 0 || ly < -0.58f -> GamepadAction.DPAD_UP
                hatY > 0 || ly > 0.58f -> GamepadAction.DPAD_DOWN
                else -> null
            }
            if (navAction != null) {
                lastStickNavMs = now
                _actions.tryEmit(navAction)
                onMicroHaptic?.invoke()
            }
        }

        // L2 / R2 digital edge trigger for shelf jumping in Hub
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

    private fun applyDeadzone(value: Float, deadzone: Float): Float =
        if (abs(value) <= deadzone) 0f else ((abs(value) - deadzone) / (1f - deadzone)) * if (value < 0) -1f else 1f

    private fun isGamepadDevice(device: InputDevice): Boolean {
        val sources = device.sources
        val hasGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        return hasGamepad || hasJoystick
    }
}
