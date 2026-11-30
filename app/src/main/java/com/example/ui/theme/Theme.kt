package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalDevKitPalette = staticCompositionLocalOf { LightDevKitPalette }

private val LightColorScheme = lightColorScheme(
    primary = LightInkPrimary,
    onPrimary = LightCanvas,
    primaryContainer = LightPanel,
    onPrimaryContainer = LightInkPrimary,
    secondary = LightInkMuted,
    onSecondary = LightCanvas,
    secondaryContainer = LightPanel,
    onSecondaryContainer = LightInkPrimary,
    background = LightCanvas,
    onBackground = LightInkPrimary,
    surface = LightCanvas,
    onSurface = LightInkPrimary,
    surfaceVariant = LightPanel,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = LightCanvas,
    surfaceContainerLow = LightPanel,
    surfaceContainer = LightPanel,
    surfaceContainerHigh = LightPanelHover,
    surfaceContainerHighest = LightBorder,
    outline = LightBorderStrong,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkInkPrimary,
    onPrimary = DarkCanvas,
    primaryContainer = DarkPanel,
    onPrimaryContainer = DarkInkPrimary,
    secondary = DarkInkMuted,
    onSecondary = DarkCanvas,
    secondaryContainer = DarkPanel,
    onSecondaryContainer = DarkInkPrimary,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkCanvas,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkPanel,
    onSurfaceVariant = DarkInkMuted,
    surfaceContainerLowest = DarkStageCanvas,
    surfaceContainerLow = DarkCanvas,
    surfaceContainer = DarkPanel,
    surfaceContainerHigh = DarkPanelHover,
    surfaceContainerHighest = DarkBorder,
    outline = DarkBorderStrong,
    outlineVariant = DarkBorder
)

private val DevKitShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

object DevKitTheme {
    val palette: DevKitPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalDevKitPalette.current
}

@Composable
fun DevKitTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkDevKitPalette else LightDevKitPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalDevKitPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DevKitTypography,
            shapes = DevKitShapes,
            content = content
        )
    }
}
