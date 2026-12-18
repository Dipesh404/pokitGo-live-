package com.example.ui

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.BroadcastState
import com.example.data.BroadcastUiState
import com.example.data.OverlayLoadStatus
import com.example.data.StreamSettings
import com.example.studio.BroadcastController
import com.example.studio.OverlayWebViewFactory
import com.example.ui.components.AudioMixerDialog
import com.example.ui.components.FloatingBroadcastDock
import com.example.ui.components.RightEdgeZoomAndGoLive
import com.example.ui.components.StopStreamConfirmDialog
import com.example.ui.components.StreamSetupDrawer
import com.example.ui.components.TelemetryHudBar
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberSoft
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.StudioSurfaceGlassStrong
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedSoft
import com.pedro.library.view.OpenGlView
import kotlinx.coroutines.delay

@SuppressLint("ClickableViewAccessibility")
@Composable
fun BroadcastStudioScreen(
    uiState: BroadcastUiState,
    controller: BroadcastController,
    onSaveSettings: (StreamSettings) -> Unit,
    onStartStream: () -> String?,
    onStopStream: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleMic: () -> Unit,
    onRequestInternalAudio: (Boolean) -> Unit,
    onToggleOverlay: () -> Unit,
    onOverlayStatusChanged: (OverlayLoadStatus) -> Unit,
    onZoomChange: (Float) -> Unit,
    onExposureChange: (Int) -> Unit,
    onShowMessage: (String, Boolean) -> Unit,
) {
    val context = LocalContext.current

    var controlsVisible by remember { mutableStateOf(true) }
    var lastInteractionMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showSetupDrawer by remember { mutableStateOf(false) }
    var showAudioMixer by remember { mutableStateOf(false) }
    var showStopConfirm by remember { mutableStateOf(false) }
    var showExposureSlider by remember { mutableStateOf(false) }

    val wakeControls: () -> Unit = {
        controlsVisible = true
        lastInteractionMs = System.currentTimeMillis()
    }

    // Auto-hide broadcast controls after 5 seconds of inactivity
    LaunchedEffect(controlsVisible, lastInteractionMs, showSetupDrawer, showAudioMixer, showStopConfirm) {
        if (controlsVisible && !showSetupDrawer && !showAudioMixer && !showStopConfirm) {
            delay(AUTO_HIDE_DELAY_MS)
            controlsVisible = false
        }
    }

    // Transparent hardware-accelerated WebView backing AndroidViewFilterRender
    val overlayWebView = remember(context) {
        OverlayWebViewFactory.create(context, onOverlayStatusChanged).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    val openGlView = remember(context) {
        OpenGlView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setOnTouchListener { _, event ->
                if (event.pointerCount > 1) {
                    controller.handlePinchZoom(event)
                }
                false
            }
        }
    }

    val loadOverlayUrl: (String) -> Unit = { rawUrl ->
        val cleaned = rawUrl.trim()
        if (OverlayWebViewFactory.isSafeWebUrl(cleaned) && cleaned != StreamSettings.DEFAULT_OVERLAY_URL) {
            onOverlayStatusChanged(OverlayLoadStatus.LOADING)
            overlayWebView.clearCache(true)
            overlayWebView.loadUrl(cleaned)
            controller.setOverlayUrlLoaded(true)
        } else if (cleaned == StreamSettings.DEFAULT_OVERLAY_URL) {
            onOverlayStatusChanged(OverlayLoadStatus.IDLE)
            controller.setOverlayUrlLoaded(false)
        } else {
            onOverlayStatusChanged(OverlayLoadStatus.ERROR)
            controller.setOverlayUrlLoaded(false)
            onShowMessage("Overlay URL must start with http:// or https://", true)
        }
    }

    // Load initial overlay URL once attached (skip placeholder URL to avoid unnecessary Chromium startup)
    LaunchedEffect(uiState.settings.overlayUrl) {
        val url = uiState.settings.overlayUrl.trim()
        if (url.isNotBlank() && url != StreamSettings.DEFAULT_OVERLAY_URL) {
            loadOverlayUrl(url)
        } else {
            onOverlayStatusChanged(OverlayLoadStatus.IDLE)
            controller.setOverlayUrlLoaded(false)
        }
    }

    DisposableEffect(openGlView, overlayWebView) {
        controller.attachViews(openGlView, overlayWebView)
        onDispose {
            controller.setOverlayWebView(null, urlLoaded = false)
            overlayWebView.stopLoading()
            overlayWebView.destroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioVoid),
    ) {
        // 1. Live WebView sits UNDER OpenGlView so Chromium draws frames & plays .mp4 ads
        // without double-rendering on top of the composited OpenGL preview.
        AndroidView(
            factory = { overlayWebView },
            modifier = Modifier.fillMaxSize(),
        )

        // 2. Full-screen OpenGL Camera2 preview with real-time overlay.html composited inside
        AndroidView(
            factory = { openGlView },
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = wakeControls,
                ),
        )

        // Subtle edge vignettes so HUD stays crisp in bright outdoor stadium sunlight
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x8805080F),
                            0.2f to Color.Transparent,
                            0.8f to Color.Transparent,
                            1f to Color(0x8805080F),
                        ),
                    ),
            )
        }

        // 3. Always-visible safety badges when critical (low battery / reconnecting)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top Telemetry HUD (auto-hides after 5s, stays visible when LIVE reconnecting)
            AnimatedVisibility(
                visible = controlsVisible || uiState.broadcastState == BroadcastState.RECONNECTING,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                TelemetryHudBar(
                    uiState = uiState,
                    onOpenSettings = {
                        wakeControls()
                        showSetupDrawer = true
                    },
                )
            }

            // Right-edge Zoom Slider + Exposure Toggle + Circular GO LIVE / STOP button
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                RightEdgeZoomAndGoLive(
                    uiState = uiState,
                    showExposureSlider = showExposureSlider,
                    onZoomChange = {
                        wakeControls()
                        onZoomChange(it)
                    },
                    onExposureChange = {
                        wakeControls()
                        onExposureChange(it)
                    },
                    onToggleExposure = {
                        wakeControls()
                        showExposureSlider = !showExposureSlider
                    },
                    onGoLiveClick = {
                        wakeControls()
                        if (uiState.isLiveOrConnecting) {
                            showStopConfirm = true
                        } else {
                            val validationError = onStartStream()
                            if (validationError != null) {
                                onShowMessage(validationError, true)
                                showSetupDrawer = true
                            }
                        }
                    },
                )
            }

            // Bottom Floating Broadcast Controls Dock
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            ) {
                FloatingBroadcastDock(
                    uiState = uiState,
                    onSwitchCamera = {
                        wakeControls()
                        onSwitchCamera()
                    },
                    onToggleMic = {
                        wakeControls()
                        onToggleMic()
                    },
                    onOpenAudioMixer = {
                        wakeControls()
                        showAudioMixer = true
                    },
                    onToggleOverlay = {
                        wakeControls()
                        onToggleOverlay()
                    },
                    onReloadOverlay = {
                        wakeControls()
                        loadOverlayUrl(uiState.settings.overlayUrl)
                        onShowMessage("Reloading overlay...", false)
                    },
                )
            }

            // Transient Status Banner / Low Battery Alert
            val bannerText = uiState.statusBannerMessage ?: when {
                uiState.isBatteryLow -> stringResource(R.string.hud_battery_low, uiState.batteryPercent)
                else -> null
            }
            AnimatedVisibility(
                visible = bannerText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 60.dp),
            ) {
                if (bannerText != null) {
                    val isError = uiState.isBannerError
                    val isBatteryWarn = uiState.statusBannerMessage == null && uiState.isBatteryLow
                    val bg = when {
                        isError -> TallyRedSoft
                        isBatteryWarn -> SignalAmberSoft
                        else -> StudioSurfaceGlassStrong
                    }
                    val border = when {
                        isError -> TallyRed
                        isBatteryWarn -> SignalAmber
                        else -> SignalCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = bg,
                        border = BorderStroke(1.dp, border),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    isError -> Icons.Rounded.ErrorOutline
                                    isBatteryWarn -> Icons.Rounded.BatteryAlert
                                    else -> Icons.Rounded.Info
                                },
                                contentDescription = null,
                                tint = border,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = bannerText,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTextPrimary,
                            )
                        }
                    }
                }
            }
        }

        // 4. Stream Setup Slide-Over Drawer
        AnimatedVisibility(
            visible = showSetupDrawer,
            enter = slideInHorizontally { it } + fadeIn(),
            exit = slideOutHorizontally { it } + fadeOut(),
        ) {
            StreamSetupDrawer(
                initialSettings = uiState.settings,
                overlayStatus = uiState.overlayLoadStatus,
                onSave = { updated ->
                    onSaveSettings(updated)
                    if (updated.overlayUrl != uiState.settings.overlayUrl) {
                        loadOverlayUrl(updated.overlayUrl)
                    }
                    showSetupDrawer = false
                    wakeControls()
                },
                onReloadOverlay = { url ->
                    loadOverlayUrl(url)
                },
                onDismiss = {
                    showSetupDrawer = false
                    wakeControls()
                },
            )
        }

        // 5. Audio Mixer Dialog
        if (showAudioMixer) {
            AudioMixerDialog(
                isMicMuted = uiState.isMicMuted,
                isInternalAudioActive = uiState.isInternalAudioActive,
                onToggleMic = onToggleMic,
                onToggleInternalAudio = onRequestInternalAudio,
                onDismiss = {
                    showAudioMixer = false
                    wakeControls()
                },
            )
        }

        // 6. Stop Stream Confirmation Dialog
        if (showStopConfirm) {
            StopStreamConfirmDialog(
                onConfirmStop = {
                    showStopConfirm = false
                    onStopStream()
                    wakeControls()
                },
                onDismiss = {
                    showStopConfirm = false
                    wakeControls()
                },
            )
        }
    }
}

private const val AUTO_HIDE_DELAY_MS = 5_000L
