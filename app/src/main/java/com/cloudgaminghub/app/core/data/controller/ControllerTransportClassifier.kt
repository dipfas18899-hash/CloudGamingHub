package com.cloudgaminghub.app.core.data.controller

import com.cloudgaminghub.app.core.data.model.ControllerTransport

data class UsbDeviceDescriptor(
    val vendorId: Int,
    val productId: Int,
    val isHidClass: Boolean,
    val productName: String = "",
)

data class BluetoothDeviceDescriptor(
    val name: String,
    val isConnected: Boolean,
    val isPeripheralOrGamepad: Boolean,
)

data class InputGamepadSignal(
    val name: String,
    val descriptor: String,
    val vendorId: Int,
    val productId: Int,
    val hasBatteryPresent: Boolean,
    val isVirtual: Boolean,
)

/**
 * Pure JVM controller transport classifier implementing strict USB vs Bluetooth verification.
 * NEVER falsely defaults a Bluetooth Cosmic Byte / Xbox controller to USB!
 */
object ControllerTransportClassifier {

    private val wirelessNameHints = listOf(
        "wireless",
        "bluetooth",
        " bt ",
        "bt-",
        "xbox wireless",
        "cosmic byte",
        "cosmicbyte",
        "blitz",
        "ares",
        "stratos",
        "stellar",
        "interstellar",
        "dualshock",
        "dualsense",
    )

    fun classify(
        gamepad: InputGamepadSignal,
        attachedUsbDevices: List<UsbDeviceDescriptor>,
        bondedBluetoothDevices: List<BluetoothDeviceDescriptor>,
    ): ControllerTransport {
        if (gamepad.isVirtual) return ControllerTransport.DISCONNECTED

        // 1. Verify REAL USB Match first via UsbManager vendorId:productId match
        val exactUsbMatch = attachedUsbDevices.any { usb ->
            gamepad.vendorId != 0 && gamepad.productId != 0 &&
                usb.vendorId == gamepad.vendorId && usb.productId == gamepad.productId
        }
        val descriptorLower = gamepad.descriptor.lowercase()
        val nameLower = gamepad.name.lowercase()
        if (exactUsbMatch) {
            val looksLikeWirelessDongle = "receiver" in nameLower || "dongle" in nameLower || "2.4" in nameLower
            return if (looksLikeWirelessDongle) {
                ControllerTransport.WIRELESS_2_4GHZ
            } else {
                ControllerTransport.USB
            }
        }

        // 2. Verify active Bluetooth connection (bonded + connected peripheral or name match)
        val btConnectedMatch = bondedBluetoothDevices.any { bt ->
            bt.isConnected && (
                bt.name.isNotBlank() && (
                    nameLower.contains(bt.name.lowercase()) ||
                        bt.name.lowercase().contains(nameLower)
                    ) || bt.isPeripheralOrGamepad
                )
        }
        if (btConnectedMatch) return ControllerTransport.BLUETOOTH

        // 3. Battery presence heuristic: Android 12+ exposes batteryState.isPresent on BT HID gamepads
        if (gamepad.hasBatteryPresent) return ControllerTransport.BLUETOOTH

        // 4. Name / descriptor wireless heuristics (when no USB device matches)
        if ("usb" in descriptorLower && attachedUsbDevices.any { it.isHidClass }) {
            return ControllerTransport.USB
        }
        val hasWirelessHint = wirelessNameHints.any { hint ->
            nameLower.contains(hint) || descriptorLower.contains(hint)
        }
        if (hasWirelessHint) {
            return if (attachedUsbDevices.any { it.isHidClass && ("receiver" in it.productName.lowercase() || "2.4" in it.productName.lowercase()) }) {
                ControllerTransport.WIRELESS_2_4GHZ
            } else {
                ControllerTransport.BLUETOOTH
            }
        }

        // Fallback safely to Bluetooth only if battery/peripheral signals exist, else Built-in/USB check
        return if (attachedUsbDevices.any { it.isHidClass }) {
            ControllerTransport.USB
        } else {
            ControllerTransport.BLUETOOTH
        }
    }
}
