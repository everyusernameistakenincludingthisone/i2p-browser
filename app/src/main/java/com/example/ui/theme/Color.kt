package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.AccentColorOption

// Pure AMOLED Black foundation
val AmoledBlack = Color(0xFF000000)
val CyberSurface1 = Color(0xFF07090C)
val CyberSurface2 = Color(0xFF0E1218)
val CyberSurface3 = Color(0xFF151B24)
val CyberOutline = Color(0xFF232C3A)
val CyberTextPrimary = Color(0xFFF0F6FC)
val CyberTextSecondary = Color(0xFF98A7BC)
val CyberDanger = Color(0xFFFF2A4D)
val CyberSuccess = Color(0xFF00FF85)
val CyberWarning = Color(0xFFFCEE0A)
val CyberPrivatePurple = Color(0xFFB829FF)

fun AccentColorOption.toColor(): Color = Color(hex)

fun AccentColorOption.toContainerColor(): Color = when (this) {
    AccentColorOption.CYAN -> Color(0xFF00262B)
    AccentColorOption.RED -> Color(0xFF2D070F)
    AccentColorOption.YELLOW -> Color(0xFF2B2800)
    AccentColorOption.PINK -> Color(0xFF2C081B)
    AccentColorOption.GREEN -> Color(0xFF002916)
    AccentColorOption.PURPLE -> Color(0xFF220733)
}

fun accentColorFromKey(key: String): Color =
    runCatching { AccentColorOption.valueOf(key.uppercase()).toColor() }
        .getOrDefault(AccentColorOption.CYAN.toColor())
