package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BroadcastState
import com.example.data.BroadcastUiState
import com.example.data.OverlayLoadStatus
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalAmberSoft
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceGlass
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TallyRedSoft
import com.example.ui.theme.TelemetryLargeStyle
import com.example.ui.theme.TelemetryTextStyle
import java.util.Locale

@Composable
fun TelemetryHudBar(
    uiState: BroadcastUiState,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left cluster: Brand mark + Live Status Pill
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiveStatusPill(
                state = uiState.broadcastState,
                durationSec = uiState.streamDurationSec,
                reconnectCountdownSec = uiState.reconnectCountdownSec,
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = StudioSurfaceGlass,
                border = BorderStroke(1.dp, StudioBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = SignalCyan,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = uiState.settings.qualityPreset.badge.uppercase(Locale.US).let {
                            "${uiState.settings.qualityPreset.id.uppercase(Locale.US)} • $it"
                        },
                        style = TelemetryTextStyle,
                        color = StudioTextSecondary,
                    )
                }
            }
        }

        // Right cluster: Upload Bitrate, FPS, Overlay Dot, Battery, Settings Button
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = StudioSurfaceGlass,
                border = BorderStroke(1.dp, StudioBorder),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Upload Bitrate
                    val mbps = uiState.currentBitrateBps / 1_000_000f
                    val bitrateColor = when {
                        uiState.broadcastState != BroadcastState.LIVE -> StudioTextSecondary
                        mbps >= (uiState.settings.qualityPreset.bitrateBps / 1_000_000f) * 0.72f -> SignalEmerald
                        else -> SignalAmber
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = null,
                            tint = bitrateColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                stringResource(R.string.telemetry_bitrate_format),
                                mbps,
                            ),
                            style = TelemetryTextStyle,
                            color = bitrateColor,
                        )
                    }

                    HudDivider()

                    // FPS Counter
                    val fpsColor = when {
                        uiState.currentFps >= 25 -> StudioTextPrimary
                        uiState.currentFps in 1..24 -> SignalAmber
                        else -> StudioTextSecondary
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = fpsColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                stringResource(R.string.telemetry_fps_format),
                                uiState.currentFps,
                            ),
                            style = TelemetryTextStyle,
                            color = fpsColor,
                        )
                    }

                    HudDivider()

                    // Overlay Layer Status
                    val overlayDotColor = when {
                        !uiState.isOverlayVisible -> StudioTextMuted
                        uiState.overlayLoadStatus == OverlayLoadStatus.READY -> SignalCyan
                        uiState.overlayLoadStatus == OverlayLoadStatus.LOADING -> SignalAmber
                        uiState.overlayLoadStatus == OverlayLoadStatus.ERROR -> TallyRed
                        else -> StudioTextSecondary
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = overlayDotColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(overlayDotColor),
                        )
                    }

                    HudDivider()

                    // Battery Level & Warning
                    val batteryColor = when {
                        uiState.isCharging -> SignalEmerald
                        uiState.isBatteryLow -> TallyRed
                        uiState.batteryPercent <= 35 -> SignalAmber
                        else -> StudioTextPrimary
                    }
                    val batteryIcon = when {
                        uiState.isCharging -> Icons.Rounded.BatteryChargingFull
                        uiState.isBatteryLow -> Icons.Rounded.BatteryAlert
                        else -> Icons.Rounded.BatteryStd
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = batteryIcon,
                            contentDescription = null,
                            tint = batteryColor,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                stringResource(R.string.telemetry_battery_format),
                                uiState.batteryPercent,
                            ),
                            style = TelemetryTextStyle,
                            color = batteryColor,
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = StudioSurfaceGlass,
                border = BorderStroke(1.dp, StudioBorder),
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("hud_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = StudioTextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveStatusPill(
    state: BroadcastState,
    durationSec: Long,
    reconnectCountdownSec: Int,
) {
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_alpha",
    )

    val (bgColor, borderColor, dotColor, labelText, textColor) = when (state) {
        BroadcastState.OFFLINE -> StatusPillStyle(
            bg = StudioSurfaceGlass,
            border = StudioBorder,
            dot = StudioTextMuted,
            text = stringResource(R.string.status_offline),
            textColor = StudioTextSecondary,
        )
        BroadcastState.CONNECTING -> StatusPillStyle(
            bg = SignalAmberSoft,
            border = SignalAmber,
            dot = SignalAmber,
            text = stringResource(R.string.status_connecting),
            textColor = SignalAmber,
        )
        BroadcastState.LIVE -> StatusPillStyle(
            bg = TallyRedSoft,
            border = TallyRed,
            dot = TallyRed,
            text = "${stringResource(R.string.status_live)} • ${formatDuration(durationSec)}",
            textColor = StudioTextPrimary,
        )
        BroadcastState.RECONNECTING -> StatusPillStyle(
            bg = SignalAmberSoft,
            border = SignalAmber,
            dot = SignalAmber,
            text = "${stringResource(R.string.status_reconnecting)} • ${reconnectCountdownSec}s",
            textColor = SignalAmber,
        )
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.2.dp, borderColor),
        modifier = Modifier.testTag("live_status_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .alpha(
                        if (state == BroadcastState.LIVE || state == BroadcastState.RECONNECTING) {
                            pulseAlpha
                        } else {
                            1f
                        },
                    )
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = labelText,
                style = TelemetryLargeStyle.copy(fontWeight = FontWeight.Bold),
                color = textColor,
            )
        }
    }
}

@Composable
private fun HudDivider() {
    Box(
        modifier = Modifier
            .size(width = 1.dp, height = 14.dp)
            .background(StudioBorder),
    )
}

private data class StatusPillStyle(
    val bg: Color,
    val border: Color,
    val dot: Color,
    val text: String,
    val textColor: Color,
)

private fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
