package com.chatvault.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SkyBluePrimary = Color(0xFF0284C7)      // Crisp Sky Blue
val SkyBlueLight = Color(0xFFE0F2FE)        // Soft Sky Blue tint for cards/bubbles
val SkyBlueAccent = Color(0xFF38BDF8)       // Bright Sky Blue accent
val PureWhite = Color(0xFFFFFFFF)
val SoftWhiteBg = Color(0xFFF8FAFC)         // Clean off-white background
val SlateText = Color(0xFF0F172A)           // Deep readable slate
val MutedSlate = Color(0xFF64748B)
val ErrorRed = Color(0xFFDC2626)

private val ChatVaultLightColorScheme = lightColorScheme(
    primary = SkyBluePrimary,
    onPrimary = PureWhite,
    primaryContainer = SkyBlueLight,
    onPrimaryContainer = SlateText,
    secondary = SkyBlueAccent,
    onSecondary = PureWhite,
    background = SoftWhiteBg,
    onBackground = SlateText,
    surface = PureWhite,
    onSurface = SlateText,
    surfaceVariant = SkyBlueLight,
    onSurfaceVariant = MutedSlate,
    error = ErrorRed,
    onError = PureWhite
)

@Composable
fun ChatVaultTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ChatVaultLightColorScheme,
        content = content
    )
}
