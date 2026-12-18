package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BroadcastDarkColorScheme = darkColorScheme(
    primary = SignalCyan,
    onPrimary = StudioVoid,
    primaryContainer = SignalCyanDark,
    onPrimaryContainer = StudioTextPrimary,
    secondary = TallyRed,
    onSecondary = StudioTextPrimary,
    secondaryContainer = TallyRedDark,
    onSecondaryContainer = StudioTextPrimary,
    tertiary = SignalEmerald,
    onTertiary = StudioVoid,
    background = StudioVoid,
    onBackground = StudioTextPrimary,
    surface = StudioSurface,
    onSurface = StudioTextPrimary,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = StudioTextSecondary,
    outline = StudioBorder,
    outlineVariant = StudioBorderSubtle,
    error = TallyRed,
    onError = StudioTextPrimary,
)

private val BroadcastShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PokitGoLiveStudioTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = BroadcastDarkColorScheme,
        typography = Typography,
        shapes = BroadcastShapes,
        content = content,
    )
}
