package com.example.studio

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.webkit.WebView
import com.example.data.BroadcastState
import com.example.data.StreamSettings
import com.pedro.common.ConnectChecker
import com.pedro.encoder.input.gl.render.filters.AndroidViewFilterRender
import com.pedro.encoder.input.gl.render.filters.NoFilterRender
import com.pedro.encoder.input.video.CameraHelper
import com.pedro.encoder.utils.gl.TranslateTo
import com.pedro.library.rtmp.RtmpCamera2
import com.pedro.library.view.OpenGlView
import kotlin.math.roundToInt

interface BroadcastCallbacks {
    fun onStateChanged(state: BroadcastState, message: String? = null, isError: Boolean = false)
    fun onBitrateUpdated(measuredBps: Long, targetBps: Int)
    fun onFpsUpdated(fps: Int)
    fun onCameraRangeUpdated(maxZoom: Float, minExposure: Int, maxExposure: Int, currentExposure: Int)
    fun onCameraFacingChanged(isFront: Boolean)
    fun onReconnectCountdown(secondsLeft: Int, attempt: Int)
}

/**
 * Encapsulates RootEncoder [RtmpCamera2], OpenGL ES compositing with [AndroidViewFilterRender],
 * transparent [WebView] overlay binding, adaptive bitrate throttling, and 3s auto-reconnect backoff.
 */
