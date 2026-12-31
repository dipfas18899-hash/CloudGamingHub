package com.cloudgaminghub.app.core.data.controller

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.input.InputManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.view.InputDevice
import androidx.core.content.ContextCompat
import com.cloudgaminghub.app.core.data.model.ControllerTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ActiveControllerState(
    val isConnected: Boolean = false,
    val deviceName: String = "No Controller",
    val deviceId: Int = -1,
    val vendorId: Int = 0,
    val productId: Int = 0,
    val transport: ControllerTransport = ControllerTransport.DISCONNECTED,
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
) {
    val shortName: String
        get() = when {
            !isConnected -> "No Controller"
            deviceName.contains("cosmic", ignoreCase = true) -> "Cosmic Byte"
            deviceName.contains("xbox", ignoreCase = true) -> "Xbox Controller"
            deviceName.contains("dualsense", ignoreCase = true) -> "DualSense"
            deviceName.contains("dualshock", ignoreCase = true) -> "DualShock"
            deviceName.length > 18 -> deviceName.take(18).trim()
            else -> deviceName
        }

    val transportBadge: String
        get() = if (isConnected) "${transport.label} ($shortName)" else "No Controller"

    val transportDetail: String
        get() = if (isConnected) "${transport.label} • $deviceName" else "Disconnected"
}

data class WirelessPermissionState(
    val bluetoothConnect: Boolean = false,
    val bluetoothScan: Boolean = false,
    val fineLocation: Boolean = false,
    val nearbyWifi: Boolean = true,
    val notifications: Boolean = true,
) {
    val allGranted: Boolean
        get() = bluetoothConnect && bluetoothScan && fineLocation && nearbyWifi && notifications
}

/**
 * Single Source of Truth for active controller state & strict USB vs Bluetooth transport classification.
 * Shared across Top Status Pill, Quick Overlay, Telemetry Screen, and Controller Studio.
 */
class ActiveControllerRepository(private val context: Context) {
    private val inputManager = context.getSystemService(Context.INPUT_SERVICE) as InputManager
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager

    private val _state = MutableStateFlow(ActiveControllerState())
    val state: StateFlow<ActiveControllerState> = _state.asStateFlow()

    private val _permissions = MutableStateFlow(readWirelessPermissions())
    val permissions: StateFlow<WirelessPermissionState> = _permissions.asStateFlow()

    private val activeAclBluetoothAddresses = mutableSetOf<String>()
    private var listenersRegistered = false

