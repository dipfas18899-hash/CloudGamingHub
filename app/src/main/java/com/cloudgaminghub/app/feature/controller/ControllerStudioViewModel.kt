package com.cloudgaminghub.app.feature.controller

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudgaminghub.app.core.data.db.ControllerProfileDao
import com.cloudgaminghub.app.core.data.db.ControllerProfileEntity
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.data.model.HapticPreset
import com.cloudgaminghub.app.core.data.model.NetworkDiagnostics
import com.cloudgaminghub.app.core.data.network.NetworkTelemetryManager
import com.cloudgaminghub.app.core.ui.input.ControllerLiveState
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ControllerStudioUiState(
    val profile: ControllerProfile = ControllerProfile(),
    val controllerState: ControllerLiveState = ControllerLiveState(),
    val network: NetworkDiagnostics = NetworkDiagnostics(),
    val saveBanner: String? = null,
)

class ControllerStudioViewModel(
    private val profileDao: ControllerProfileDao,
    networkTelemetryManager: NetworkTelemetryManager,
    val hapticsEngine: HapticsEngine,
) : ViewModel() {

    private val draftProfile = MutableStateFlow(ControllerProfile())
    private val saveBanner = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ControllerStudioUiState> = combine(
        draftProfile,
        GamepadInputBus.state,
        networkTelemetryManager.diagnostics,
        saveBanner,
    ) { profile, ctrl, net, banner ->
        ControllerStudioUiState(
            profile = profile,
            controllerState = ctrl,
            network = net,
            saveBanner = banner,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ControllerStudioUiState())

    init {
        viewModelScope.launch {
            val saved = profileDao.getProfile("default_xbox")?.toDomain() ?: ControllerProfile()
            draftProfile.value = saved
            hapticsEngine.currentProfile = saved
        }
    }

    fun updateProfile(transform: (ControllerProfile) -> ControllerProfile) {
        draftProfile.update { current ->
            val updated = transform(current)
            hapticsEngine.currentProfile = updated
            updated
        }
        saveBanner.value = null
    }

    fun setVibrationPreset(preset: HapticPreset) = updateProfile {
        it.copy(vibrationProfile = preset, triggerImpulseEnabled = preset.impulseEnabled)
    }

    fun testMotors() {
        hapticsEngine.playTestPulse()
    }

    fun saveProfile() {
        viewModelScope.launch {
            val current = draftProfile.value
            profileDao.upsertProfile(ControllerProfileEntity.fromDomain(current))
            hapticsEngine.currentProfile = current
            hapticsEngine.playMicroTick()
            saveBanner.value = "Saved ${current.name}"
        }
    }

    fun resetToDefaults() {
        val defaults = ControllerProfile()
        draftProfile.value = defaults
        hapticsEngine.currentProfile = defaults
        viewModelScope.launch {
            profileDao.upsertProfile(ControllerProfileEntity.fromDomain(defaults))
            saveBanner.value = "Reset to defaults"
        }
    }
}
