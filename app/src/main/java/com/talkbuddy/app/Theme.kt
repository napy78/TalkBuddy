package com.talkbuddy.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF0B0B1A)
val Violet = Color(0xFF7C5CFF)
val Cyan = Color(0xFF22D3EE)
val Pink = Color(0xFFFF5CAA)
val Panel = Color(0xFF16162B)
val PanelHi = Color(0xFF211F40)
val Good = Color(0xFF34D399)
val Warn = Color(0xFFFBBF24)
val Bad = Color(0xFFF87171)
val Muted = Color(0xFF9CA3C7)

val bgBrush = Brush.verticalGradient(listOf(Color(0xFF1C1146), Color(0xFF0E0C24), Ink))
val accentBrush = Brush.linearGradient(listOf(Violet, Cyan))

fun scoreColor(s: Int) = when { s >= 80 -> Good; s >= 60 -> Warn; else -> Bad }

@Composable
fun TBTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Violet, secondary = Cyan, tertiary = Pink,
            background = Ink, surface = Panel, surfaceVariant = PanelHi,
            onPrimary = Color.White, onSurface = Color.White, onBackground = Color.White,
            onSurfaceVariant = Muted
        ),
        content = content
    )
}
