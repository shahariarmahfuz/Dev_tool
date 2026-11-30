package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light Mode — Ultra-minimalist crisp monochrome
val LightCanvas = Color(0xFFFFFFFF)
val LightPanel = Color(0xFFF6F6F6)
val LightPanelHover = Color(0xFFEEEEEE)
val LightBorder = Color(0xFFE5E5E5)
val LightBorderStrong = Color(0xFFD0D0D0)
val LightInkPrimary = Color(0xFF111111)
val LightInkMuted = Color(0xFF666666)
val LightInkSubtle = Color(0xFF999999)
val LightStageCanvas = Color(0xFFF3F3F3)
val LightActiveSurface = Color(0xFF111111)
val LightOnActiveSurface = Color(0xFFFFFFFF)

// Dark Mode — Crisp high-contrast monochrome
val DarkCanvas = Color(0xFF0A0A0A)
val DarkPanel = Color(0xFF141414)
val DarkPanelHover = Color(0xFF1E1E1E)
val DarkBorder = Color(0xFF262626)
val DarkBorderStrong = Color(0xFF3A3A3A)
val DarkInkPrimary = Color(0xFFF5F5F5)
val DarkInkMuted = Color(0xFF8E8E8E)
val DarkInkSubtle = Color(0xFF5E5E5E)
val DarkStageCanvas = Color(0xFF050505)
val DarkActiveSurface = Color(0xFFF5F5F5)
val DarkOnActiveSurface = Color(0xFF0A0A0A)

@Immutable
data class DevKitPalette(
    val canvas: Color,
    val panel: Color,
    val panelPressed: Color,
    val border: Color,
    val borderStrong: Color,
    val inkPrimary: Color,
    val inkMuted: Color,
    val inkSubtle: Color,
    val stageCanvas: Color,
    val activeFill: Color,
    val onActiveFill: Color,
    val isDark: Boolean
)

val LightDevKitPalette = DevKitPalette(
    canvas = LightCanvas,
    panel = LightPanel,
    panelPressed = LightPanelHover,
    border = LightBorder,
    borderStrong = LightBorderStrong,
    inkPrimary = LightInkPrimary,
    inkMuted = LightInkMuted,
    inkSubtle = LightInkSubtle,
    stageCanvas = LightStageCanvas,
    activeFill = LightActiveSurface,
    onActiveFill = LightOnActiveSurface,
    isDark = false
)

val DarkDevKitPalette = DevKitPalette(
    canvas = DarkCanvas,
    panel = DarkPanel,
    panelPressed = DarkPanelHover,
    border = DarkBorder,
    borderStrong = DarkBorderStrong,
    inkPrimary = DarkInkPrimary,
    inkMuted = DarkInkMuted,
    inkSubtle = DarkInkSubtle,
    stageCanvas = DarkStageCanvas,
    activeFill = DarkActiveSurface,
    onActiveFill = DarkOnActiveSurface,
    isDark = true
)