    private val inputListener = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(deviceId: Int) = refresh()
        override fun onInputDeviceRemoved(deviceId: Int) = refresh()
        override fun onInputDeviceChanged(deviceId: Int) = refresh()
    }

    private val deviceBroadcastReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    val dev = getParcelableDevice(intent)
                    dev?.address?.let { activeAclBluetoothAddresses.add(it) }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val dev = getParcelableDevice(intent)
                    dev?.address?.let { activeAclBluetoothAddresses.remove(it) }
                }
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val st = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.STATE_OFF)
                    if (st == BluetoothAdapter.STATE_OFF) activeAclBluetoothAddresses.clear()
                }
            }
            refresh()
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableDevice(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

    fun startMonitoring() {
        if (!listenersRegistered) {
            inputManager.registerInputDeviceListener(inputListener, null)
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(deviceBroadcastReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(deviceBroadcastReceiver, filter)
            }
            listenersRegistered = true
        }
        refreshPermissions()
        refresh()
    }

    fun stopMonitoring() {
        if (listenersRegistered) {
            runCatching { inputManager.unregisterInputDeviceListener(inputListener) }
            runCatching { context.unregisterReceiver(deviceBroadcastReceiver) }
            listenersRegistered = false
        }
    }

    fun refreshPermissions(): WirelessPermissionState {
        val state = readWirelessPermissions()
        _permissions.value = state
        return state
    }

    private fun readWirelessPermissions(): WirelessPermissionState {
        fun granted(perm: String): Boolean =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        return WirelessPermissionState(
            bluetoothConnect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                granted(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                true
            },
            bluetoothScan = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                granted(Manifest.permission.BLUETOOTH_SCAN)
            } else {
                true
            },
            fineLocation = granted(Manifest.permission.ACCESS_FINE_LOCATION),
            nearbyWifi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                granted(Manifest.permission.NEARBY_WIFI_DEVICES)
            } else {
                true
            },
            notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                granted(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                true
            },
        )
    }

    fun requiredRuntimePermissions(): Array<String> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
            add(Manifest.permission.BLUETOOTH_SCAN)
        }
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    @SuppressLint("MissingPermission")
    fun refresh() {
        refreshPermissions()
        val deviceIds = InputDevice.getDeviceIds()
        var gamepad: InputDevice? = null
        for (id in deviceIds) {
            val dev = InputDevice.getDevice(id) ?: continue
            if (!dev.isVirtual && isGamepadDevice(dev)) {
                gamepad = dev
                break
            }
        }

        if (gamepad == null) {
            _state.value = ActiveControllerState(isConnected = false, deviceName = "No Controller")
            return
        }

        val battery = readBatteryPercent(gamepad)
        val hasBatteryPresent = runCatching { gamepad.batteryState.isPresent }.getOrDefault(false)

        val usbList = readAttachedUsbDevices()
        val btList = readBondedBluetoothDevices()

        val transport = ControllerTransportClassifier.classify(
            gamepad = InputGamepadSignal(
                name = gamepad.name ?: "Controller",
                descriptor = gamepad.descriptor.orEmpty(),
                vendorId = gamepad.vendorId,
                productId = gamepad.productId,
                hasBatteryPresent = hasBatteryPresent,
                isVirtual = gamepad.isVirtual,
            ),
            attachedUsbDevices = usbList,
            bondedBluetoothDevices = btList,
        )

        val prev = _state.value
        _state.value = prev.copy(
            isConnected = true,
            deviceName = gamepad.name ?: "Xbox Controller",
            deviceId = gamepad.id,
            vendorId = gamepad.vendorId,
            productId = gamepad.productId,
            transport = transport,
            batteryPercent = battery,
        )
    }

    private fun readAttachedUsbDevices(): List<UsbDeviceDescriptor> =
        runCatching {
            usbManager.deviceList.values.map { usb: UsbDevice ->
                var isHid = usb.deviceClass == UsbConstants.USB_CLASS_HID
                if (!isHid) {
                    for (i in 0 until usb.interfaceCount) {
                        if (usb.getInterface(i).interfaceClass == UsbConstants.USB_CLASS_HID) {
                            isHid = true
                            break
                        }
                    }
                }
                UsbDeviceDescriptor(
                    vendorId = usb.vendorId,
                    productId = usb.productId,
                    isHidClass = isHid,
                    productName = usb.productName.orEmpty(),
                )
            }
        }.getOrDefault(emptyList())

    @SuppressLint("MissingPermission")
    private fun readBondedBluetoothDevices(): List<BluetoothDeviceDescriptor> {
        if (!_permissions.value.bluetoothConnect) return emptyList()
        val adapter = bluetoothManager?.adapter ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        return runCatching {
            adapter.bondedDevices.orEmpty().map { bt ->
                val isConnected = (bt.address in activeAclBluetoothAddresses) || isBluetoothDeviceConnectedSafe(bt)
                val major = bt.bluetoothClass?.majorDeviceClass ?: 0
                val devClass = bt.bluetoothClass?.deviceClass ?: 0
                val isGamepad = major == BluetoothClass.Device.Major.PERIPHERAL ||
                    devClass == 0x0508 || devClass == 0x0504 || devClass == 0x050C
                BluetoothDeviceDescriptor(
                    name = bt.name.orEmpty(),
                    isConnected = isConnected,
                    isPeripheralOrGamepad = isGamepad,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun isBluetoothDeviceConnectedSafe(device: BluetoothDevice): Boolean =
        runCatching {
            val method = device.javaClass.getMethod("isConnected")
            (method.invoke(device) as? Boolean) == true
        }.getOrDefault(false)

    private fun readBatteryPercent(device: InputDevice): Int? {
        val batteryState = runCatching { device.batteryState }.getOrNull() ?: return null
        if (!batteryState.isPresent) return null
        val cap = batteryState.capacity
        if (cap.isNaN() || cap < 0f) return null
        return (cap * 100f).toInt().coerceIn(0, 100)
    }

    fun updateMotion(
        deviceId: Int,
        lx: Float,
        ly: Float,
        rx: Float,
        ry: Float,
        lt: Float,
        rt: Float,
        hatX: Int,
        hatY: Int,
        pollMs: Int?,
    ) {
        val cur = _state.value
        if (!cur.isConnected || cur.deviceId != deviceId) {
            refresh()
        }
        _state.value = _state.value.copy(
            isConnected = true,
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
    }

    fun updateButton(keyCode: Int, pressed: Boolean, deviceId: Int) {
        val cur = _state.value
        if (deviceId > 0 && (!cur.isConnected || cur.deviceId != deviceId)) {
            refresh()
        }
        _state.value = _state.value.copy(
            pressedButtons = if (pressed) _state.value.pressedButtons + keyCode else _state.value.pressedButtons - keyCode,
            lastEventTimestampMs = System.currentTimeMillis(),
        )
    }

    fun updateMotorLevels(leftHeavy: Float, rightFine: Float, impulseActive: Boolean) {
        _state.value = _state.value.copy(
            leftMotorLevel = leftHeavy.coerceIn(0f, 1f),
            rightMotorLevel = rightFine.coerceIn(0f, 1f),
            triggerImpulseActive = impulseActive,
        )
    }

    private fun isGamepadDevice(device: InputDevice): Boolean {
        val sources = device.sources
        val hasGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val hasJoystick = (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        return hasGamepad || hasJoystick
    }
}
