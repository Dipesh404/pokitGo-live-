package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OverlayLoadStatus
import com.example.data.StreamSettings
import com.example.data.VideoQualityPreset
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.SignalCyanSoft
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioScrim
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceGlassStrong
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextMuted
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TallyRed
import com.example.ui.theme.TelemetryTextStyle

@Composable
fun StreamSetupDrawer(
    initialSettings: StreamSettings,
    overlayStatus: OverlayLoadStatus,
    onSave: (StreamSettings) -> Unit,
    onReloadOverlay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var rtmpUrl by remember(initialSettings) { mutableStateOf(initialSettings.rtmpUrl) }
    var streamKey by remember(initialSettings) { mutableStateOf(initialSettings.streamKey) }
    var overlayUrl by remember(initialSettings) { mutableStateOf(initialSettings.overlayUrl) }
    var selectedQuality by remember(initialSettings) { mutableStateOf(initialSettings.qualityPreset) }
    var adaptiveBitrate by remember(initialSettings) { mutableStateOf(initialSettings.adaptiveBitrateEnabled) }
    var autoReconnect by remember(initialSettings) { mutableStateOf(initialSettings.autoReconnectEnabled) }
    var showStreamKey by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioScrim),
    ) {
        // Clickable scrim to dismiss
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onDismiss),
        )

        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .widthIn(max = 440.dp)
                .fillMaxWidth(0.62f)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
            color = StudioSurfaceGlassStrong,
            border = BorderStroke(1.dp, StudioBorder),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.setup_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = StudioTextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.studio_brand_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextMuted,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close_settings),
                            tint = StudioTextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    SectionLabel(stringResource(R.string.setup_rtmp_section))

                    OutlinedTextField(
                        value = rtmpUrl,
                        onValueChange = { rtmpUrl = it },
                        label = { Text(stringResource(R.string.setup_rtmp_url_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = SignalCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = studioTextFieldColors(),
                        textStyle = TelemetryTextStyle.copy(color = StudioTextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rtmp_url_input"),
                    )

                    OutlinedTextField(
                        value = streamKey,
                        onValueChange = { streamKey = it },
                        label = { Text(stringResource(R.string.setup_stream_key_label)) },
                        placeholder = { Text(stringResource(R.string.setup_stream_key_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = TallyRed,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = { showStreamKey = !showStreamKey },
                                modifier = Modifier.testTag("toggle_stream_key_button"),
                            ) {
                                Icon(
                                    imageVector = if (showStreamKey) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = stringResource(R.string.cd_toggle_key_visibility),
                                    tint = StudioTextSecondary,
                                )
                            }
                        },
                        visualTransformation = if (showStreamKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        singleLine = true,
                        colors = studioTextFieldColors(),
                        textStyle = TelemetryTextStyle.copy(color = StudioTextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_key_input"),
                    )

                    SectionLabel(stringResource(R.string.setup_overlay_section))

                    OutlinedTextField(
                        value = overlayUrl,
                        onValueChange = { overlayUrl = it },
                        label = { Text(stringResource(R.string.setup_overlay_url_label)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = SignalCyan,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = studioTextFieldColors(),
                        textStyle = TelemetryTextStyle.copy(color = StudioTextPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overlay_url_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OverlayStatusBadge(overlayStatus)
                        OutlinedButton(
                            onClick = { onReloadOverlay(overlayUrl.trim()) },
                            border = BorderStroke(1.dp, SignalCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCyan),
                            modifier = Modifier.testTag("drawer_reload_overlay_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.setup_overlay_reload),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.setup_overlay_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTextMuted,
                    )

                    SectionLabel(stringResource(R.string.setup_quality_section))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        VideoQualityPreset.entries.forEach { preset ->
                            QualityPresetCard(
                                preset = preset,
                                isSelected = preset == selectedQuality,
                                isRecommended = preset == VideoQualityPreset.HD_720P,
                                onClick = { selectedQuality = preset },
                            )
                        }
                    }

                    ToggleSettingRow(
                        title = stringResource(R.string.setup_adaptive_bitrate),
                        subtitle = stringResource(R.string.setup_adaptive_bitrate_desc),
                        checked = adaptiveBitrate,
                        testTag = "adaptive_bitrate_switch",
                        onCheckedChange = { adaptiveBitrate = it },
                    )

                    ToggleSettingRow(
                        title = stringResource(R.string.setup_auto_reconnect),
                        subtitle = stringResource(R.string.setup_auto_reconnect_desc),
                        checked = autoReconnect,
                        testTag = "auto_reconnect_switch",
                        onCheckedChange = { autoReconnect = it },
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Sticky Save Button
                Button(
                    onClick = {
                        onSave(
                            initialSettings.copy(
                                rtmpUrl = rtmpUrl.trim(),
                                streamKey = streamKey.trim(),
                                overlayUrl = overlayUrl.trim(),
                                qualityPreset = selectedQuality,
                                adaptiveBitrateEnabled = adaptiveBitrate,
                                autoReconnectEnabled = autoReconnect,
                            ),
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalCyan,
                        contentColor = StudioVoid,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.setup_save_button),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = SignalCyan,
    )
}

@Composable
private fun QualityPresetCard(
    preset: VideoQualityPreset,
    isSelected: Boolean,
    isRecommended: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) SignalCyanSoft else StudioSurfaceHigh,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) SignalCyan else StudioBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("quality_preset_${preset.id}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudioTextPrimary,
                    )
                    if (isRecommended) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SignalEmerald.copy(alpha = 0.2f),
                        ) {
                            Text(
                                text = "REC",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary,
                )
            }
            Text(
                text = preset.badge,
                style = TelemetryTextStyle,
                color = if (isSelected) SignalCyan else StudioTextSecondary,
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = StudioTextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTextSecondary,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = StudioVoid,
                    checkedTrackColor = SignalCyan,
                    uncheckedThumbColor = StudioTextSecondary,
                    uncheckedTrackColor = StudioSurfaceHigh,
                ),
                modifier = Modifier.testTag(testTag),
            )
        }
    }
}

@Composable
private fun OverlayStatusBadge(status: OverlayLoadStatus) {
    val (color, icon, label) = when (status) {
        OverlayLoadStatus.READY -> Triple(SignalEmerald, Icons.Rounded.CheckCircle, R.string.hud_overlay_loaded)
        OverlayLoadStatus.LOADING -> Triple(SignalAmber, Icons.Rounded.Refresh, R.string.hud_overlay_reloading)
        OverlayLoadStatus.ERROR -> Triple(TallyRed, Icons.Rounded.ErrorOutline, R.string.hud_overlay_error)
        OverlayLoadStatus.IDLE -> Triple(StudioTextSecondary, Icons.Rounded.Layers, R.string.hud_overlay_hidden)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(15.dp))
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.bodySmall,
            color = color,
        )
    }
}

@Composable
private fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = SignalCyan,
    unfocusedBorderColor = StudioBorder,
    focusedLabelColor = SignalCyan,
    unfocusedLabelColor = StudioTextSecondary,
    cursorColor = SignalCyan,
    focusedContainerColor = StudioSurface,
    unfocusedContainerColor = StudioSurface,
    focusedTextColor = StudioTextPrimary,
    unfocusedTextColor = StudioTextPrimary,
    focusedPlaceholderColor = StudioTextMuted,
    unfocusedPlaceholderColor = StudioTextMuted,
)
