package com.mlbb.draft.ui.overlay

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class TacticalPalette(
    val surface: Color,
    val panel: Color,
    val panelElevated: Color,
    val border: Color,
    val textHigh: Color,
    val textMuted: Color,
    val crimson: Color = Color(0xFFE11D48),
    val crimsonDark: Color = Color(0xFFBE123C),
    val electricBlue: Color = Color(0xFF0284C7),
    val electricBlueBright: Color = Color(0xFF0EA5E9),
    val synergyGreen: Color = Color(0xFF10B981),
    val counterRose: Color = Color(0xFFF43F5E),
    val warningAmber: Color = Color(0xFFF59E0B),
    val idleSlate: Color = Color(0xFF64748B)
)

object TacticalTokens {
    val DarkPalette = TacticalPalette(
        surface = Color(0xFF09090B),
        panel = Color(0xFF121214),
        panelElevated = Color(0xFF18181B),
        border = Color(0xFF27272A),
        textHigh = Color(0xFFF4F4F5),
        textMuted = Color(0xFFA1A1AA)
    )

    val LightPalette = TacticalPalette(
        surface = Color(0xFFF8FAFC),
        panel = Color(0xFFFFFFFF),
        panelElevated = Color(0xFFF1F5F9),
        border = Color(0xFFE2E8F0),
        textHigh = Color(0xFF0F172A),
        textMuted = Color(0xFF475569)
    )

    val ShapeSmall: Shape = CutCornerShape(2.dp)
    val ShapeMedium: Shape = CutCornerShape(4.dp)
    val ShapeLarge: Shape = CutCornerShape(8.dp)
    val MinTouchTarget = 48.dp
}

val LocalTacticalPalette = staticCompositionLocalOf { TacticalTokens.DarkPalette }

@Composable
fun TacticalOverlayTheme(
    isDarkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (isDarkTheme) TacticalTokens.DarkPalette else TacticalTokens.LightPalette
    CompositionLocalProvider(LocalTacticalPalette provides palette) {
        content()
    }
}
