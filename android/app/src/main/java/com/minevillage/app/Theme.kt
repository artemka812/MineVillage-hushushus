package com.minevillage.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Forest = Color(0xFF0C1512)
val Panel = Color(0xFF18251E)
val Lime = Color(0xFF9BD058)
val Sand = Color(0xFFDFC59D)
val Muted = Color(0xFFA2B1A6)
val Border = Color(0xFF34473B)
val Parchment = Color(0xFFE9DDC7)
val Ink = Color(0xFF34281D)
val InkMuted = Color(0xFF75644D)

@Composable
fun MineVillageTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Lime, onPrimary = Color(0xFF1C2A15), primaryContainer = Color(0xFF31452A),
            onPrimaryContainer = Color(0xFFE0F0C7), secondary = Sand, onSecondary = Color(0xFF322818),
            secondaryContainer = Color(0xFF354B2D), onSecondaryContainer = Lime,
            surfaceContainer = Panel, surfaceContainerHigh = Color(0xFF25362B), surfaceContainerHighest = Color(0xFF304334),
            background = Forest, onBackground = Color(0xFFF0F0E5), surface = Panel,
            onSurface = Color(0xFFF0F0E5), surfaceVariant = Color(0xFF25362B),
            onSurfaceVariant = Muted, outline = Border, error = Color(0xFFFFB4A8),
        ),
        typography = Typography(
            headlineLarge = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 29.sp, lineHeight = 36.sp),
            headlineMedium = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
            titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
            titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
            bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
            bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
            labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.sp),
        ), content = content,
    )
}
