package com.minevillage.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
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

@OptIn(ExperimentalTextApi::class)
val VillageFont = FontFamily(
    Font(R.font.nunito, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.nunito, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.nunito, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

private val VillageTypography = Typography().let { base -> base.copy(
    displayLarge = base.displayLarge.copy(fontFamily = VillageFont),
    displayMedium = base.displayMedium.copy(fontFamily = VillageFont),
    displaySmall = base.displaySmall.copy(fontFamily = VillageFont),
    headlineLarge = base.headlineLarge.copy(fontFamily = VillageFont, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineMedium = base.headlineMedium.copy(fontFamily = VillageFont, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = base.headlineSmall.copy(fontFamily = VillageFont),
    titleLarge = base.titleLarge.copy(fontFamily = VillageFont, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 27.sp),
    titleMedium = base.titleMedium.copy(fontFamily = VillageFont, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 23.sp),
    titleSmall = base.titleSmall.copy(fontFamily = VillageFont),
    bodyLarge = base.bodyLarge.copy(fontFamily = VillageFont, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = base.bodyMedium.copy(fontFamily = VillageFont, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = base.bodySmall.copy(fontFamily = VillageFont),
    labelLarge = base.labelLarge.copy(fontFamily = VillageFont),
    labelMedium = base.labelMedium.copy(fontFamily = VillageFont),
    labelSmall = base.labelSmall.copy(fontFamily = VillageFont, letterSpacing = .4.sp),
) }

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
        typography = VillageTypography, content = content,
    )
}
