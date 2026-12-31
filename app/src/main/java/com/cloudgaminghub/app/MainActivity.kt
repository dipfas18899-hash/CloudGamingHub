package com.cloudgaminghub.app

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.projection.MediaProjectionManager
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.Game
import com.cloudgaminghub.app.core.data.model.GuideButtonMode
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

class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer
    private lateinit var audioManager: AudioManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var settingsVm: SettingsViewModel

    private val batchWirelessPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        container.activeControllerRepo.refresh()
        container.networkTelemetryManager.refreshLocalNetwork()
        if (::settingsVm.isInitialized) settingsVm.refreshSystemStatuses()
    }

    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            StreamingForegroundService.start(this, "Audio-to-Haptics Active", includeProjection = true)
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            runCatching {
                mpm.getMediaProjection(result.resultCode, data)?.let {
                    container.hapticsEngine.startAudioToHaptics(it)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as CloudGamingHubApp).container
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        enableEdgeToEdge()
        enterImmersiveMode()

        // Initialize ViewModels
        val homeVm = HomeViewModel(container.gameDao, container.networkTelemetryManager)
        val libraryVm = LibraryViewModel(container.gameDao, container.networkTelemetryManager)
        val controllerVm = ControllerStudioViewModel(
            container.profileDao,
            container.networkTelemetryManager,
            container.hapticsEngine,
        )
        val telemetryVm = TelemetryViewModel(container.networkTelemetryManager)
        settingsVm = SettingsViewModel(
            context = this,
            prefsRepo = container.prefsRepo,
            linkedAccountRepo = container.linkedAccountRepo,
            activeControllerRepo = container.activeControllerRepo,
            catalogSyncRepository = container.catalogSyncRepository,
            networkManager = container.networkTelemetryManager,
            updateManager = container.appUpdateManager,
        )

        lifecycleScope.launch {
            container.catalogSyncRepository.ensureSeeded()
            val prefs = container.prefsRepo.prefs.first()
            applyWindowBrightness(prefs.brightnessOverride)
            if (!prefs.wirelessPromptShown) {
                container.prefsRepo.setWirelessPromptShown(true)
                batchWirelessPermissionsLauncher.launch(container.activeControllerRepo.requiredRuntimePermissions())
            }
            container.appUpdateManager.checkForUpdates(dismissedTag = prefs.dismissedUpdateTag, manual = false)
            val diag = container.networkTelemetryManager.probeEdgeNodes()
            diag.bestPingMs?.let { container.gameDao.updateCloudEstimatedPing(it) }
            runCatching { container.catalogSyncRepository.syncAll(enrichArtwork = false) }
        }

        setContent {
            CloudGamingHubTheme {
                CloudGamingHubRoot(
                    container = container,
                    homeVm = homeVm,
                    libraryVm = libraryVm,
                    controllerVm = controllerVm,
                    telemetryVm = telemetryVm,
                    settingsVm = settingsVm,
                    getSystemVolume = ::readSystemVolumeNormalized,
                    setSystemVolume = ::writeSystemVolumeNormalized,
                    setBrightness = ::applyWindowBrightness,
                    toggleDnd = ::toggleDoNotDisturb,
                    requestAllWirelessPermissions = {
                        batchWirelessPermissionsLauncher.launch(container.activeControllerRepo.requiredRuntimePermissions())
                    },
                    requestAudioCapture = ::requestMediaProjection,
                    getDisplayRefreshRate = ::readDisplayRefreshRateHz,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        container.networkTelemetryManager.startMonitoring()
        container.activeControllerRepo.startMonitoring()
        if (::settingsVm.isInitialized) settingsVm.refreshSystemStatuses()
    }

    override fun onPause() {
        super.onPause()
        container.networkTelemetryManager.stopMonitoring()
        container.activeControllerRepo.stopMonitoring()
        runCatching { CookieManager.getInstance().flush() }
    }

    override fun onDestroy() {
        super.onDestroy()
        container.hapticsEngine.release()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (GamepadInputBus.handleKeyEvent(event)) return true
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
        return (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    private fun writeSystemVolumeNormalized(normalized: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (normalized.coerceIn(0f, 1f) * max).toInt(), 0)
    }

    private fun toggleDoNotDisturb(enable: Boolean) {
        if (!notificationManager.isNotificationPolicyAccessGranted) {
            runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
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

    private fun readDisplayRefreshRateHz(): Int =
        (runCatching { display?.refreshRate }.getOrNull() ?: 60f).toInt().coerceAtLeast(30)
}

private data class ActiveStreamSession(
    val url: String,
    val provider: CloudProvider,
    val game: Game?,
    val isStoreOrLoginMode: Boolean = false,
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
    requestAllWirelessPermissions: () -> Unit,
    requestAudioCapture: () -> Unit,
    getDisplayRefreshRate: () -> Int,
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val appContext = LocalContext.current.applicationContext

    var selectedTab by remember { mutableStateOf(HubTab.HOME) }
    var activeSession by remember { mutableStateOf<ActiveStreamSession?>(null) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }
    var isQuickOverlayOpen by remember { mutableStateOf(false) }
    var optionsGame by remember { mutableStateOf<Game?>(null) }
    var systemVolume by remember { mutableFloatStateOf(getSystemVolume()) }
    var guidePulseCounter by remember { mutableIntStateOf(0) }
    var liveTelemetry by remember { mutableStateOf(LiveTelemetrySnapshot(refreshRateHz = getDisplayRefreshRate())) }
    val fpsHistory = remember { ArrayDeque<Float>(24) }
    val pingHistory = remember { ArrayDeque<Float>(24) }

    val homePrimaryFocus = remember { FocusRequester() }
    val libraryPrimaryFocus = remember { FocusRequester() }
    val controllerPrimaryFocus = remember { FocusRequester() }
    val telemetryPrimaryFocus = remember { FocusRequester() }
    val settingsPrimaryFocus = remember { FocusRequester() }

    val homeState by homeVm.uiState.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val controllerState by controllerVm.uiState.collectAsState()
    val telemetryState by telemetryVm.uiState.collectAsState()
    val settingsState by settingsVm.uiState.collectAsState()
    val prefs by container.prefsRepo.prefs.collectAsState(initial = settingsState.prefs)
    val updateState by container.appUpdateManager.state.collectAsState()
    val network by container.networkTelemetryManager.diagnostics.collectAsState()
    val gamepadState by GamepadInputBus.state.collectAsState()

    val effectiveGuideMode = prefs.effectiveGuideMode(activeSession?.provider)

    // Wire real Compose FocusManager moveFocus with guaranteed dead-focus recovery!
    LaunchedEffect(selectedTab, activeSession, isQuickOverlayOpen, optionsGame) {
        GamepadInputBus.isStreamingFullScreen = activeSession != null && !isQuickOverlayOpen
        GamepadInputBus.isQuickOverlayOpen = isQuickOverlayOpen
        GamepadInputBus.activeGuideMode = effectiveGuideMode
        GamepadInputBus.onSendFocusDirection = { action ->
            val dir = when (action) {
                GamepadAction.DPAD_UP -> FocusDirection.Up
                GamepadAction.DPAD_DOWN -> FocusDirection.Down
                GamepadAction.DPAD_LEFT -> FocusDirection.Left
                GamepadAction.DPAD_RIGHT -> FocusDirection.Right
                else -> null
            }
            if (dir != null) {
                val moved = focusManager.moveFocus(dir)
                if (!moved && activeSession == null && !isQuickOverlayOpen && optionsGame == null) {
                    val req = when (selectedTab) {
                        HubTab.HOME -> homePrimaryFocus
                        HubTab.LIBRARY -> libraryPrimaryFocus
                        HubTab.CONTROLLER -> controllerPrimaryFocus
                        HubTab.TELEMETRY -> telemetryPrimaryFocus
                        HubTab.SETTINGS -> settingsPrimaryFocus
                    }
                    runCatching { req.requestFocus() }.isSuccess
                } else {
                    moved
                }
            } else {
                false
            }
        }
    }

    LaunchedEffect(effectiveGuideMode) {
        GamepadInputBus.activeGuideMode = effectiveGuideMode
    }

    // Periodic edge probe while on Hub
    LaunchedEffect(Unit) {
        while (isActive) {
            if (activeSession == null) {
                val diag = container.networkTelemetryManager.probeEdgeNodes()
                diag.bestPingMs?.let { container.gameDao.updateCloudEstimatedPing(it) }
            }
            delay(25_000L)
        }
    }

    fun launchGame(game: Game) {
        controllerVm.setVibrationPreset(game.hapticPreset)
        fpsHistory.clear()
        pingHistory.clear()
        liveTelemetry = LiveTelemetrySnapshot(refreshRateHz = getDisplayRefreshRate())
        sessionStartMs = System.currentTimeMillis()
        activeSession = ActiveStreamSession(game.launchUrl, game.primaryProvider, game, isStoreOrLoginMode = false)
        isQuickOverlayOpen = false
        if (prefs.doNotDisturbInGame) toggleDnd(true)
        StreamingForegroundService.start(appContext, game.title, includeProjection = false)
    }

    fun openStoreOrLogin(provider: CloudProvider, isStore: Boolean) {
        activeSession = ActiveStreamSession(
            url = if (isStore) provider.storeUrl else provider.baseUrl,
            provider = provider,
            game = null,
            isStoreOrLoginMode = true,
        )
        isQuickOverlayOpen = false
    }

    fun disconnectSession() {
        val current = activeSession
        val elapsedMinutes = ((System.currentTimeMillis() - sessionStartMs) / 60_000L).toInt().coerceAtLeast(1)
        if (current?.game != null) {
            scope.launch { container.gameDao.recordSession(current.game.id, System.currentTimeMillis(), elapsedMinutes) }
        }
        container.linkedAccountRepo.flushCookies()
        activeSession = null
        isQuickOverlayOpen = false
        liveTelemetry = LiveTelemetrySnapshot(refreshRateHz = getDisplayRefreshRate())
        StreamingForegroundService.stop(appContext)
        settingsVm.refreshSystemStatuses()
    }

    // Global shortcut dispatcher (LB/RB, X, Y, B, Guide, Guide Pulse)
    LaunchedEffect(selectedTab, activeSession, isQuickOverlayOpen, optionsGame) {
        GamepadInputBus.actions.collect { action ->
            when (action) {
                GamepadAction.TOGGLE_QUICK_OVERLAY -> {
                    isQuickOverlayOpen = !isQuickOverlayOpen
                    if (isQuickOverlayOpen) systemVolume = getSystemVolume()
                }
                GamepadAction.SEND_PLATFORM_GUIDE_PULSE -> {
                    if (activeSession != null) {
                        isQuickOverlayOpen = false
                        guidePulseCounter++
                    }
                }
                else -> {
                    if (isQuickOverlayOpen) {
                        when (action) {
                            GamepadAction.BACK_B -> isQuickOverlayOpen = false
                            GamepadAction.OPTIONS_X -> controllerVm.testMotors()
                            GamepadAction.SEARCH_Y -> if (activeSession != null) disconnectSession() else isQuickOverlayOpen = false
                            else -> Unit
                        }
                        return@collect
                    }
                    if (optionsGame != null) {
                        if (action == GamepadAction.BACK_B) optionsGame = null
                        return@collect
                    }
                    if (activeSession != null) {
                        if (activeSession?.isStoreOrLoginMode == true && action == GamepadAction.BACK_B) {
                            disconnectSession()
                        }
                        return@collect
                    }
                    when (selectedTab) {
                        HubTab.HOME -> when (action) {
                            GamepadAction.TAB_PREV_LB -> homeVm.cycleCategory(-1)
                            GamepadAction.TAB_NEXT_RB -> homeVm.cycleCategory(1)
                            GamepadAction.OPTIONS_X -> optionsGame = homeState.focusedGame
                            GamepadAction.SEARCH_Y -> {
                                selectedTab = HubTab.LIBRARY
                                libraryVm.setSearchActive(true)
                            }
                            else -> Unit
                        }
                        HubTab.LIBRARY -> when (action) {
                            GamepadAction.TAB_PREV_LB -> libraryVm.cycleCategory(-1)
                            GamepadAction.TAB_NEXT_RB -> libraryVm.cycleCategory(1)
                            GamepadAction.OPTIONS_X -> libraryVm.cycleSort()
                            GamepadAction.SEARCH_Y -> libraryVm.setSearchActive(!libraryState.isSearchActive)
                            GamepadAction.BACK_B -> if (libraryState.isSearchActive) {
                                libraryVm.setSearchActive(false)
                            } else {
                                selectedTab = HubTab.HOME
                            }
                            else -> Unit
                        }
                        HubTab.CONTROLLER -> when (action) {
                            GamepadAction.OPTIONS_X -> controllerVm.testMotors()
                            GamepadAction.SEARCH_Y -> controllerVm.resetToDefaults()
                            GamepadAction.BACK_B -> selectedTab = HubTab.HOME
                            else -> Unit
                        }
                        HubTab.TELEMETRY -> when (action) {
                            GamepadAction.OPTIONS_X -> telemetryVm.runDiagnosticProbe()
                            GamepadAction.BACK_B -> selectedTab = HubTab.HOME
                            else -> Unit
                        }
                        HubTab.SETTINGS -> {
                            if (action == GamepadAction.BACK_B) selectedTab = HubTab.HOME
                        }
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val currentSession = activeSession
        if (currentSession != null) {
            StreamingScreen(
                url = currentSession.url,
                provider = currentSession.provider,
                isStoreOrLoginMode = currentSession.isStoreOrLoginMode,
                guidePulseCounter = guidePulseCounter,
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
                onAuthStateDetected = { provider, signedIn ->
                    scope.launch {
                        container.linkedAccountRepo.markSessionDetected(provider, signedIn)
                        settingsVm.refreshSystemStatuses()
                    }
                },
                onToggleOverlay = {
                    isQuickOverlayOpen = !isQuickOverlayOpen
                    if (isQuickOverlayOpen) systemVolume = getSystemVolume()
                },
                onReturnToHub = ::disconnectSession,
            )
        } else {
            Crossfade(targetState = selectedTab, label = "hub_tabs") { tab ->
                when (tab) {
                    HubTab.HOME -> HomeScreen(
                        state = homeState,
                        primaryFocusRequester = homePrimaryFocus,
                        onCategorySelected = homeVm::selectCategory,
                        onGameFocused = homeVm::onGameFocused,
                        onLaunchGame = ::launchGame,
                        onOpenGameOptions = { optionsGame = it },
                        onBrowseStore = { openStoreOrLogin(it, isStore = true) },
                        onAmbientColorChanged = homeVm::setExtractedAmbientColor,
                        onTelemetryClick = { selectedTab = HubTab.TELEMETRY },
                    )
                    HubTab.LIBRARY -> LibraryScreen(
                        state = libraryState,
                        primaryFocusRequester = libraryPrimaryFocus,
                        onCategorySelected = libraryVm::selectCategory,
                        onFilterSelected = libraryVm::selectFilter,
                        onSortSelected = libraryVm::selectSort,
                        onSearchQueryChanged = libraryVm::setSearchQuery,
                        onSearchActiveChanged = libraryVm::setSearchActive,
                        onGameFocused = libraryVm::onGameFocused,
                        onLaunchGame = ::launchGame,
                        onBrowseStore = { openStoreOrLogin(it, isStore = true) },
                        onTelemetryClick = { selectedTab = HubTab.TELEMETRY },
                    )
                    HubTab.CONTROLLER -> ControllerStudioScreen(
                        state = controllerState,
                        primaryFocusRequester = controllerPrimaryFocus,
                        onUpdateProfile = controllerVm::updateProfile,
                        onSelectPreset = controllerVm::setVibrationPreset,
                        onTestMotors = controllerVm::testMotors,
                        onSaveProfile = controllerVm::saveProfile,
                        onResetDefaults = controllerVm::resetToDefaults,
                    )
                    HubTab.TELEMETRY -> TelemetryScreen(
                        state = telemetryState,
                        primaryFocusRequester = telemetryPrimaryFocus,
                        onRunProbe = telemetryVm::runDiagnosticProbe,
                    )
                    HubTab.SETTINGS -> SettingsScreen(
                        state = settingsState,
                        primaryFocusRequester = settingsPrimaryFocus,
                        onOpenWebLogin = { openStoreOrLogin(it, isStore = false) },
                        onSignOut = settingsVm::signOutProvider,
                        onSetGlobalGuideMode = settingsVm::setGlobalGuideMode,
                        onSetProviderGuideMode = settingsVm::setProviderGuideMode,
                        onSyncCatalog = { settingsVm.syncCatalogNow(true) },
                        onSaveApiKeys = settingsVm::saveApiKeys,
                        onGrantAllWirelessPermissions = requestAllWirelessPermissions,
                        onRequestAudioCapture = requestAudioCapture,
                        onOpenDndSettings = settingsVm::openDndPermissionSettings,
                        onOpenAccessibilitySettings = settingsVm::openAccessibilitySettings,
                        onCheckUpdates = { settingsVm.checkForUpdates(manual = true) },
                    )
                }
            }

            val hints = when (selectedTab) {
                HubTab.HOME -> listOf(
                    HintItem("LB/RB", "Switch Categories", kind = HintKind.BUMPER),
                    HintItem("+", "Navigate", kind = HintKind.DPAD),
                    HintItem("A", "Play", color = CghTokens.ButtonA),
                    HintItem("X", "Options", color = CghTokens.ButtonX),
                    HintItem("Y", "Search", color = CghTokens.ButtonY),
                    HintItem("Guide", "Quick Overlay", kind = HintKind.GUIDE),
                )
                HubTab.LIBRARY -> listOf(
                    HintItem("LB/RB", "Switch Categories", kind = HintKind.BUMPER),
                    HintItem("+", "Navigate", kind = HintKind.DPAD),
                    HintItem("A", "Launch", color = CghTokens.ButtonA),
                    HintItem("X", "Sort", color = CghTokens.ButtonX),
                    HintItem("Y", "Search", color = CghTokens.ButtonY),
                    HintItem("Guide", "Quick Overlay", kind = HintKind.GUIDE),
                )
                HubTab.CONTROLLER -> listOf(
                    HintItem("B", "Back", color = CghTokens.ButtonB),
                    HintItem("+", "Navigate / Adjust", kind = HintKind.DPAD),
                    HintItem("A", "Toggle / Save", color = CghTokens.ButtonA),
                    HintItem("X", "Test Rumble", color = CghTokens.ButtonX),
                    HintItem("Y", "Reset", color = CghTokens.ButtonY),
                )
                else -> listOf(
                    HintItem("B", "Home", color = CghTokens.ButtonB),
                    HintItem("+", "Navigate", kind = HintKind.DPAD),
                    HintItem("A", "Select", color = CghTokens.ButtonA),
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

        QuickOverlayDrawer(
            visible = isQuickOverlayOpen,
            isSessionActive = activeSession != null,
            activeGame = activeSession?.game,
            activeProvider = activeSession?.provider,
            telemetry = liveTelemetry,
            network = network,
            controllerState = gamepadState,
            profile = controllerState.profile,
            prefs = prefs,
            effectiveGuideMode = effectiveGuideMode,
            systemVolume = systemVolume,
            brightness = prefs.brightnessOverride,
            onHapticStrengthChange = { v -> controllerVm.updateProfile { it.copy(globalHapticStrength = v) } },
            onTriggerImpulseToggle = { en -> controllerVm.updateProfile { it.copy(triggerImpulseEnabled = en) } },
            onTestRumble = controllerVm::testMotors,
            onPresetSelected = controllerVm::setVibrationPreset,
            onGuideModeChanged = { mode ->
                val prov = activeSession?.provider
                if (prov != null) settingsVm.setProviderGuideMode(prov, mode)
                else settingsVm.setGlobalGuideMode(mode)
            },
            onOpenPlatformGuide = {
                isQuickOverlayOpen = false
                guidePulseCounter++
            },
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

        UpdateModal(
            state = updateState,
            currentVersion = container.appUpdateManager.currentVersion,
            onDownload = settingsVm::downloadUpdate,
            onInstallApk = container.appUpdateManager::triggerApkInstall,
            onOpenInstallPermission = container.appUpdateManager::openInstallPermissionSettings,
            onDismissLater = { tag ->
                if (!tag.isNullOrBlank()) scope.launch { container.prefsRepo.setDismissedUpdateTag(tag) }
                container.appUpdateManager.dismiss()
            },
        )
    }
}
