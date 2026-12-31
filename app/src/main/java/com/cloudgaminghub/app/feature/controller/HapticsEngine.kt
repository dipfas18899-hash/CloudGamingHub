package com.cloudgaminghub.app.feature.controller

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.projection.MediaProjection
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import com.cloudgaminghub.app.core.data.model.ControllerProfile
import com.cloudgaminghub.app.core.ui.input.GamepadInputBus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 4-Layer Controller & Haptics Engine:
 * 1. Native Dual-Motor Rumble (InputDevice.getVibratorManager -> Left Heavy + Right Fine)
 * 2. Audio-to-Haptics Synthesis (AudioPlaybackCaptureConfiguration + Sub-120Hz Low-Pass Filter)
 * 3. Simulated Trigger Impulse (live analog AXIS_LTRIGGER / AXIS_RTRIGGER tactile pulses)
 * 4. Dashboard Micro-Haptics (12ms–18ms crisp fine-motor ticks for focus & tab navigation)
 */
class HapticsEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var audioCaptureJob: Job? = null
    private var audioRecord: AudioRecord? = null
    private var decayJob: Job? = null
    private var lastTriggerImpulseMs = 0L

    @Volatile
    var currentProfile: ControllerProfile = ControllerProfile()

    private val filter = AudioHapticsFilter(sampleRateHz = 48_000f, cutoffHz = 120f)

    private val systemVibrator: Vibrator? = runCatching {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    }.getOrNull()

    /**
     * Layer 1: Native Dual-Motor Rumble driving Left Heavy & Right Fine motors independently.
     */
    fun rumble(leftHeavy: Float, rightFine: Float, durationMs: Int, impulseActive: Boolean = false) {
        val profile = currentProfile
        val preset = profile.vibrationProfile
        val scaledLeft = (leftHeavy * preset.heavyWeight * profile.globalHapticStrength).coerceIn(0f, 1f)
        val scaledRight = (rightFine * preset.fineWeight * profile.globalHapticStrength).coerceIn(0f, 1f)

        GamepadInputBus.updateMotorLevels(scaledLeft, scaledRight, impulseActive)
        if (durationMs <= 0 || (scaledLeft < 0.02f && scaledRight < 0.02f)) return

        val ampLeft = (scaledLeft * 255f).toInt().coerceIn(1, 255)
        val ampRight = (scaledRight * 255f).toInt().coerceIn(1, 255)

        val gamepad = findActiveGamepad()
        val droveGamepad = if (gamepad != null) {
            runCatching {
                val vm = gamepad.vibratorManager
                val ids = vm.vibratorIds
                when {
                    ids.size >= 2 -> {
                        val parallel = CombinedVibration.startParallel()
                            .addVibrator(ids[0], VibrationEffect.createOneShot(durationMs.toLong(), ampLeft))
                            .addVibrator(ids[1], VibrationEffect.createOneShot(durationMs.toLong(), ampRight))
                            .combine()
                        vm.vibrate(parallel)
                        true
                    }
                    ids.isNotEmpty() -> {
                        val combinedAmp = maxOf(ampLeft, ampRight)
                        vm.vibrate(
                            CombinedVibration.createParallel(
                                VibrationEffect.createOneShot(durationMs.toLong(), combinedAmp),
                            ),
                        )
                        true
                    }
                    else -> false
                }
            }.getOrDefault(false)
        } else {
            false
        }

        if (!droveGamepad) {
            runCatching {
                val combinedAmp = maxOf(ampLeft, ampRight)
                systemVibrator?.vibrate(
                    VibrationEffect.createOneShot(durationMs.toLong(), combinedAmp),
                )
            }
        }

        scheduleVisualDecay(durationMs.toLong())
    }

    /**
     * Layer 2: Audio-to-Haptics Synthesis using MediaProjection playback capture + Sub-120Hz DSP.
     */
    @SuppressLint("MissingPermission")
    fun startAudioToHaptics(mediaProjection: MediaProjection) {
        stopAudioToHaptics()
        filter.updateCutoff(currentProfile.audioCutoffHz)
        filter.reset()

        audioCaptureJob = scope.launch {
            val sampleRate = 48_000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, encoding)
            val bufferSize = maxOf(minBuf, 2048)

            val config = AudioPlaybackCaptureConfiguration.Builder(mediaProjection)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(encoding)
                .setSampleRate(sampleRate)
                .setChannelMask(channelConfig)
                .build()

            val recorder = runCatching {
                AudioRecord.Builder()
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(bufferSize)
                    .setAudioPlaybackCaptureConfig(config)
                    .build()
            }.getOrNull() ?: return@launch

            audioRecord = recorder
            runCatching { recorder.startRecording() }.onFailure {
                recorder.release()
                return@launch
            }

            val pcmBuffer = ShortArray(1024)
            while (isActive) {
                if (!currentProfile.audioToHapticsEnabled) {
                    delay(120L)
                    continue
                }
                val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
                if (read > 0) {
                    filter.updateCutoff(currentProfile.audioCutoffHz)
                    val drive = filter.processPcm16(
                        pcm = pcmBuffer,
                        count = read,
                        globalStrength = currentProfile.globalHapticStrength,
                        heavyWeight = currentProfile.vibrationProfile.heavyWeight,
                        fineWeight = currentProfile.vibrationProfile.fineWeight,
                    )
                    if (drive.leftHeavy > 0.14f || drive.rightFine > 0.14f) {
                        rumble(drive.leftHeavy, drive.rightFine, durationMs = 45)
                    }
                }
                delay(28L)
            }
        }
    }

    fun stopAudioToHaptics() {
        audioCaptureJob?.cancel()
        audioCaptureJob = null
        runCatching {
            audioRecord?.stop()
            audioRecord?.release()
        }
        audioRecord = null
    }

    /**
     * Layer 3: Simulated Trigger Impulse converting analog LT/RT pull depth into tactile pulses.
     */
    fun onAnalogTriggers(leftTrigger: Float, rightTrigger: Float) {
        val profile = currentProfile
        if (!profile.triggerImpulseEnabled) return
        val threshold = (1f - profile.triggerSensitivity).coerceIn(0.12f, 0.75f)
        val maxPull = maxOf(leftTrigger, rightTrigger)
        if (maxPull < threshold) return

        val now = System.currentTimeMillis()
        if (now - lastTriggerImpulseMs < 75L) return
        lastTriggerImpulseMs = now

        val normalized = ((maxPull - threshold) / (1f - threshold)).coerceIn(0f, 1f)
        val impulse = normalized * profile.triggerImpulseStrength
        rumble(
            leftHeavy = leftTrigger * impulse * 0.55f,
            rightFine = rightTrigger * impulse * 0.90f,
            durationMs = 24,
            impulseActive = true,
        )
    }

    /**
     * Layer 4: Crisp 14ms Dashboard Micro-Haptic tick for focus shifts & tab navigation.
     */
    fun playMicroTick() {
        if (currentProfile.globalHapticStrength <= 0.05f) return
        rumble(leftHeavy = 0.08f, rightFine = 0.34f, durationMs = 14)
    }

    fun playTestPulse() {
        scope.launch {
            rumble(leftHeavy = 1.0f, rightFine = 0.35f, durationMs = 200, impulseActive = true)
            delay(230L)
            rumble(leftHeavy = 0.35f, rightFine = 1.0f, durationMs = 200, impulseActive = true)
            delay(230L)
            rumble(leftHeavy = 0.85f, rightFine = 0.85f, durationMs = 260, impulseActive = true)
        }
    }

    private fun scheduleVisualDecay(durationMs: Long) {
        decayJob?.cancel()
        decayJob = scope.launch {
            delay(durationMs + 90L)
            GamepadInputBus.updateMotorLevels(0f, 0f, false)
        }
    }

    private fun findActiveGamepad(): InputDevice? {
        val currentId = GamepadInputBus.state.value.deviceId
        if (currentId > 0) {
            InputDevice.getDevice(currentId)?.let { return it }
        }
        for (id in InputDevice.getDeviceIds()) {
            val device = InputDevice.getDevice(id) ?: continue
            if ((device.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (device.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
            ) {
                return device
            }
        }
        return null
    }

    fun release() {
        stopAudioToHaptics()
        decayJob?.cancel()
    }
}
