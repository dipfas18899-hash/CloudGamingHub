package com.cloudgaminghub.app.core.data.network

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.cloudgaminghub.app.core.data.model.EdgeNodeStatus
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Pure Wi-Fi & transport classifier kept Android-free for unit testing.
 */
object WifiStandardClassifier {
    const val STANDARD_UNKNOWN = 0
    const val STANDARD_LEGACY = 1
    const val STANDARD_11N = 4
    const val STANDARD_11AC = 5
    const val STANDARD_11AX = 6
    const val STANDARD_11AD = 7
    const val STANDARD_11BE = 8

    fun classifyWifiStandard(wifiStandard: Int, frequencyMhz: Int?): String {
        val is6Ghz = frequencyMhz != null && frequencyMhz >= 5925
        return when (wifiStandard) {
            STANDARD_11BE -> "Wi-Fi 7"
            STANDARD_11AX -> if (is6Ghz) "Wi-Fi 6E" else "Wi-Fi 6"
            STANDARD_11AC -> "Wi-Fi 5"
            STANDARD_11N -> "Wi-Fi 4"
            STANDARD_11AD -> "WiGig"
            STANDARD_LEGACY -> "Wi-Fi"
            else -> if (is6Ghz) "Wi-Fi 6E" else "Wi-Fi"
        }
    }

    fun frequencyBandLabel(frequencyMhz: Int?): String = when {
        frequencyMhz == null || frequencyMhz <= 0 -> "--"
        frequencyMhz >= 5925 -> "6 GHz"
        frequencyMhz >= 4900 -> "5 GHz"
        frequencyMhz >= 2400 -> "2.4 GHz"
        else -> "${frequencyMhz} MHz"
    }

    fun calculateJitterMs(samplesMs: List<Int>): Float {
        if (samplesMs.size < 2) return 0f
        var sumDiff = 0f
        for (i in 1 until samplesMs.size) {
            sumDiff += abs(samplesMs[i] - samplesMs[i - 1]).toFloat()
        }
        return sumDiff / (samplesMs.size - 1)
    }
}

class NetworkTelemetryManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(1500, TimeUnit.MILLISECONDS)
        .readTimeout(1500, TimeUnit.MILLISECONDS)
        .build(),
) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _diagnostics = MutableStateFlow(NetworkDiagnostics())
    val diagnostics: StateFlow<NetworkDiagnostics> = _diagnostics.asStateFlow()

    private val pingHistory = ArrayDeque<Float>(24)

    data class RegionalNode(
        val id: String,
        val regionName: String,
        val city: String,
        val providerHint: String,
        val host: String,
        val probeUrl: String,
    )

    private val indiaNodes = listOf(
        RegionalNode(
            id = "in_bom_oneplay",
            regionName = "India West",
            city = "Mumbai",
            providerHint = "OnePlay / JioGames",
            host = "www.oneplay.in",
            probeUrl = "https://www.oneplay.in/favicon.ico",
        ),
        RegionalNode(
            id = "in_pnq_jio",
            regionName = "India West",
            city = "Pune / Navi Mumbai",
            providerHint = "JioGames Cloud",
            host = "jiogames.com",
            probeUrl = "https://jiogames.com",
        ),
        RegionalNode(
            id = "in_bom_xbox",
            regionName = "India Central / SG",
            city = "Mumbai Edge",
            providerHint = "Xbox Cloud Gaming",
            host = "www.xbox.com",
            probeUrl = "https://www.xbox.com/en-IN/play",
        ),
        RegionalNode(
            id = "sg_gfn",
            regionName = "SE Asia",
            city = "Singapore",
            providerHint = "GeForce NOW",
            host = "play.geforcenow.com",
            probeUrl = "https://play.geforcenow.com",
        ),
    )

    private var callbackRegistered = false
    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshLocalNetwork()
        override fun onLost(network: Network) = refreshLocalNetwork()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = refreshLocalNetwork()
    }

    fun startMonitoring() {
        if (!callbackRegistered) {
            runCatching {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
                callbackRegistered = true
            }
        }
        refreshLocalNetwork()
    }

    fun stopMonitoring() {
        if (callbackRegistered) {
            runCatching { connectivityManager.unregisterNetworkCallback(networkCallback) }
            callbackRegistered = false
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshLocalNetwork() {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let(connectivityManager::getNetworkCapabilities)
        val audioCodec = detectActiveAudioOutputLabel()

        if (caps == null) {
            _diagnostics.value = _diagnostics.value.copy(
                isConnected = false,
                transportLabel = "Offline",
                wifiStandardLabel = "Offline",
                frequencyMhz = null,
                rssiDbm = null,
                linkSpeedMbps = null,
                ssid = null,
                audioCodecLabel = audioCodec,
            )
            return
        }

        val hasWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val hasEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val hasCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)

        if (hasEthernet) {
            _diagnostics.value = _diagnostics.value.copy(
                isConnected = true,
                transportLabel = "Ethernet",
                wifiStandardLabel = "Ethernet",
                frequencyMhz = null,
                rssiDbm = null,
                linkSpeedMbps = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 }?.div(1000),
                ssid = null,
                audioCodecLabel = audioCodec,
            )
            return
        }

        if (hasWifi) {
            val wifiInfo: WifiInfo? = (caps.transportInfo as? WifiInfo) ?: runCatching {
                @Suppress("DEPRECATION")
                wifiManager.connectionInfo
            }.getOrNull()

            val freq = wifiInfo?.frequency?.takeIf { it > 0 }
            val rssi = wifiInfo?.rssi?.takeIf { it > -127 && it != 0 }
            val speed = wifiInfo?.linkSpeed?.takeIf { it > 0 }
            val standardInt = wifiInfo?.wifiStandard ?: ScanResult.WIFI_STANDARD_UNKNOWN
            val mappedStandard = WifiStandardClassifier.classifyWifiStandard(
                wifiStandard = mapAndroidWifiStandard(standardInt),
                frequencyMhz = freq,
            )
            val rawSsid = wifiInfo?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }

            _diagnostics.value = _diagnostics.value.copy(
                isConnected = true,
                transportLabel = "Wi-Fi",
                wifiStandardLabel = mappedStandard,
                frequencyMhz = freq,
                rssiDbm = rssi,
                linkSpeedMbps = speed,
                ssid = rawSsid,
                audioCodecLabel = audioCodec,
            )
            return
        }

        if (hasCellular) {
            _diagnostics.value = _diagnostics.value.copy(
                isConnected = true,
                transportLabel = "Cellular",
                wifiStandardLabel = "5G / Cellular",
                frequencyMhz = null,
                rssiDbm = null,
                linkSpeedMbps = caps.linkDownstreamBandwidthKbps.takeIf { it > 0 }?.div(1000),
                ssid = null,
                audioCodecLabel = audioCodec,
            )
            return
        }

        _diagnostics.value = _diagnostics.value.copy(
            isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            transportLabel = "Connected",
            wifiStandardLabel = "Connected",
            audioCodecLabel = audioCodec,
        )
    }

    private fun mapAndroidWifiStandard(standard: Int): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            standard == ScanResult.WIFI_STANDARD_11BE
        ) {
            return WifiStandardClassifier.STANDARD_11BE
        }
        return when (standard) {
            ScanResult.WIFI_STANDARD_11AX -> WifiStandardClassifier.STANDARD_11AX
            ScanResult.WIFI_STANDARD_11AC -> WifiStandardClassifier.STANDARD_11AC
            ScanResult.WIFI_STANDARD_11N -> WifiStandardClassifier.STANDARD_11N
            ScanResult.WIFI_STANDARD_11AD -> WifiStandardClassifier.STANDARD_11AD
            ScanResult.WIFI_STANDARD_LEGACY -> WifiStandardClassifier.STANDARD_LEGACY
            else -> WifiStandardClassifier.STANDARD_UNKNOWN
        }
    }

    suspend fun probeEdgeNodes(): NetworkDiagnostics = withContext(Dispatchers.IO) {
        refreshLocalNetwork()
        val now = System.currentTimeMillis()
        val results = coroutineScope {
            indiaNodes.map { node ->
                async { probeSingleNode(node, now) }
            }.awaitAll()
        }

        val reachablePings = results.mapNotNull { it.pingMs }
        val bestPing = reachablePings.minOrNull()
        val bestJitter = results.firstOrNull { it.pingMs == bestPing }?.jitterMs

        if (bestPing != null) {
            if (pingHistory.size >= 24) pingHistory.removeFirst()
            pingHistory.addLast(bestPing.toFloat())
        }

        val updated = _diagnostics.value.copy(
            bestPingMs = bestPing,
            estimatedJitterMs = bestJitter,
            nodeStatuses = results,
            pingHistory = pingHistory.toList(),
        )
        _diagnostics.value = updated
        updated
    }

    private fun probeSingleNode(node: RegionalNode, timestamp: Long): EdgeNodeStatus {
        val samples = mutableListOf<Int>()
        // Lightweight TCP handshake timing (two quick samples for real jitter calculation)
        repeat(2) {
            val ms = measureTcpHandshakeMs(node.host, 443)
                ?: measureHttpHeadMs(node.probeUrl)
            if (ms != null) samples.add(ms)
        }
        val avgPing = if (samples.isNotEmpty()) samples.average().toInt() else null
        val jitter = WifiStandardClassifier.calculateJitterMs(samples)
        return EdgeNodeStatus(
            id = node.id,
            regionName = node.regionName,
            city = node.city,
            providerHint = node.providerHint,
            endpointHost = node.host,
            pingMs = avgPing,
            jitterMs = if (samples.size >= 2) jitter else null,
            reachable = avgPing != null,
            lastCheckedMs = timestamp,
        )
    }

    private fun measureTcpHandshakeMs(host: String, port: Int): Int? = runCatching {
        val start = System.nanoTime()
        Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), 1500)
        }
        ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
    }.getOrNull()

    private fun measureHttpHeadMs(url: String): Int? = runCatching {
        val req = Request.Builder().url(url).head().build()
        val start = System.nanoTime()
        okHttpClient.newCall(req).execute().use { resp ->
            if (resp.code in 200..499) {
                ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
            } else {
                null
            }
        }
    }.getOrNull()

    private fun detectActiveAudioOutputLabel(): String {
        val devices = runCatching {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        }.getOrDefault(emptyArray())

        return when {
            devices.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP } -> "Bluetooth A2DP"
            devices.any {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            } -> "LE Audio Low-Latency"
            devices.any { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES } -> "Wired Low-Latency"
            devices.any { it.type == AudioDeviceInfo.TYPE_USB_HEADSET || it.type == AudioDeviceInfo.TYPE_USB_DEVICE } -> "USB Audio Direct"
            else -> "Tablet Speakers"
        }
    }
}
