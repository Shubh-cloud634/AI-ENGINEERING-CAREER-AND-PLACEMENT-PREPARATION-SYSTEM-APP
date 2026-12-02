package com.placementstudio.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0D1016)
val CardSurface = Color(0xFF151A22)
val CardElevated = Color(0xFF1B222D)
val CardBorder = Color(0xFF252D3A)
val ForestHero = Color(0xFF1A3623)
val ForestBorder = Color(0xFF2B5438)
val LimeAccent = Color(0xFFB8FF3C)
val LimeDarkText = Color(0xFF0D1408)
val TextPrimary = Color(0xFFF3F6F9)
val TextMuted = Color(0xFF94A0B2)
val PurpleDot = Color(0xFF8A74F9)
val RoseDot = Color(0xFFF26B8A)
val AmberDot = Color(0xFFF5B73B)
val ErrorRed = Color(0xFFFF6B6B)
val ErrorBg = Color(0xFF2D1619)

private val NexoraColorScheme = darkColorScheme(
    primary = LimeAccent,
    onPrimary = LimeDarkText,
    secondary = PurpleDot,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = CardElevated,
    onSurfaceVariant = TextMuted,
    outline = CardBorder,
    error = ErrorRed,
)

@Composable
fun PlacementStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NexoraColorScheme,
        content = content
    )
}
