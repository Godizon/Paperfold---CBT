package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PaperPalette(
    val isDark: Boolean,
    val desk: Color,
    val cardPrimary: Color,
    val cardSecondary: Color,
    val kraft: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val hairline: Color,
    val sage: Color,
    val sageDeep: Color,
    val slate: Color,
    val slateDeep: Color,
    val terracotta: Color,
    val terracottaDeep: Color,
    val rose: Color,
    val roseDeep: Color,
    val brass: Color,
    val brassDeep: Color,
    val ruledLine: Color,
    val tape: Color,
    val grainAlpha: Float
)

val DaylightPalette = PaperPalette(
    isDark = false,
    desk = DaylightDeskSurface,
    cardPrimary = DaylightCardPrimary,
    cardSecondary = DaylightCardSecondary,
    kraft = DaylightKraft,
    ink = DaylightInkPrimary,
    inkSecondary = DaylightInkSecondary,
    inkMuted = DaylightInkMuted,
    hairline = DaylightHairline,
    sage = DaylightSage,
    sageDeep = DaylightSageDeep,
    slate = DaylightSlate,
    slateDeep = DaylightSlateDeep,
    terracotta = DaylightTerracotta,
    terracottaDeep = DaylightTerracottaDeep,
    rose = DaylightRose,
    roseDeep = DaylightRoseDeep,
    brass = DaylightBrass,
    brassDeep = DaylightBrassDeep,
    ruledLine = RuledLineTintLight,
    tape = PaperTapeTint,
    grainAlpha = 0.045f
)

val LamplightPalette = PaperPalette(
    isDark = true,
    desk = LamplightDeskSurface,
    cardPrimary = LamplightCardPrimary,
    cardSecondary = LamplightCardSecondary,
    kraft = LamplightKraft,
    ink = LamplightInkPrimary,
    inkSecondary = LamplightInkSecondary,
    inkMuted = LamplightInkMuted,
    hairline = LamplightHairline,
    sage = LamplightSage,
    sageDeep = LamplightSageDeep,
    slate = LamplightSlate,
    slateDeep = LamplightSlateDeep,
    terracotta = LamplightTerracotta,
    terracottaDeep = LamplightTerracottaDeep,
    rose = LamplightRose,
    roseDeep = LamplightRoseDeep,
    brass = LamplightBrass,
    brassDeep = LamplightBrassDeep,
    ruledLine = RuledLineTintDark,
    tape = Color(0x55C2A265),
    grainAlpha = 0.055f
)

val LocalPaperPalette = staticCompositionLocalOf { DaylightPalette }

private val DaylightColorScheme = lightColorScheme(
    primary = DaylightSageDeep,
    onPrimary = DaylightCardPrimary,
    primaryContainer = DaylightSage.copy(alpha = 0.28f),
    onPrimaryContainer = DaylightInkPrimary,
    secondary = DaylightTerracottaDeep,
    onSecondary = DaylightCardPrimary,
    secondaryContainer = DaylightTerracotta.copy(alpha = 0.28f),
    onSecondaryContainer = DaylightInkPrimary,
    tertiary = DaylightRoseDeep,
    onTertiary = DaylightCardPrimary,
    tertiaryContainer = DaylightRose.copy(alpha = 0.30f),
    onTertiaryContainer = DaylightInkPrimary,
    background = DaylightDeskSurface,
    onBackground = DaylightInkPrimary,
    surface = DaylightCardPrimary,
    onSurface = DaylightInkPrimary,
    surfaceVariant = DaylightCardSecondary,
    onSurfaceVariant = DaylightInkSecondary,
    outline = DaylightHairline,
    outlineVariant = DaylightHairline.copy(alpha = 0.65f)
)

private val LamplightColorScheme = darkColorScheme(
    primary = LamplightSage,
    onPrimary = LamplightInkPrimary,
    primaryContainer = LamplightSage.copy(alpha = 0.30f),
    onPrimaryContainer = LamplightInkPrimary,
    secondary = LamplightTerracotta,
    onSecondary = LamplightInkPrimary,
    secondaryContainer = LamplightTerracotta.copy(alpha = 0.28f),
    onSecondaryContainer = LamplightInkPrimary,
    tertiary = LamplightRose,
    onTertiary = LamplightInkPrimary,
    tertiaryContainer = LamplightRose.copy(alpha = 0.30f),
    onTertiaryContainer = LamplightInkPrimary,
    background = LamplightDeskSurface,
    onBackground = LamplightInkPrimary,
    surface = LamplightCardPrimary,
    onSurface = LamplightInkPrimary,
    surfaceVariant = LamplightCardSecondary,
    onSurfaceVariant = LamplightInkSecondary,
    outline = LamplightHairline,
    outlineVariant = LamplightHairline.copy(alpha = 0.7f)
)

private val PaperShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PaperfoldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) LamplightPalette else DaylightPalette
    val colorScheme = if (darkTheme) LamplightColorScheme else DaylightColorScheme

    CompositionLocalProvider(LocalPaperPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PaperTypography,
            shapes = PaperShapes,
            content = content
        )
    }
}

object PaperTheme {
    val palette: PaperPalette
        @Composable
        get() = LocalPaperPalette.current
}