class BroadcastController(
    private val context: Context,
    private val callbacks: BroadcastCallbacks,
) : ConnectChecker, SurfaceHolder.Callback {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioMixer = InternalAudioMixerEffect()

    private var openGlView: OpenGlView? = null
    private var rtmpCamera2: RtmpCamera2? = null
    private var overlayWebView: WebView? = null
    private var overlayFilter: AndroidViewFilterRender? = null

    private var currentSettings = StreamSettings()
    private var isOverlayVisible = true
    private var isOverlayUrlLoaded = false
    private var appliedFilterState: FilterMode = FilterMode.NONE

    private var isSurfaceReady = false
    private var isActivityResumed = true
    private var hasPermissions = false
    private var isFrontCamera = false
    private var isGlStopping = false

    private var userWantsLive = false
    private var reconnectAttempt = 0
    private var reconnectRunnable: Runnable? = null

    private var currentTargetBitrateBps = currentSettings.qualityPreset.bitrateBps
    private var lastAbrAdjustMs = 0L

    private enum class FilterMode { NONE, OVERLAY, NO_FILTER }

    init {
        AudioCaptureService.pcmSink = { data, length ->
            audioMixer.pushInternalPcm(data, length)
        }
    }

    fun attachViews(glView: OpenGlView, webView: WebView?) {
        if (this.openGlView === glView) {
            if (this.overlayWebView !== webView) {
                this.overlayWebView = webView
                overlayFilter = null
                appliedFilterState = FilterMode.NONE
                if (webView != null && isOverlayUrlLoaded) {
                    applyOverlayFilterIfNeeded(force = true)
                }
            }
            return
        }
        detachSurfaceCallback()

        this.openGlView = glView
        this.overlayWebView = webView
        this.overlayFilter = null
        this.appliedFilterState = FilterMode.NONE
        this.isGlStopping = false

        val camera = RtmpCamera2(glView, this).apply {
            setCustomAudioEffect(audioMixer)
            setFpsListener { fps ->
                mainHandler.post { callbacks.onFpsUpdated(fps) }
            }
        }
        rtmpCamera2 = camera
        glView.holder.addCallback(this)

        if (glView.holder.surface?.isValid == true) {
            isSurfaceReady = true
            mainHandler.post { startPreviewIfReady() }
        }
    }

    fun setOverlayWebView(webView: WebView?, urlLoaded: Boolean) {
        this.overlayWebView = webView
        this.isOverlayUrlLoaded = urlLoaded
        if (webView == null) {
            overlayFilter = null
        } else if (urlLoaded) {
            applyOverlayFilterIfNeeded(force = true)
        }
    }

    fun setOverlayUrlLoaded(loaded: Boolean) {
        isOverlayUrlLoaded = loaded
        applyOverlayFilterIfNeeded(force = true)
    }

    fun setPermissionsGranted(granted: Boolean) {
        hasPermissions = granted
        if (granted) {
            mainHandler.post { startPreviewIfReady() }
        }
    }

    fun updateSettings(settings: StreamSettings) {
        val presetChanged = settings.qualityPreset != currentSettings.qualityPreset
        currentSettings = settings
        currentTargetBitrateBps = settings.qualityPreset.bitrateBps
        if (presetChanged && rtmpCamera2?.isStreaming == false && isSurfaceReady && hasPermissions) {
            stopPreviewSafely()
            mainHandler.postDelayed({ startPreviewIfReady() }, 180L)
        }
    }

    fun setOverlayVisible(visible: Boolean) {
        isOverlayVisible = visible
        applyOverlayFilterIfNeeded(force = true)
    }

    fun setMicMuted(muted: Boolean) {
        audioMixer.setMicMuted(muted)
        val camera = rtmpCamera2 ?: return
        if (!AudioCaptureService.isServiceRunning.get()) {
            if (muted) camera.disableAudio() else camera.enableAudio()
        } else {
            // Keep audio encoder running so sponsor video ad sound streams even when mic is muted
            camera.enableAudio()
        }
    }

    fun setInternalAudioEnabled(enabled: Boolean) {
        audioMixer.setInternalAudioEnabled(enabled)
        if (enabled) {
            rtmpCamera2?.enableAudio()
        }
    }

    fun startStream(): Boolean {
        val camera = rtmpCamera2 ?: return false
        if (!hasPermissions) {
            callbacks.onStateChanged(BroadcastState.OFFLINE, "Camera & Mic permission required", true)
            return false
        }
        val endpoint = currentSettings.buildPublishEndpoint()
        if (!camera.isStreaming) {
            val preset = currentSettings.qualityPreset
            val rotation = CameraHelper.getCameraOrientation(context)
            val audioPrepared = camera.prepareAudio(
                128 * 1024,
                AudioCaptureService.SAMPLE_RATE,
                true,
            )
            val videoPrepared = camera.prepareVideo(
                preset.width,
                preset.height,
                preset.fps,
                preset.bitrateBps,
                rotation,
            )
            if (audioPrepared && videoPrepared) {
                userWantsLive = true
                reconnectAttempt = 0
                cancelReconnect()
                currentTargetBitrateBps = preset.bitrateBps
                callbacks.onStateChanged(BroadcastState.CONNECTING)
                applyOverlayFilterIfNeeded(force = false)
                camera.startStream(endpoint)
                return true
            } else {
                callbacks.onStateChanged(
                    BroadcastState.OFFLINE,
                    "Failed to initialize H.264/AAC encoder for ${preset.title}",
                    true,
                )
                return false
            }
        }
        return true
    }

    fun stopStream() {
        userWantsLive = false
        reconnectAttempt = 0
        cancelReconnect()
        val camera = rtmpCamera2
        if (camera?.isStreaming == true) {
            try {
                camera.stopStream()
            } catch (_: Exception) {
            }
        }
        callbacks.onStateChanged(BroadcastState.OFFLINE)
        callbacks.onBitrateUpdated(0L, currentSettings.qualityPreset.bitrateBps)
    }

    fun switchCamera() {
        val camera = rtmpCamera2 ?: return
        try {
            camera.switchCamera()
            isFrontCamera = !isFrontCamera
            callbacks.onCameraFacingChanged(isFrontCamera)
            mainHandler.postDelayed({ syncCameraRanges() }, 250L)
        } catch (_: Exception) {
            callbacks.onStateChanged(
                if (camera.isStreaming) BroadcastState.LIVE else BroadcastState.OFFLINE,
                "Unable to switch camera on this device",
                true,
            )
        }
    }

    fun setZoom(level: Float) {
        val camera = rtmpCamera2 ?: return
        try {
            val range = camera.zoomRange
            val target = if (range != null) {
                level.coerceIn(range.lower, range.upper)
            } else {
                level.coerceIn(1.0f, 8.0f)
            }
            camera.setZoom(target)
        } catch (_: Exception) {
        }
    }

    fun handlePinchZoom(event: MotionEvent) {
        try {
            rtmpCamera2?.setZoom(event)
        } catch (_: Exception) {
        }
    }

    fun setExposure(value: Int) {
        val camera = rtmpCamera2 ?: return
        try {
            val clamped = value.coerceIn(camera.minExposure, camera.maxExposure)
            camera.exposure = clamped
        } catch (_: Exception) {
        }
    }

    private fun startPreviewIfReady() {
        val camera = rtmpCamera2 ?: return
        if (!hasPermissions || !isSurfaceReady || !isActivityResumed || isGlStopping) return
        val surface = openGlView?.holder?.surface
        if (surface == null || !surface.isValid) return

        try {
            val preset = currentSettings.qualityPreset
            if (!camera.isOnPreview) {
                val facing = if (isFrontCamera) CameraHelper.Facing.FRONT else CameraHelper.Facing.BACK
                camera.startPreview(facing, preset.width, preset.height)
                // Wait briefly for OpenGlView's EGL thread to spin up before attaching any filter
                mainHandler.postDelayed({
                    if (isSurfaceReady && !isGlStopping) {
                        applyOverlayFilterIfNeeded(force = false)
                        syncCameraRanges()
                    }
                }, 350L)
            }
        } catch (_: Exception) {
        }
    }

    private fun stopPreviewSafely() {
        val camera = rtmpCamera2 ?: return
        if (isGlStopping) return
        if (!camera.isOnPreview) return
        isGlStopping = true
        try {
            appliedFilterState = FilterMode.NONE
            camera.stopPreview()
        } catch (_: Exception) {
        } finally {
            isGlStopping = false
        }
    }

    private fun applyOverlayFilterIfNeeded(force: Boolean) {
        val camera = rtmpCamera2 ?: return
        if (!isSurfaceReady || isGlStopping) return
        if (!camera.isOnPreview && !camera.isStreaming) return

        val desiredMode = if (isOverlayVisible && overlayWebView != null && isOverlayUrlLoaded) {
            FilterMode.OVERLAY
        } else {
            FilterMode.NO_FILTER
        }

        if (!force && desiredMode == appliedFilterState) return
        if (desiredMode == FilterMode.NO_FILTER && appliedFilterState == FilterMode.NONE) {
            appliedFilterState = FilterMode.NO_FILTER
            return
        }

        mainHandler.post {
            try {
                if (!isSurfaceReady || isGlStopping) return@post
                val activeCam = rtmpCamera2 ?: return@post
                if (!activeCam.isOnPreview && !activeCam.isStreaming) return@post

                if (desiredMode == FilterMode.OVERLAY) {
                    val webView = overlayWebView ?: return@post
                    val filter = overlayFilter ?: AndroidViewFilterRender().also { created ->
                        created.setView(webView)
                        created.setScale(100f, 100f)
                        created.setPosition(TranslateTo.CENTER)
                        overlayFilter = created
                    }
                    activeCam.glInterface.setFilter(filter)
                    appliedFilterState = FilterMode.OVERLAY
                } else {
                    activeCam.glInterface.setFilter(NoFilterRender())
                    appliedFilterState = FilterMode.NO_FILTER
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun syncCameraRanges() {
        val camera = rtmpCamera2 ?: return
        if (!camera.isOnPreview && !camera.isStreaming) return
        try {
            val zoomUpper = camera.zoomRange?.upper?.coerceIn(1.0f, 8.0f) ?: 8.0f
            val minExp = camera.minExposure
            val maxExp = camera.maxExposure
            val curExp = camera.exposure
            callbacks.onCameraRangeUpdated(zoomUpper, minExp, maxExp, curExp)
        } catch (_: Exception) {
        }
    }

    private fun adjustAdaptiveBitrate(measuredBps: Long) {
        val camera = rtmpCamera2 ?: return
        if (!currentSettings.adaptiveBitrateEnabled || !camera.isStreaming || measuredBps <= 0L) return

        val now = System.currentTimeMillis()
        if (now - lastAbrAdjustMs < 2_500L) return

        val preset = currentSettings.qualityPreset
        val maxBps = preset.bitrateBps
        val minBps = preset.minAdaptiveBps

        val newTarget = when {
            measuredBps < (currentTargetBitrateBps * 0.72f) && currentTargetBitrateBps > minBps -> {
                (currentTargetBitrateBps * 0.80f).roundToInt().coerceAtLeast(minBps)
            }
            measuredBps > (currentTargetBitrateBps * 0.94f) && currentTargetBitrateBps < maxBps -> {
                (currentTargetBitrateBps * 1.12f).roundToInt().coerceAtMost(maxBps)
            }
            else -> currentTargetBitrateBps
        }

        if (newTarget != currentTargetBitrateBps) {
            currentTargetBitrateBps = newTarget
            lastAbrAdjustMs = now
            try {
                camera.setVideoBitrateOnFly(newTarget)
            } catch (_: Exception) {
            }
        }
    }

    private fun scheduleReconnect(reason: String) {
        if (!userWantsLive || !currentSettings.autoReconnectEnabled) {
            userWantsLive = false
            callbacks.onStateChanged(BroadcastState.OFFLINE, reason, true)
            return
        }
        cancelReconnect()
        reconnectAttempt++
        var secondsLeft = RECONNECT_DELAY_SECONDS

        val ticker = object : Runnable {
            override fun run() {
                if (!userWantsLive) return
                if (secondsLeft > 0) {
                    callbacks.onStateChanged(BroadcastState.RECONNECTING, reason, true)
                    callbacks.onReconnectCountdown(secondsLeft, reconnectAttempt)
                    secondsLeft--
                    mainHandler.postDelayed(this, 1_000L)
                } else {
                    callbacks.onReconnectCountdown(0, reconnectAttempt)
                    val camera = rtmpCamera2
                    if (camera != null && !camera.isStreaming) {
                        startStream()
                    }
                }
            }
        }
        reconnectRunnable = ticker
        mainHandler.post(ticker)
    }

    private fun cancelReconnect() {
        reconnectRunnable?.let { mainHandler.removeCallbacks(it) }
        reconnectRunnable = null
    }

    private fun detachSurfaceCallback() {
        openGlView?.holder?.removeCallback(this)
    }

    fun onPause() {
        isActivityResumed = false
        val camera = rtmpCamera2 ?: return
        if (!camera.isStreaming) {
            stopPreviewSafely()
        }
    }

    fun onResume() {
        isActivityResumed = true
        mainHandler.post { startPreviewIfReady() }
    }

    fun release() {
        userWantsLive = false
        isActivityResumed = false
        isSurfaceReady = false
        cancelReconnect()
        mainHandler.removeCallbacksAndMessages(null)
        AudioCaptureService.pcmSink = null
        detachSurfaceCallback()
        try {
            rtmpCamera2?.let {
                if (it.isStreaming) it.stopStream()
                if (it.isOnPreview) it.stopPreview()
            }
        } catch (_: Exception) {
        }
        overlayFilter = null
        appliedFilterState = FilterMode.NONE
        rtmpCamera2 = null
        openGlView = null
        overlayWebView = null
    }

    // --- SurfaceHolder.Callback ---

    override fun surfaceCreated(holder: SurfaceHolder) = Unit

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        isSurfaceReady = true
        mainHandler.post { startPreviewIfReady() }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        isSurfaceReady = false
        val camera = rtmpCamera2 ?: return
        if (camera.isStreaming && !userWantsLive) {
            try {
                camera.stopStream()
            } catch (_: Exception) {
            }
        }
        stopPreviewSafely()
    }

    // --- ConnectChecker ---

    override fun onConnectionStarted(url: String) {
        mainHandler.post {
            callbacks.onStateChanged(BroadcastState.CONNECTING)
        }
    }

    override fun onConnectionSuccess() {
        mainHandler.post {
            reconnectAttempt = 0
            cancelReconnect()
            callbacks.onStateChanged(BroadcastState.LIVE, "Connected to YouTube Live", false)
        }
    }

    override fun onConnectionFailed(reason: String) {
        mainHandler.post {
            try {
                rtmpCamera2?.stopStream()
            } catch (_: Exception) {
            }
            scheduleReconnect("Connection failed: $reason")
        }
    }

    override fun onNewBitrate(bitrate: Long) {
        mainHandler.post {
            adjustAdaptiveBitrate(bitrate)
            callbacks.onBitrateUpdated(bitrate, currentTargetBitrateBps)
        }
    }

    override fun onDisconnect() {
        mainHandler.post {
            if (userWantsLive) {
                scheduleReconnect("Stream disconnected")
            } else {
                callbacks.onStateChanged(BroadcastState.OFFLINE)
                callbacks.onBitrateUpdated(0L, currentSettings.qualityPreset.bitrateBps)
            }
        }
    }

    override fun onAuthError() {
        mainHandler.post {
            userWantsLive = false
            cancelReconnect()
            try {
                rtmpCamera2?.stopStream()
            } catch (_: Exception) {
            }
            callbacks.onStateChanged(BroadcastState.OFFLINE, "RTMP authentication error", true)
        }
    }

    override fun onAuthSuccess() {
        mainHandler.post {
            callbacks.onStateChanged(BroadcastState.CONNECTING)
        }
    }

    companion object {
        const val RECONNECT_DELAY_SECONDS = 3
    }
}
