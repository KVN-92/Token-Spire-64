package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TokenSpireColorScheme = darkColorScheme(
    primary = KazooieCrimson,
    onPrimary = Color.White,
    primaryContainer = MascotBerryDark,
    onPrimaryContainer = CarnivalCream,
    secondary = BanjoCobalt,
    onSecondary = CartoonInkOutline,
    secondaryContainer = KazooCyanDark,
    onSecondaryContainer = CarnivalCream,
    tertiary = CollectibleTokenGold,
    onTertiary = CartoonInkOutline,
    tertiaryContainer = CollectibleGoldDark,
    onTertiaryContainer = CarnivalCream,
    background = StorybookMahogany,
    onBackground = CarnivalCream,
    surface = CarvedHoneyOak,
    onSurface = CarnivalCream,
    surfaceVariant = WarmTimberTrim,
    onSurfaceVariant = MutedLavenderText,
    surfaceContainer = WarmTimberTrim,
    surfaceContainerHigh = RichWalnutPanel,
    error = ChompingBombRed,
    onError = Color.White
)

val TokenSpireShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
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
