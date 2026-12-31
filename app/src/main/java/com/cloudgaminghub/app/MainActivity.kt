package com.cloudgaminghub.app

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.input.InputManager
import android.media.AudioManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.webkit.CookieManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.HubTab
import com.cloudgaminghub.app.core.data.model.LiveTelemetrySnapshot
import com.cloudgaminghub.app.core.ui.components.FloatingBottomDock
import com.cloudgaminghub.app.core.ui.components.GameOptionsModal
import com.cloudgaminghub.app.core.ui.components.HintItem
import com.cloudgaminghub.app.core.ui.components.HintKind
import com.cloudgaminghub.app.core.ui.components.UpdateModal
import com.cloudgaminghub.app.core.ui.input.GamepadAction
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import com.cloudgaminghub.app.core.ui.theme.CloudGamingHubTheme
import com.cloudgaminghub.app.core.ui.theme.CghTokens
import com.cloudgaminghub.app.feature.controller.ControllerStudioScreen
import com.cloudgaminghub.app.feature.controller.ControllerStudioViewModel
import com.cloudgaminghub.app.feature.home.HomeScreen
import com.cloudgaminghub.app.feature.home.HomeViewModel
import com.cloudgaminghub.app.feature.library.LibraryScreen
import com.cloudgaminghub.app.feature.library.LibraryViewModel
import com.cloudgaminghub.app.feature.settings.SettingsScreen
import com.cloudgaminghub.app.feature.settings.SettingsViewModel
import com.cloudgaminghub.app.feature.settings.TelemetryScreen
import com.cloudgaminghub.app.feature.settings.TelemetryViewModel
import com.cloudgaminghub.app.feature.streaming.QuickOverlayDrawer
import com.cloudgaminghub.app.feature.streaming.StreamingForegroundService
import com.cloudgaminghub.app.feature.streaming.StreamingScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity(), InputManager.InputDeviceListener {

    private lateinit var container: AppContainer
    private lateinit var inputManager: InputManager
    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        container.networkTelemetryManager.refreshLocalNetwork()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {}

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            StreamingForegroundService.start(
                context = this,
                title = "Audio-to-Haptics Active",
                includeProjection = true,
            )
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            runCatching {
                val projection = mpm.getMediaProjection(result.resultCode, data)
                if (projection != null) {
                    container.hapticsEngine.startAudioToHaptics(projection)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as CloudGamingHubApp).container
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        enableEdgeToEdge()
        enterImmersiveMode()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Seed bundled catalog immediately, refresh network & check GitHub Releases on startup
        lifecycleScope.launch {
            container.catalogSyncRepository.ensureSeeded()
            val prefs = container.prefsRepo.prefs.first()
            applyWindowBrightness(prefs.brightnessOverride)
            container.appUpdateManager.checkForUpdates(dismissedTag = prefs.dismissedUpdateTag, manual = false)
            // Initial edge node probe (real TCP/HTTP latency to India/SG nodes)
            val diag = container.networkTelemetryManager.probeEdgeNodes()
            diag.bestPingMs?.let { container.gameDao.updateCloudEstimatedPing(it) }
            // Attempt live remote catalog sync quietly
            runCatching { container.catalogSyncRepository.syncAll(enrichArtwork = false) }
        }

        val homeVm = HomeViewModel(container.gameDao, container.networkTelemetryManager)
        val libraryVm = LibraryViewModel(container.gameDao, container.networkTelemetryManager)
        val controllerVm = ControllerStudioViewModel(
            container.profileDao,
            container.networkTelemetryManager,
            container.hapticsEngine,
        )
        val telemetryVm = TelemetryViewModel(container.networkTelemetryManager)
        val settingsVm = SettingsViewModel(
            context = this,
            prefsRepo = container.prefsRepo,
            cookieAccountMonitor = container.cookieAccountMonitor,
            catalogSyncRepository = container.catalogSyncRepository,
            networkManager = container.networkTelemetryManager,
            updateManager = container.appUpdateManager,
        )

        setContent {
            CloudGamingHubTheme {
                CloudGamingHubRoot(
                    container = container,
                    homeVm = homeVm,
                    libraryVm = libraryVm,
                    controllerVm = controllerVm,
                    telemetryVm = telemetryVm,
                    settingsVm = settingsVm,
                    getSystemVolume = { readSystemVolumeNormalized() },
                    setSystemVolume = { writeSystemVolumeNormalized(it) },
                    setBrightness = { applyWindowBrightness(it) },
                    toggleDnd = { enable -> toggleDoNotDisturb(enable) },
                    requestLocationPermission = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    requestAudioCapture = { requestMediaProjection() },
                    getDisplayRefreshRate = { readDisplayRefreshRateHz() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        container.networkTelemetryManager.startMonitoring()
        inputManager.registerInputDeviceListener(this, null)
        GamepadInputBus.refreshConnectedControllers()
    }

    override fun onPause() {
        super.onPause()
        container.networkTelemetryManager.stopMonitoring()
        inputManager.unregisterInputDeviceListener(this)
        runCatching { CookieManager.getInstance().flush() }
    }

    override fun onDestroy() {
        super.onDestroy()
        container.hapticsEngine.release()
    }

    override fun onInputDeviceAdded(deviceId: Int) = GamepadInputBus.refreshConnectedControllers()
    override fun onInputDeviceRemoved(deviceId: Int) = GamepadInputBus.refreshConnectedControllers()
    override fun onInputDeviceChanged(deviceId: Int) = GamepadInputBus.refreshConnectedControllers()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (GamepadInputBus.handleKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        val profile = container.hapticsEngine.currentProfile
        if (GamepadInputBus.handleMotionEvent(
                event = event,
                leftDeadzone = profile.leftStickDeadzone,
                rightDeadzone = profile.rightStickDeadzone,
                invertAxes = profile.invertAxes,
            )
        ) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun applyWindowBrightness(normalized: Float) {
        val lp = window.attributes
        lp.screenBrightness = normalized.coerceIn(0.05f, 1f)
        window.attributes = lp
    }

    private fun readSystemVolumeNormalized(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    private fun writeSystemVolumeNormalized(normalized: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (normalized.coerceIn(0f, 1f) * max).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
    }

    private fun toggleDoNotDisturb(enable: Boolean) {
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            runCatching {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
            }
            return
        }
        runCatching {
            notificationManager.setInterruptionFilter(
                if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL,
            )
        }
    }

    private fun requestMediaProjection() {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    private fun readDisplayRefreshRateHz(): Int {
        val rate = runCatching { display?.refreshRate }.getOrNull() ?: 60f
        return rate.toInt().coerceAtLeast(30)
    }
}

private data class ActiveStreamSession(
    val url: String,
    val provider: CloudProvider,
    val game: Game?,
)

@Composable
private fun CloudGamingHubRoot(
    container: AppContainer,
    homeVm: HomeViewModel,
    libraryVm: LibraryViewModel,
    controllerVm: ControllerStudioViewModel,
    telemetryVm: TelemetryViewModel,
    settingsVm: SettingsViewModel,
    getSystemVolume: () -> Float,
    setSystemVolume: (Float) -> Unit,
    setBrightness: (Float) -> Unit,
    toggleDnd: (Boolean) -> Unit,
    requestLocationPermission: () -> Unit,
    requestAudioCapture: () -> Unit,
    getDisplayRefreshRate: () -> Int,
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(HubTab.HOME) }
    var activeSession by remember { mutableStateOf<ActiveStreamSession?>(null) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }
    var isQuickOverlayOpen by remember { mutableStateOf(false) }
    var optionsGame by remember { mutableStateOf<Game?>(null) }
    var systemVolume by remember { mutableFloatStateOf(getSystemVolume()) }
    var liveTelemetry by remember { mutableStateOf(LiveTelemetrySnapshot(refreshRateHz = getDisplayRefreshRate())) }
    val fpsHistory = remember { ArrayDeque<Float>(24) }
    val pingHistory = remember { ArrayDeque<Float>(24) }

    val homeState by homeVm.uiState.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val controllerState by controllerVm.uiState.collectAsState()
    val telemetryState by telemetryVm.uiState.collectAsState()
    val settingsState by settingsVm.uiState.collectAsState()
    val prefs by container.prefsRepo.prefs.collectAsState(initial = settingsState.prefs)
    val updateState by container.appUpdateManager.state.collectAsState()
    val network by container.networkTelemetryManager.diagnostics.collectAsState()
    val gamepadState by GamepadInputBus.state.collectAsState()

    // Keep GamepadInputBus aware of streaming & overlay states
    LaunchedEffect(activeSession, isQuickOverlayOpen) {
        GamepadInputBus.isStreamingFullScreen = activeSession != null
        GamepadInputBus.isQuickOverlayOpen = isQuickOverlayOpen
    }

    // Periodically refresh real network telemetry while Hub is visible
    LaunchedEffect(Unit) {
        while (isActive) {
            if (activeSession == null) {
                val diag = container.networkTelemetryManager.probeEdgeNodes()
                diag.bestPingMs?.let { container.gameDao.updateCloudEstimatedPing(it) }
            }
            delay(25_000L)
        }
    }

    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext

    fun launchGame(game: Game) {
        if (!game.primaryProvider.isCloud && !game.packageName.isNullOrBlank()) {
            scope.launch {
                container.gameDao.recordSession(game.id, System.currentTimeMillis(), 1)
            }
            container.nativeGamesScanner.launchNativeGame(game.packageName)
            return
        }
        // Apply per-game haptic preset automatically on launch
        controllerVm.setVibrationPreset(game.hapticPreset)
        fpsHistory.clear()
        pingHistory.clear()
        liveTelemetry = LiveTelemetrySnapshot(refreshRateHz = getDisplayRefreshRate())
        sessionStartMs = System.currentTimeMillis()
        activeSession = ActiveStreamSession(
            url = game.launchUrl,
            provider = game.primaryProvider,
            game = game,
        )
        isQuickOverlayOpen = false
        if (prefs.doNotDisturbInGame) toggleDnd(true)
        StreamingForegroundService.start(appContext, game.title, includeProjection = false)
    }

    fun disconnectSession() {
        val current = activeSession
        val elapsedMinutes = ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(1)
        if (current?.game != null) {
            scope.launch {
                container.gameDao.recordSession(current.game.id, System.currentTimeMillis(), elapsedMinutes)
            }
        }
        activeSession = null
        isQuickOverlayOpen = false
        liveTelemetry = LiveTelemetrySnapshot(refreshRateHz = getDisplayRefreshRate())
        StreamingForegroundService.stop(appContext)
        settingsVm.refreshSystemStatuses()
    }

    // Centralized gamepad navigation dispatcher
    LaunchedEffect(selectedTab, activeSession, isQuickOverlayOpen, optionsGame) {
        GamepadInputBus.actions.collect { action ->
            if (action == GamepadAction.TOGGLE_QUICK_OVERLAY) {
                isQuickOverlayOpen = !isQuickOverlayOpen
                if (isQuickOverlayOpen) systemVolume = getSystemVolume()
                return@collect
            }

            if (isQuickOverlayOpen) {
                when (action) {
                    GamepadAction.BACK_B, GamepadAction.CONFIRM_A -> isQuickOverlayOpen = false
                    GamepadAction.OPTIONS_X -> controllerVm.testMotors()
                    GamepadAction.SEARCH_Y -> if (activeSession != null) disconnectSession()
                    else -> Unit
                }
                return@collect
            }

            if (optionsGame != null) {
                when (action) {
                    GamepadAction.BACK_B -> optionsGame = null
                    GamepadAction.CONFIRM_A -> optionsGame?.let { g ->
                        optionsGame = null
                        launchGame(g)
                    }
                    else -> Unit
                }
                return@collect
            }

            if (activeSession != null) return@collect

            when (selectedTab) {
                HubTab.HOME -> when (action) {
                    GamepadAction.DPAD_LEFT -> homeVm.moveCardFocus(-1)
                    GamepadAction.DPAD_RIGHT -> homeVm.moveCardFocus(1)
                    GamepadAction.SHELF_PREV_L2, GamepadAction.DPAD_UP -> homeVm.jumpShelf(-1)
                    GamepadAction.SHELF_NEXT_R2, GamepadAction.DPAD_DOWN -> homeVm.jumpShelf(1)
                    GamepadAction.TAB_PREV_LB -> homeVm.cycleCategory(-1)
                    GamepadAction.TAB_NEXT_RB -> homeVm.cycleCategory(1)
                    GamepadAction.CONFIRM_A -> homeState.focusedGame?.let(::launchGame)
                    GamepadAction.OPTIONS_X -> optionsGame = homeState.focusedGame
                    GamepadAction.SEARCH_Y -> {
                        selectedTab = HubTab.LIBRARY
                        libraryVm.setSearchActive(true)
                    }
                    else -> Unit
                }
                HubTab.LIBRARY -> when (action) {
                    GamepadAction.DPAD_LEFT -> libraryVm.moveFocusGrid(-1, 0)
                    GamepadAction.DPAD_RIGHT -> libraryVm.moveFocusGrid(1, 0)
                    GamepadAction.DPAD_UP -> libraryVm.moveFocusGrid(0, -1)
                    GamepadAction.DPAD_DOWN -> libraryVm.moveFocusGrid(0, 1)
                    GamepadAction.TAB_PREV_LB -> libraryVm.cycleCategory(-1)
                    GamepadAction.TAB_NEXT_RB -> libraryVm.cycleCategory(1)
                    GamepadAction.OPTIONS_X -> libraryVm.cycleSort()
                    GamepadAction.SEARCH_Y -> libraryVm.setSearchActive(!libraryState.isSearchActive)
                    GamepadAction.CONFIRM_A -> libraryState.focusedGame?.let(::launchGame)
                    GamepadAction.BACK_B -> if (libraryState.isSearchActive) {
                        libraryVm.setSearchActive(false)
                    } else {
                        selectedTab = HubTab.HOME
                    }
                    else -> Unit
                }
                HubTab.CONTROLLER -> when (action) {
                    GamepadAction.OPTIONS_X -> controllerVm.testMotors()
                    GamepadAction.CONFIRM_A -> controllerVm.saveProfile()
                    GamepadAction.SEARCH_Y -> controllerVm.resetToDefaults()
                    GamepadAction.BACK_B -> selectedTab = HubTab.HOME
                    else -> Unit
                }
                HubTab.TELEMETRY -> when (action) {
                    GamepadAction.CONFIRM_A, GamepadAction.OPTIONS_X -> telemetryVm.runDiagnosticProbe()
                    GamepadAction.BACK_B -> selectedTab = HubTab.HOME
                    else -> Unit
                }
                HubTab.SETTINGS -> when (action) {
                    GamepadAction.BACK_B -> selectedTab = HubTab.HOME
                    else -> Unit
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val currentSession = activeSession
        if (currentSession != null) {
            // Keep WebView mounted & live underneath the Quick Overlay
            StreamingScreen(
                url = currentSession.url,
                provider = currentSession.provider,
                telemetry = liveTelemetry,
                network = network,
                controllerState = gamepadState,
                showTelemetryPill = prefs.displayOverlayInGame,
                onStatsReceived = { stats ->
                    stats.fps?.let {
                        if (fpsHistory.size >= 24) fpsHistory.removeFirst()
                        fpsHistory.addLast(it.toFloat())
                    }
                    stats.pingMs?.let {
                        if (pingHistory.size >= 24) pingHistory.removeFirst()
                        pingHistory.addLast(it.toFloat())
                    }
                    liveTelemetry = LiveTelemetrySnapshot(
                        connected = true,
                        fps = stats.fps ?: liveTelemetry.fps,
                        pingMs = stats.pingMs ?: liveTelemetry.pingMs,
                        jitterMs = stats.jitterMs ?: liveTelemetry.jitterMs,
                        packetLossPct = stats.packetLossPct ?: liveTelemetry.packetLossPct,
                        resolutionWidth = stats.width ?: liveTelemetry.resolutionWidth,
                        resolutionHeight = stats.height ?: liveTelemetry.resolutionHeight,
                        bitrateMbps = stats.bitrateMbps ?: liveTelemetry.bitrateMbps,
                        codec = stats.codec ?: liveTelemetry.codec,
                        refreshRateHz = getDisplayRefreshRate(),
                        timestampMs = stats.timestampMs,
                        fpsHistory = fpsHistory.toList(),
                        pingHistory = pingHistory.toList(),
                    )
                },
                onRumbleReceived = { strong, weak, durationMs ->
                    container.hapticsEngine.rumble(strong, weak, durationMs)
                },
                onAuthCookieDetected = { settingsVm.refreshSystemStatuses() },
                onToggleOverlay = {
                    isQuickOverlayOpen = !isQuickOverlayOpen
                    if (isQuickOverlayOpen) systemVolume = getSystemVolume()
                },
            )
        } else {
            Crossfade(targetState = selectedTab, label = "hub_tabs") { tab ->
                when (tab) {
                    HubTab.HOME -> HomeScreen(
                        state = homeState,
                        onCategorySelected = homeVm::selectCategory,
                        onFocusCard = homeVm::focusGame,
                        onLaunchGame = ::launchGame,
                        onOpenGameOptions = { optionsGame = it },
                        onAmbientColorChanged = homeVm::setExtractedAmbientColor,
                        onTelemetryClick = { selectedTab = HubTab.TELEMETRY },
                    )
                    HubTab.LIBRARY -> LibraryScreen(
                        state = libraryState,
                        onCategorySelected = libraryVm::selectCategory,
                        onFilterSelected = libraryVm::selectFilter,
                        onSortSelected = libraryVm::selectSort,
                        onSearchQueryChanged = libraryVm::setSearchQuery,
                        onSearchActiveChanged = libraryVm::setSearchActive,
                        onFocusIndex = libraryVm::focusIndex,
                        onLaunchGame = ::launchGame,
                        onTelemetryClick = { selectedTab = HubTab.TELEMETRY },
                    )
                    HubTab.CONTROLLER -> ControllerStudioScreen(
                        state = controllerState,
                        onUpdateProfile = controllerVm::updateProfile,
                        onSelectPreset = controllerVm::setVibrationPreset,
                        onTestMotors = controllerVm::testMotors,
                        onSaveProfile = controllerVm::saveProfile,
                        onResetDefaults = controllerVm::resetToDefaults,
                    )
                    HubTab.TELEMETRY -> TelemetryScreen(
                        state = telemetryState,
                        onRunProbe = telemetryVm::runDiagnosticProbe,
                    )
                    HubTab.SETTINGS -> SettingsScreen(
                        state = settingsState,
                        onOpenWebLogin = { provider ->
                            sessionStartMs = System.currentTimeMillis()
                            activeSession = ActiveStreamSession(provider.baseUrl, provider, null)
                        },
                        onOpenOAuthFallback = settingsVm::openOAuthLogin,
                        onSyncCatalog = { settingsVm.syncCatalogNow(true) },
                        onSaveApiKeys = settingsVm::saveApiKeys,
                        onRequestLocationPermission = requestLocationPermission,
                        onRequestAudioCapture = requestAudioCapture,
                        onOpenDndSettings = settingsVm::openDndPermissionSettings,
                        onOpenAccessibilitySettings = settingsVm::openAccessibilitySettings,
                        onCheckUpdates = { settingsVm.checkForUpdates(manual = true) },
                    )
                }
            }

            // Floating bottom dock & legend bar matching screenshots
            val hints = when (selectedTab) {
                HubTab.HOME -> listOf(
                    HintItem("LB/RB", "Switch Tabs", kind = HintKind.BUMPER),
                    HintItem("L2/R2", "Jump Shelves", kind = HintKind.BUMPER),
                    HintItem("A", "Play", color = CghTokens.ButtonA),
                    HintItem("Y", "Search", color = CghTokens.ButtonY),
                    HintItem("Guide", "Quick Overlay", kind = HintKind.GUIDE),
                )
                HubTab.LIBRARY -> listOf(
                    HintItem("LB/RB", "Switch Tabs", kind = HintKind.BUMPER),
                    HintItem("+", "Navigate", kind = HintKind.DPAD),
                    HintItem("A", "Select", color = CghTokens.ButtonA),
                    HintItem("X", "Sort", color = CghTokens.ButtonX),
                    HintItem("Y", "Search", color = CghTokens.ButtonY),
                    HintItem("Guide", "Quick Overlay", kind = HintKind.GUIDE),
                )
                HubTab.CONTROLLER -> listOf(
                    HintItem("B", "Back", color = CghTokens.ButtonB),
                    HintItem("+", "D-Pad Navigate", kind = HintKind.DPAD),
                    HintItem("A", "Select / Save", color = CghTokens.ButtonA),
                    HintItem("X", "Test Rumble", color = CghTokens.ButtonX),
                    HintItem("Y", "Reset", color = CghTokens.ButtonY),
                    HintItem("Guide", "Quick Overlay", kind = HintKind.GUIDE),
                )
                else -> listOf(
                    HintItem("B", "Home", color = CghTokens.ButtonB),
                    HintItem("Guide", "Quick Overlay", kind = HintKind.GUIDE),
                )
            }
            FloatingBottomDock(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                hintItems = hints,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Slide-In Quick Overlay over Hub OR live full-screen game
        QuickOverlayDrawer(
            visible = isQuickOverlayOpen,
            isSessionActive = activeSession != null,
            activeGame = activeSession?.game,
            telemetry = liveTelemetry,
            network = network,
            controllerState = gamepadState,
            profile = controllerState.profile,
            prefs = prefs,
            systemVolume = systemVolume,
            brightness = prefs.brightnessOverride,
            onHapticStrengthChange = { v -> controllerVm.updateProfile { it.copy(globalHapticStrength = v) } },
            onTriggerImpulseToggle = { en -> controllerVm.updateProfile { it.copy(triggerImpulseEnabled = en) } },
            onTestRumble = controllerVm::testMotors,
            onPresetSelected = controllerVm::setVibrationPreset,
            onCustomRemapToggle = { en -> scope.launch { container.prefsRepo.setCustomRemapEnabled(en) } },
            onDndToggle = { en ->
                toggleDnd(en)
                scope.launch { container.prefsRepo.setDoNotDisturbInGame(en) }
            },
            onPerformanceModeSelected = { mode -> scope.launch { container.prefsRepo.setPerformanceMode(mode) } },
            onDisplayOverlayToggle = { en -> scope.launch { container.prefsRepo.setDisplayOverlayInGame(en) } },
            onBrightnessChange = { v ->
                setBrightness(v)
                scope.launch { container.prefsRepo.setBrightnessOverride(v) }
            },
            onVolumeChange = { v ->
                systemVolume = v
                setSystemVolume(v)
            },
            onDisconnectSession = ::disconnectSession,
            onResumeOrClose = { isQuickOverlayOpen = false },
        )

        // Game Options Modal (X button)
        optionsGame?.let { g ->
            GameOptionsModal(
                game = g,
                onDismiss = { optionsGame = null },
                onLaunch = ::launchGame,
                onToggleFavorite = { id, fav ->
                    scope.launch { container.gameDao.setFavorite(id, fav) }
                    optionsGame = g.copy(isFavorite = fav)
                },
                onSelectProvider = { id, provider ->
                    scope.launch { container.gameDao.setProvider(id, provider.name) }
                    optionsGame = g.copy(primaryProvider = provider)
                },
                onSelectHapticPreset = { id, preset ->
                    scope.launch { container.gameDao.setHapticPreset(id, preset.name) }
                    optionsGame = g.copy(hapticPreset = preset)
                },
                onSelectArtworkIndex = { id, idx ->
                    scope.launch { container.gameDao.setSelectedArtworkIndex(id, idx) }
                    optionsGame = g.copy(selectedArtworkIndex = idx)
                },
            )
        }

        // GitHub Auto-Updater Liquid Glass Modal
        UpdateModal(
            state = updateState,
            currentVersion = container.appUpdateManager.currentVersion,
            onDownload = settingsVm::downloadUpdate,
            onInstallApk = container.appUpdateManager::triggerApkInstall,
            onOpenInstallPermission = container.appUpdateManager::openInstallPermissionSettings,
            onDismissLater = { tag ->
                if (!tag.isNullOrBlank()) {
                    scope.launch { container.prefsRepo.setDismissedUpdateTag(tag) }
                }
                container.appUpdateManager.dismiss()
            },
        )
    }
}
