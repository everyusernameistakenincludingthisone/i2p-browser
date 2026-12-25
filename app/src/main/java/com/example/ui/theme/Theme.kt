package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AccentColorOption

private val CyberShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp, topEnd = 2.dp, bottomStart = 2.dp),
    medium = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun I2pBrowserTheme(
    accent: AccentColorOption = AccentColorOption.CYAN,
    isPrivateMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val activeAccent = if (isPrivateMode) CyberPrivatePurple else accent.toColor()
    val activeContainer = if (isPrivateMode) Color(0xFF220733) else accent.toContainerColor()

    val scheme = darkColorScheme(
        primary = activeAccent,
        onPrimary = AmoledBlack,
        primaryContainer = activeContainer,
        onPrimaryContainer = activeAccent,
        secondary = accent.toColor(),
        onSecondary = AmoledBlack,
        secondaryContainer = CyberSurface3,
        onSecondaryContainer = CyberTextPrimary,
        tertiary = CyberSuccess,
        onTertiary = AmoledBlack,
        error = CyberDanger,
        onError = Color.White,
        errorContainer = Color(0xFF33060E),
        onErrorContainer = CyberDanger,
        background = AmoledBlack,
        onBackground = CyberTextPrimary,
        surface = AmoledBlack,
        onSurface = CyberTextPrimary,
        surfaceVariant = CyberSurface2,
        onSurfaceVariant = CyberTextSecondary,
        surfaceContainerLowest = AmoledBlack,
        surfaceContainerLow = CyberSurface1,
        surfaceContainer = CyberSurface2,
        surfaceContainerHigh = CyberSurface3,
        surfaceContainerHighest = Color(0xFF1C2430),
        outline = CyberOutline,
        outlineVariant = Color(0xFF151C26),
    )

    MaterialTheme(
        colorScheme = scheme,
        typography = CyberTypography,
        shapes = CyberShapes,
        content = content,
    )
}
