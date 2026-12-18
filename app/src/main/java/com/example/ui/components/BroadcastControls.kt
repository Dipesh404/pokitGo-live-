package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BroadcastState
import com.example.data.BroadcastUiState
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalCyanSoft
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceGlass
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedSoft
import com.example.ui.theme.TelemetryTextStyle
import java.util.Locale

@Composable
fun RightEdgeZoomAndGoLive(
    uiState: BroadcastUiState,
    showExposureSlider: Boolean,
    onZoomChange: (Float) -> Unit,
    onExposureChange: (Int) -> Unit,
    onToggleExposure: () -> Unit,
    onGoLiveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Optional pop-out Exposure Slider
        AnimatedVisibility(
            visible = showExposureSlider,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
            exit = fadeOut(),
        ) {
            VerticalCameraSliderPill(
                label = String.format(
                    Locale.US,
                    stringResource(R.string.hud_exposure_label),
                    uiState.exposureValue,
                ),
                value = uiState.exposureValue.toFloat(),
                range = uiState.minExposure.toFloat()..uiState.maxExposure.toFloat(),
                accentColor = SignalAmber,
                contentDesc = stringResource(R.string.cd_exposure_slider),
                testTag = "exposure_slider",
                onValueChange = { onExposureChange(it.toInt()) },
            )
        }

        // Digital Zoom Slider (1.0x to 8.0x)
        VerticalCameraSliderPill(
            label = String.format(
                Locale.US,
                stringResource(R.string.telemetry_zoom_format),
                uiState.zoomLevel,
            ),
            value = uiState.zoomLevel,
            range = 1.0f..uiState.maxZoom.coerceAtLeast(1.5f),
            accentColor = SignalCyan,
            contentDesc = stringResource(R.string.cd_zoom_slider),
            testTag = "zoom_slider",
            onValueChange = onZoomChange,
        )

        // Primary GO LIVE / STOP button + quick Exposure toggle
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GoLiveCircularButton(
                broadcastState = uiState.broadcastState,
                onClick = onGoLiveClick,
            )

            Surface(
                shape = CircleShape,
                color = if (showExposureSlider) SignalCyanSoft else StudioSurfaceGlass,
                border = BorderStroke(1.dp, if (showExposureSlider) SignalCyan else StudioBorder),
            ) {
                IconButton(
                    onClick = onToggleExposure,
                    modifier = Modifier.testTag("exposure_toggle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Exposure,
                        contentDescription = stringResource(R.string.cd_toggle_exposure),
                        tint = if (showExposureSlider) SignalCyan else StudioTextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalCameraSliderPill(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    contentDesc: String,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = StudioSurfaceGlass,
        border = BorderStroke(1.dp, StudioBorder),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = TelemetryTextStyle.copy(fontSize = 11.sp),
                color = accentColor,
            )
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = StudioTextPrimary,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = StudioBorder,
                ),
                modifier = Modifier
                    .testTag(testTag)
                    .semantics { contentDescription = contentDesc }
                    .graphicsLayer {
                        rotationZ = 270f
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(
                            Constraints(
                                minWidth = constraints.minHeight,
                                maxWidth = constraints.maxHeight,
                                minHeight = constraints.minWidth,
                                maxHeight = constraints.maxHeight,
                            ),
                        )
                        layout(placeable.height, placeable.width) {
                            placeable.place(
                                x = -(placeable.width - placeable.height) / 2,
                                y = -(placeable.height - placeable.width) / 2,
                            )
                        }
                    }
                    .width(136.dp)
                    .height(44.dp),
            )
        }
    }
}

@Composable
fun GoLiveCircularButton(
    broadcastState: BroadcastState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = broadcastState == BroadcastState.LIVE ||
        broadcastState == BroadcastState.CONNECTING ||
        broadcastState == BroadcastState.RECONNECTING

    val innerColor by animateColorAsState(
        targetValue = when (broadcastState) {
            BroadcastState.LIVE -> TallyRed
            BroadcastState.CONNECTING, BroadcastState.RECONNECTING -> SignalAmber
            BroadcastState.OFFLINE -> TallyRed
        },
        label = "go_live_color",
    )

    val cdText = stringResource(
        if (isLive) R.string.cd_stop_stream else R.string.cd_go_live,
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(if (isLive) TallyRedSoft else StudioSurfaceGlass)
                .border(
                    width = 3.dp,
                    color = if (isLive) innerColor else StudioTextPrimary,
                    shape = CircleShape,
                )
                .clickable(onClick = onClick)
                .testTag("go_live_button")
                .semantics { contentDescription = cdText },
        ) {
            if (isLive) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(innerColor),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = null,
                        tint = StudioTextPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(innerColor),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = StudioSurfaceGlass,
            border = BorderStroke(1.dp, StudioBorder),
        ) {
            Text(
                text = stringResource(if (isLive) R.string.label_stop else R.string.label_go_live),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isLive) TallyRed else StudioTextPrimary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
fun FloatingBroadcastDock(
    uiState: BroadcastUiState,
    onSwitchCamera: () -> Unit,
    onToggleMic: () -> Unit,
    onOpenAudioMixer: () -> Unit,
    onToggleOverlay: () -> Unit,
    onReloadOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = StudioSurfaceGlass,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockIconButton(
                icon = Icons.Rounded.Cameraswitch,
                contentDescription = stringResource(R.string.cd_switch_camera),
                isHighlighted = uiState.isFrontCamera,
                highlightColor = SignalCyan,
                testTag = "switch_camera_button",
                onClick = onSwitchCamera,
            )

            DockIconButton(
                icon = if (uiState.isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                contentDescription = stringResource(R.string.cd_mute_mic),
                isHighlighted = uiState.isMicMuted,
                highlightColor = TallyRed,
                testTag = "mute_mic_button",
                onClick = onToggleMic,
            )

            DockIconButton(
                icon = if (uiState.isInternalAudioActive) Icons.Rounded.GraphicEq else Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.cd_audio_mixer),
                isHighlighted = uiState.isInternalAudioActive,
                highlightColor = SignalCyan,
                testTag = "audio_mixer_button",
                onClick = onOpenAudioMixer,
            )

            DockDivider()

            DockIconButton(
                icon = if (uiState.isOverlayVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                contentDescription = stringResource(R.string.cd_toggle_overlay),
                isHighlighted = uiState.isOverlayVisible,
                highlightColor = SignalCyan,
                testTag = "toggle_overlay_button",
                onClick = onToggleOverlay,
            )

            DockIconButton(
                icon = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.cd_reload_overlay),
                isHighlighted = false,
                highlightColor = SignalCyan,
                testTag = "reload_overlay_button",
                onClick = onReloadOverlay,
            )
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    isHighlighted: Boolean,
    highlightColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor = if (isHighlighted) highlightColor.copy(alpha = 0.22f) else Color.Transparent
    val tint = if (isHighlighted) highlightColor else StudioTextPrimary

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .testTag(testTag)
            .semantics { this.contentDescription = contentDescription },
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun DockDivider() {
    Box(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .width(1.dp)
            .height(22.dp)
            .background(StudioBorder),
    )
}
