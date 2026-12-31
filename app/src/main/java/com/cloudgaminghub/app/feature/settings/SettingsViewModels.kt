package com.cloudgaminghub.app.feature.settings

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudgaminghub.app.core.data.accounts.LinkedAccountRepository
import com.cloudgaminghub.app.core.data.catalog.CatalogSyncRepository
import com.cloudgaminghub.app.core.data.controller.ActiveControllerRepository
import com.cloudgaminghub.app.core.data.controller.ActiveControllerState
import com.cloudgaminghub.app.core.data.controller.WirelessPermissionState
import com.cloudgaminghub.app.core.data.model.AppReleaseInfo
import com.cloudgaminghub.app.core.data.model.AppUpdateState
import com.cloudgaminghub.app.core.data.model.CloudProvider
import com.cloudgaminghub.app.core.data.model.GuideButtonMode
import com.cloudgaminghub.app.core.data.model.LinkedAccountStatus
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.network.NetworkTelemetryManager
import com.cloudgaminghub.app.core.data.prefs.UserPreferencesRepository
import com.cloudgaminghub.app.core.data.prefs.UserPrefs
import com.cloudgaminghub.app.core.data.updater.AppUpdateManager
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TelemetryUiState(
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val controllerState: ActiveControllerState = ActiveControllerState(),
    val isProbing: Boolean = false,
)

class TelemetryViewModel(
    private val networkManager: NetworkTelemetryManager,
) : ViewModel() {

    private val isProbing = MutableStateFlow(false)

    val uiState: StateFlow<TelemetryUiState> = combine(
        networkManager.diagnostics,
        GamepadInputBus.state,
        isProbing,
    ) { net, ctrl, probing ->
        TelemetryUiState(network = net, controllerState = ctrl, isProbing = probing)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TelemetryUiState())

    fun runDiagnosticProbe() {
        if (isProbing.value) return
        viewModelScope.launch {
            isProbing.value = true
            try {
                networkManager.probeEdgeNodes()
            } finally {
                isProbing.value = false
            }
        }
    }
}

data class SettingsUiState(
    val prefs: UserPrefs = UserPrefs(),
    val linkedAccounts: List<LinkedAccountStatus> = emptyList(),
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val controllerState: ActiveControllerState = ActiveControllerState(),
    val wirelessPermissions: WirelessPermissionState = WirelessPermissionState(),
    val updateState: AppUpdateState = AppUpdateState.Idle,
    val currentVersion: String = "1.1.0",
    val repoDisplay: String = "",
    val syncStatusMessage: String? = null,
    val isSyncing: Boolean = false,
    val hasDndPermission: Boolean = false,
    val hasInstallPermission: Boolean = false,
)

class SettingsViewModel(
    private val context: Context,
    private val prefsRepo: UserPreferencesRepository,
    private val linkedAccountRepo: LinkedAccountRepository,
    private val activeControllerRepo: ActiveControllerRepository,
    private val catalogSyncRepository: CatalogSyncRepository,
    private val networkManager: NetworkTelemetryManager,
    val updateManager: AppUpdateManager,
) : ViewModel() {

    private data class Extra(
        val accounts: List<LinkedAccountStatus> = emptyList(),
        val syncMessage: String? = null,
        val isSyncing: Boolean = false,
        val hasDnd: Boolean = false,
        val hasInstall: Boolean = false,
    )

    private val extra = MutableStateFlow(Extra())

    val uiState: StateFlow<SettingsUiState> = combine(
        prefsRepo.prefs,
        networkManager.diagnostics,
        GamepadInputBus.state,
        activeControllerRepo.permissions,
        updateManager.state,
        extra,
    ) { values ->
        val prefs = values[0] as UserPrefs
        val net = values[1] as NetworkDiagnostics
        val ctrl = values[2] as ActiveControllerState
        val wireless = values[3] as WirelessPermissionState
        val upd = values[4] as AppUpdateState
        val ext = values[5] as Extra

        SettingsUiState(
            prefs = prefs,
            linkedAccounts = ext.accounts,
            network = net,
            controllerState = ctrl,
            wirelessPermissions = wireless,
            updateState = upd,
            currentVersion = updateManager.currentVersion,
            repoDisplay = updateManager.repoDisplay,
            syncStatusMessage = ext.syncMessage,
            isSyncing = ext.isSyncing,
            hasDndPermission = ext.hasDnd,
            hasInstallPermission = ext.hasInstall,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    init {
        refreshSystemStatuses()
    }

    fun refreshSystemStatuses() {
        viewModelScope.launch {
            val accounts = linkedAccountRepo.inspectAccounts()
            activeControllerRepo.refreshPermissions()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val hasDnd = nm.isNotificationPolicyAccessGranted
            val hasInstall = context.packageManager.canRequestPackageInstalls()
            extra.update { it.copy(accounts = accounts, hasDnd = hasDnd, hasInstall = hasInstall) }
        }
    }

    fun signOutProvider(provider: CloudProvider) {
        viewModelScope.launch {
            linkedAccountRepo.signOut(provider)
            refreshSystemStatuses()
        }
    }

    fun setGlobalGuideMode(mode: GuideButtonMode) {
        viewModelScope.launch { prefsRepo.setGlobalGuideButtonMode(mode) }
    }

    fun setProviderGuideMode(provider: CloudProvider, mode: GuideButtonMode) {
        viewModelScope.launch { prefsRepo.setProviderGuideButtonMode(provider, mode) }
    }

    fun syncCatalogNow(enrichArtwork: Boolean = true) {
        if (extra.value.isSyncing) return
        viewModelScope.launch {
            extra.update { it.copy(isSyncing = true, syncMessage = "Syncing real 4-platform cloud catalog...") }
            runCatching { catalogSyncRepository.syncAll(enrichArtwork = enrichArtwork) }
                .onSuccess { res ->
                    extra.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = "Synced ${res.totalGames} cloud games (${res.freeToPlayCount} free) • ${res.sourceLabel}",
                        )
                    }
                }
                .onFailure { err ->
                    extra.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = "Sync failed: ${err.message ?: "Check network"}",
                        )
                    }
                }
        }
    }

    fun saveApiKeys(sgdbKey: String, igdbClientId: String, igdbToken: String) {
        viewModelScope.launch {
            prefsRepo.setSteamGridDbApiKey(sgdbKey)
            prefsRepo.setIgdbCredentials(igdbClientId, igdbToken)
            extra.update { it.copy(syncMessage = "API keys saved securely in app preferences.") }
        }
    }

    fun openDndPermissionSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openAccessibilitySettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch { updateManager.checkForUpdates(manual = manual) }
    }

    fun downloadUpdate(release: AppReleaseInfo) {
        viewModelScope.launch { updateManager.downloadAndInstall(release) }
    }
}
