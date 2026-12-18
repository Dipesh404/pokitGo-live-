package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCyan
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceHigh
import com.example.ui.theme.StudioTextPrimary
import com.example.ui.theme.StudioTextSecondary
import com.example.ui.theme.StudioVoid
import com.example.ui.theme.TallyRed

@Composable
fun StopStreamConfirmDialog(
    onConfirmStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        iconContentColor = TallyRed,
        titleContentColor = StudioTextPrimary,
        textContentColor = StudioTextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Rounded.StopCircle,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dialog_stop_title),
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.dialog_stop_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmStop,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TallyRed,
                    contentColor = StudioTextPrimary,
                ),
                modifier = Modifier.testTag("confirm_stop_stream_button"),
            ) {
                Text(stringResource(R.string.dialog_stop_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_stop_stream_button"),
            ) {
                Text(
                    text = stringResource(R.string.dialog_stop_cancel),
                    color = StudioTextSecondary,
                )
            }
        },
    )
}

@Composable
fun AudioMixerDialog(
    isMicMuted: Boolean,
    isInternalAudioActive: Boolean,
    onToggleMic: () -> Unit,
    onToggleInternalAudio: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val supportsInternalCapture = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurface,
        titleContentColor = StudioTextPrimary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = SignalCyan,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.mixer_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Commentary Mic Control
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceHigh,
                    border = BorderStroke(1.dp, if (isMicMuted) TallyRed else StudioBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = if (isMicMuted) TallyRed else SignalCyan,
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.mixer_mic_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StudioTextPrimary,
                                )
                                Text(
                                    text = stringResource(
                                        if (isMicMuted) R.string.mixer_mic_muted else R.string.mixer_mic_active,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTextSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = !isMicMuted,
                            onCheckedChange = { onToggleMic() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StudioVoid,
                                checkedTrackColor = SignalCyan,
                                uncheckedThumbColor = StudioTextPrimary,
                                uncheckedTrackColor = TallyRed.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.testTag("mixer_mic_switch"),
                        )
                    }
                }

                // Internal WebView Ad Audio Capture Control
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isInternalAudioActive) SignalCyan else StudioBorder,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = stringResource(R.string.mixer_webview_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = StudioTextPrimary,
                                )
                                Text(
                                    text = if (supportsInternalCapture) {
                                        stringResource(
                                            if (isInternalAudioActive) {
                                                R.string.mixer_webview_on
                                            } else {
                                                R.string.mixer_webview_off
                                            },
                                        )
                                    } else {
                                        stringResource(R.string.mixer_webview_unsupported)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (supportsInternalCapture) StudioTextSecondary else SignalAmber,
                                )
                            }
                            Switch(
                                checked = isInternalAudioActive,
                                enabled = supportsInternalCapture,
                                onCheckedChange = onToggleInternalAudio,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = StudioVoid,
                                    checkedTrackColor = SignalCyan,
                                ),
                                modifier = Modifier.testTag("mixer_webview_audio_switch"),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.mixer_webview_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTextSecondary,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SignalCyan,
                    contentColor = StudioVoid,
                ),
                modifier = Modifier.testTag("mixer_done_button"),
            ) {
                Text(
                    text = stringResource(R.string.mixer_close),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                )
            }
        },
    )
}
