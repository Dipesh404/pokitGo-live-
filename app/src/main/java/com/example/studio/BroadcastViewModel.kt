package com.example.studio

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BroadcastState
import com.example.data.BroadcastUiState
import com.example.data.OverlayLoadStatus
import com.example.data.StreamSettings
import com.example.data.StreamSettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BroadcastViewModel(application: Application) : AndroidViewModel(application),
    BroadcastCallbacks {

    private val settingsRepo = StreamSettingsRepository(application)
    val controller = BroadcastController(application, this)

    private val _uiState = MutableStateFlow(
        BroadcastUiState(
            settings = settingsRepo.load(),
            targetBitrateBps = settingsRepo.load().qualityPreset.bitrateBps,
        ),
    )
    val uiState: StateFlow<BroadcastUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var bannerJob: Job? = null
    private var batteryReceiver: BroadcastReceiver? = null

    init {
        controller.updateSettings(_uiState.value.settings)
        registerBatteryReceiver(application)
    }

    private fun registerBatteryReceiver(context: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                if (level >= 0 && scale > 0) {
                    val pct = (level * 100f / scale).toInt().coerceIn(0, 100)
                    _uiState.update { it.copy(batteryPercent = pct, isCharging = charging) }
                }
            }
        }
        batteryReceiver = receiver
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initial = context.registerReceiver(receiver, filter)
        initial?.let { receiver.onReceive(context, it) }
    }

    fun saveSettings(updated: StreamSettings) {
        val clean = updated.copy(
            rtmpUrl = updated.rtmpUrl.trim(),
            streamKey = updated.streamKey.trim(),
            overlayUrl = updated.overlayUrl.trim(),
        )
        settingsRepo.save(clean)
        controller.updateSettings(clean)
        _uiState.update {
            it.copy(
                settings = clean,
                targetBitrateBps = clean.qualityPreset.bitrateBps,
            )
        }
        showBanner("Broadcast settings saved", isError = false)
    }

    fun attemptStartStream(): String? {
        val settings = _uiState.value.settings
        val rtmp = settings.rtmpUrl.trim()
        if (!rtmp.startsWith("rtmp://") && !rtmp.startsWith("rtmps://")) {
            return "Enter a valid rtmp:// or rtmps:// server URL."
        }
        if (settings.streamKey.isBlank()) {
            return "Enter your YouTube Stream Key in Stream Setup before going live."
        }
        controller.updateSettings(settings)
        controller.startStream()
        return null
    }

    fun stopStream() {
        controller.stopStream()
        stopDurationTimer()
    }

    fun toggleCamera() {
        controller.switchCamera()
    }

    fun toggleMicMute() {
        val next = !_uiState.value.isMicMuted
        controller.setMicMuted(next)
        _uiState.update { it.copy(isMicMuted = next) }
    }

    fun setInternalAudioActive(active: Boolean) {
        controller.setInternalAudioEnabled(active)
        val updatedSettings = _uiState.value.settings.copy(internalAudioEnabled = active)
        settingsRepo.save(updatedSettings)
        _uiState.update {
            it.copy(
                settings = updatedSettings,
                isInternalAudioActive = active,
            )
        }
    }

    fun toggleOverlayVisibility() {
        val next = !_uiState.value.isOverlayVisible
        controller.setOverlayVisible(next)
        _uiState.update { it.copy(isOverlayVisible = next) }
        showBanner(if (next) "Overlay visible on stream" else "Overlay hidden", isError = false)
    }

    fun setOverlayStatus(status: OverlayLoadStatus) {
        _uiState.update { it.copy(overlayLoadStatus = status) }
    }

    fun setZoom(level: Float) {
        val clamped = level.coerceIn(1.0f, _uiState.value.maxZoom)
        controller.setZoom(clamped)
        _uiState.update { it.copy(zoomLevel = clamped) }
    }

    fun setExposure(value: Int) {
        val state = _uiState.value
        val clamped = value.coerceIn(state.minExposure, state.maxExposure)
        controller.setExposure(clamped)
        _uiState.update { it.copy(exposureValue = clamped) }
    }

    fun showBanner(message: String, isError: Boolean = false) {
        bannerJob?.cancel()
        _uiState.update { it.copy(statusBannerMessage = message, isBannerError = isError) }
        bannerJob = viewModelScope.launch {
            delay(3_200L)
            _uiState.update { it.copy(statusBannerMessage = null) }
        }
    }

    private fun startDurationTimer() {
        if (timerJob?.isActive == true) return
        _uiState.update { it.copy(streamDurationSec = 0L) }
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1_000L)
                _uiState.update { it.copy(streamDurationSec = it.streamDurationSec + 1L) }
            }
        }
    }

    private fun stopDurationTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(streamDurationSec = 0L) }
    }

    // --- BroadcastCallbacks ---

    override fun onStateChanged(state: BroadcastState, message: String?, isError: Boolean) {
        _uiState.update { it.copy(broadcastState = state) }
        when (state) {
            BroadcastState.LIVE -> startDurationTimer()
            BroadcastState.OFFLINE -> stopDurationTimer()
            else -> Unit
        }
        if (!message.isNullOrBlank()) {
            showBanner(message, isError = isError)
        }
    }

    override fun onBitrateUpdated(measuredBps: Long, targetBps: Int) {
        _uiState.update {
            it.copy(
                currentBitrateBps = measuredBps,
                targetBitrateBps = targetBps,
            )
        }
    }

    override fun onFpsUpdated(fps: Int) {
        _uiState.update { it.copy(currentFps = fps) }
    }

    override fun onCameraRangeUpdated(
        maxZoom: Float,
        minExposure: Int,
        maxExposure: Int,
        currentExposure: Int,
    ) {
        _uiState.update {
            it.copy(
                maxZoom = maxZoom.coerceAtLeast(1.0f),
                minExposure = minExposure,
                maxExposure = maxExposure,
                exposureValue = currentExposure.coerceIn(minExposure, maxExposure),
            )
        }
    }

    override fun onCameraFacingChanged(isFront: Boolean) {
        _uiState.update { it.copy(isFrontCamera = isFront, zoomLevel = 1.0f) }
    }

    override fun onReconnectCountdown(secondsLeft: Int, attempt: Int) {
        _uiState.update {
            it.copy(
                reconnectCountdownSec = secondsLeft,
                reconnectAttempts = attempt,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopDurationTimer()
        bannerJob?.cancel()
        batteryReceiver?.let {
            try {
                getApplication<Application>().unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        controller.release()
    }
}
