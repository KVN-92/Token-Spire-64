package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TokenSpireColorScheme = darkColorScheme(
    primary = MascotBerryMagenta,
    onPrimary = Color.White,
    primaryContainer = MascotBerryDark,
    onPrimaryContainer = WarmPaperCream,
    secondary = KazooElectricCyan,
    onSecondary = N64NightIndigo,
    secondaryContainer = KazooCyanDark,
    onSecondaryContainer = WarmPaperCream,
    tertiary = CollectibleTokenGold,
    onTertiary = N64NightIndigo,
    tertiaryContainer = CollectibleGoldDark,
    onTertiaryContainer = WarmPaperCream,
    background = N64NightIndigo,
    onBackground = WarmPaperCream,
    surface = N64CabinetPlum,
    onSurface = WarmPaperCream,
    surfaceVariant = N64ShelfViolet,
    onSurfaceVariant = MutedLavenderText,
    surfaceContainer = N64ShelfViolet,
    surfaceContainerHigh = N64HighCardPurple,
    error = ChompingBombRed,
    onError = Color.White
)

val TokenSpireShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TokenSpireTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TokenSpireColorScheme,
        typography = AppTypography,
        shapes = TokenSpireShapes,
        content = content
    )
}

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    TokenSpireTheme(content = content)
}
