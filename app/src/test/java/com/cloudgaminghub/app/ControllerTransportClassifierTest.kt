package com.cloudgaminghub.app.core.data.controller

import com.cloudgaminghub.app.core.data.model.ControllerTransport
import org.junit.Assert.assertEquals
import org.junit.Test

class ControllerTransportClassifierTest {

    @Test
    fun bluetoothWithBatteryAndNoUsbMatchIsNeverClassifiedAsUsb() {
        val result = ControllerTransportClassifier.classify(
            gamepad = InputGamepadSignal(
                name = "Cosmic Byte Controller",
                descriptor = "bt-hid-descriptor",
                vendorId = 0x045E,
                productId = 0x02E0,
                hasBatteryPresent = true,
                isVirtual = false,
            ),
            attachedUsbDevices = emptyList(),
            bondedBluetoothDevices = emptyList(),
        )
        assertEquals(ControllerTransport.BLUETOOTH, result)
    }

    @Test
    fun matchingUsbVendorAndProductIdClassifiesAsUsb() {
        val result = ControllerTransportClassifier.classify(
            gamepad = InputGamepadSignal(
                name = "Cosmic Byte Ares",
                descriptor = "usb-0001",
                vendorId = 0x045E,
                productId = 0x028E,
                hasBatteryPresent = false,
                isVirtual = false,
            ),
            attachedUsbDevices = listOf(UsbDeviceDescriptor(0x045E, 0x028E, isHidClass = true)),
            bondedBluetoothDevices = emptyList(),
        )
        assertEquals(ControllerTransport.USB, result)
    }

    @Test
    fun bondedConnectedBluetoothPeripheralClassifiesAsBluetooth() {
        val result = ControllerTransportClassifier.classify(
            gamepad = InputGamepadSignal(
                name = "Xbox Wireless Controller",
                descriptor = "hid-0002",
                vendorId = 0x045E,
                productId = 0x0B13,
                hasBatteryPresent = false,
                isVirtual = false,
            ),
            attachedUsbDevices = listOf(UsbDeviceDescriptor(0x1234, 0x5678, isHidClass = false)),
            bondedBluetoothDevices = listOf(
                BluetoothDeviceDescriptor("Xbox Wireless Controller", isConnected = true, isPeripheralOrGamepad = true),
            ),
        )
        assertEquals(ControllerTransport.BLUETOOTH, result)
    }

    @Test
    fun cosmicByteWithoutUsbMatchDefaultsToBluetoothNotUsb() {
        val result = ControllerTransportClassifier.classify(
            gamepad = InputGamepadSignal(
                name = "Cosmic Byte Blitz",
                descriptor = "hid-abc",
                vendorId = 0x2563,
                productId = 0x0526,
                hasBatteryPresent = false,
                isVirtual = false,
            ),
            attachedUsbDevices = emptyList(),
            bondedBluetoothDevices = emptyList(),
        )
        assertEquals(ControllerTransport.BLUETOOTH, result)
    }
}
