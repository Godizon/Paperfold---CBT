package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Physical paper & lighting tokens for "The Paper Studio" design system.
 * Two carefully calibrated lighting environments: Daylight Desk and Lamplight Desk.
 */
@Immutable
data class PaperColors(
    val isDark: Boolean,
    // Desk environment & lighting
    val deskBackdrop: Color,
    val deskLightStart: Color,
    val deskLightEnd: Color,
    // Cardstock papers
    val cardstockPrimary: Color,
    val cardstockSecondary: Color,
    val cardstockKraft: Color,
    // Inks & rules
    val inkPrimary: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val hairline: Color,
    val ruledLine: Color,
    val shadowUmber: Color,
    // Exercise accents
    val sageLeaf: Color,         // Ex 1 — Automatic Thoughts (Calm)
    val sageLeafDeep: Color,
    val dustySlate: Color,       // Ex 2 — Thought Record (Clarity)
    val dustySlateDeep: Color,
    val terracotta: Color,       // Ex 3 — Behavioural Activation (Energy)
    val terracottaDeep: Color,
    val kraftAccent: Color,      // Ex 3 — Ticket Pocket Kraft
    val dustyRose: Color,        // Ex 4 — Emotional Regulation (SOS)
    val dustyRoseDeep: Color,
    // Metallic hardware
    val antiqueBrass: Color,
    val brassHighlight: Color,
    val brassShadow: Color,
    // Wax seals
    val waxOxbloodRose: Color,
    val waxBotanicalSage: Color,
    val waxSlateInk: Color,
    val waxOchreClay: Color,
    // Texture intensity
    val grainAlpha: Float
)

val DaylightDeskColors = PaperColors(
    isDark = false,
    deskBackdrop = Color(0xFFEAE1D5),
    deskLightStart = Color(0xFFF2EAE0),
    deskLightEnd = Color(0xFFDDD1C2),
    cardstockPrimary = Color(0xFFFAF6F0),
    cardstockSecondary = Color(0xFFEFE4D4),
    cardstockKraft = Color(0xFFD8C3A8),
    inkPrimary = Color(0xFF36312E),
    inkSecondary = Color(0xFF6D625A),
    inkMuted = Color(0xFF8B7E74),
    hairline = Color(0xFFD3C6B4),
    ruledLine = Color(0x286D625A),
    shadowUmber = Color(0xFF4A3A2B),
    sageLeaf = Color(0xFF9EB3A2),
    sageLeafDeep = Color(0xFF5F7865),
    dustySlate = Color(0xFF8FA4B5),
    dustySlateDeep = Color(0xFF52687A),
    terracotta = Color(0xFFD49A84),
    terracottaDeep = Color(0xFFB06B52),
    kraftAccent = Color(0xFFC9AE91),
    dustyRose = Color(0xFFCFA3A6),
    dustyRoseDeep = Color(0xFF9E5258),
    antiqueBrass = Color(0xFFC2A265),
    brassHighlight = Color(0xFFE5CFA0),
    brassShadow = Color(0xFF8A6F3E),
    waxOxbloodRose = Color(0xFF9E5258),
    waxBotanicalSage = Color(0xFF5F7865),
    waxSlateInk = Color(0xFF52687A),
    waxOchreClay = Color(0xFFB06B52),
    grainAlpha = 0.05f
)

val LamplightDeskColors = PaperColors(
    isDark = true,
    deskBackdrop = Color(0xFF221C19),
    deskLightStart = Color(0xFF342923),
    deskLightEnd = Color(0xFF181311),
    cardstockPrimary = Color(0xFF352E2A),
    cardstockSecondary = Color(0xFF423933),
    cardstockKraft = Color(0xFF524437),
    inkPrimary = Color(0xFFEFE8DE),
    inkSecondary = Color(0xFFB8ABA0),
    inkMuted = Color(0xFF96887D),
    hairline = Color(0xFF554A42),
    ruledLine = Color(0x22EFE8DE),
    shadowUmber = Color(0xFF0E0A08),
    sageLeaf = Color(0xFF687F6D),
    sageLeafDeep = Color(0xFF98B09D),
    dustySlate = Color(0xFF5E7385),
    dustySlateDeep = Color(0xFF93ABC0),
    terracotta = Color(0xFF9E6957),
    terracottaDeep = Color(0xFFD19680),
    kraftAccent = Color(0xFF7B6551),
    dustyRose = Color(0xFF8D6165),
    dustyRoseDeep = Color(0xFFCEA0A4),
    antiqueBrass = Color(0xFFD4B475),
    brassHighlight = Color(0xFFECD7A8),
    brassShadow = Color(0xFF8E7240),
    waxOxbloodRose = Color(0xFF8D484E),
    waxBotanicalSage = Color(0xFF556F5B),
    waxSlateInk = Color(0xFF495F71),
    waxOchreClay = Color(0xFF9A5B44),
    grainAlpha = 0.055f
)

/** Offline bundled stationery typography mapping (with clean system fallbacks). */
val StudioEditorialSerif = FontFamily(
    Font(R.font.cormorant_garamond, FontWeight.Normal),
    Font(R.font.cormorant_garamond, FontWeight.Medium),
    Font(R.font.cormorant_garamond, FontWeight.SemiBold),
    Font(R.font.cormorant_garamond, FontWeight.Bold)
)

val StudioBodySerif = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold)
)

val StudioHandwritten = FontFamily(
    Font(R.font.caveat, FontWeight.Normal),
    Font(R.font.caveat, FontWeight.Medium),
    Font(R.font.caveat, FontWeight.SemiBold)
)

val StudioMonoStamp = FontFamily(
    Font(R.font.space_mono, FontWeight.Normal),
    Font(R.font.space_mono, FontWeight.Bold)
)

val StudioUiSans = FontFamily(
    Font(R.font.dm_sans, FontWeight.Normal),
    Font(R.font.dm_sans, FontWeight.Medium),
    Font(R.font.dm_sans, FontWeight.SemiBold),
    Font(R.font.dm_sans, FontWeight.Bold)
)

@Immutable
data class PaperTypographyTokens(
    val displayTitle: TextStyle = TextStyle(
        fontFamily = StudioEditorialSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.2).sp
    ),
    val cardCover: TextStyle = TextStyle(
        fontFamily = StudioEditorialSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    val bodyWarm: TextStyle = TextStyle(
        fontFamily = StudioBodySerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 22.5.sp // ~1.45x readable leading
    ),
    val bodyUi: TextStyle = TextStyle(
        fontFamily = StudioUiSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    val handwrittenAccent: TextStyle = TextStyle(
        fontFamily = StudioHandwritten,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    val stampMono: TextStyle = TextStyle(
        fontFamily = StudioMonoStamp,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp
    )
)

val LocalPaperColors = staticCompositionLocalOf { DaylightDeskColors }
val LocalPaperTypography = staticCompositionLocalOf { PaperTypographyTokens() }

private val DaylightMaterialColors = lightColorScheme(
    primary = DaylightDeskColors.sageLeafDeep,
    onPrimary = DaylightDeskColors.cardstockPrimary,
    primaryContainer = DaylightDeskColors.sageLeaf.copy(alpha = 0.28f),
    onPrimaryContainer = DaylightDeskColors.inkPrimary,
    secondary = DaylightDeskColors.terracottaDeep,
    onSecondary = DaylightDeskColors.cardstockPrimary,
    secondaryContainer = DaylightDeskColors.terracotta.copy(alpha = 0.25f),
    onSecondaryContainer = DaylightDeskColors.inkPrimary,
    tertiary = DaylightDeskColors.dustyRoseDeep,
    onTertiary = DaylightDeskColors.cardstockPrimary,
    tertiaryContainer = DaylightDeskColors.dustyRose.copy(alpha = 0.28f),
    onTertiaryContainer = DaylightDeskColors.inkPrimary,
    background = DaylightDeskColors.deskBackdrop,
    onBackground = DaylightDeskColors.inkPrimary,
    surface = DaylightDeskColors.cardstockPrimary,
    onSurface = DaylightDeskColors.inkPrimary,
    surfaceVariant = DaylightDeskColors.cardstockSecondary,
    onSurfaceVariant = DaylightDeskColors.inkSecondary,
    outline = DaylightDeskColors.hairline
)

private val LamplightMaterialColors = darkColorScheme(
    primary = LamplightDeskColors.sageLeaf,
    onPrimary = LamplightDeskColors.inkPrimary,
    primaryContainer = LamplightDeskColors.sageLeaf.copy(alpha = 0.30f),
    onPrimaryContainer = LamplightDeskColors.inkPrimary,
    secondary = LamplightDeskColors.terracotta,
    onSecondary = LamplightDeskColors.inkPrimary,
    secondaryContainer = LamplightDeskColors.terracotta.copy(alpha = 0.28f),
    onSecondaryContainer = LamplightDeskColors.inkPrimary,
    tertiary = LamplightDeskColors.dustyRose,
    onTertiary = LamplightDeskColors.inkPrimary,
    tertiaryContainer = LamplightDeskColors.dustyRose.copy(alpha = 0.30f),
    onTertiaryContainer = LamplightDeskColors.inkPrimary,
    background = LamplightDeskColors.deskBackdrop,
    onBackground = LamplightDeskColors.inkPrimary,
    surface = LamplightDeskColors.cardstockPrimary,
    onSurface = LamplightDeskColors.inkPrimary,
    surfaceVariant = LamplightDeskColors.cardstockSecondary,
    onSurfaceVariant = LamplightDeskColors.inkSecondary,
    outline = LamplightDeskColors.hairline
)

private val PaperStudioTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = StudioEditorialSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = StudioEditorialSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleMedium = TextStyle(
        fontFamily = StudioBodySerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = StudioBodySerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 22.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = StudioUiSans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = StudioUiSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelSmall = TextStyle(
        fontFamily = StudioMonoStamp,
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.1.sp
    )
)

private val PaperStudioShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/**
 * Provides The Paper Studio physical lighting theme and stationery tokens.
 */
@Composable
fun PaperStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val paperColors = if (darkTheme) LamplightDeskColors else DaylightDeskColors
    val materialScheme = if (darkTheme) LamplightMaterialColors else DaylightMaterialColors
    val paperTypography = PaperTypographyTokens()

    CompositionLocalProvider(
        LocalPaperColors provides paperColors,
        LocalPaperTypography provides paperTypography
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = PaperStudioTypography,
            shapes = PaperStudioShapes,
            content = content
        )
    }
}

object PaperStudio {
    val colors: PaperColors
        @Composable get() = LocalPaperColors.current

    val typography: PaperTypographyTokens
        @Composable get() = LocalPaperTypography.current
}

/**
 * Paints the physical desk lighting backdrop:
 * - Daylight: soft diagonal window light (#F2EAE0 top-left -> #DDD1C2 bottom-right)
 * - Lamplight: warm radial brass-lamp pool (#342923 -> #181311)
 */
@Composable
fun Modifier.paperDeskBackdrop(colors: PaperColors = PaperStudio.colors): Modifier =
    drawWithCache {
        val lightingBrush = if (colors.isDark) {
            Brush.radialGradient(
                colors = listOf(colors.deskLightStart, colors.deskBackdrop, colors.deskLightEnd),
                center = Offset(size.width * 0.28f, size.height * 0.16f),
                radius = size.maxDimension * 0.85f
            )
        } else {
            Brush.linearGradient(
                colors = listOf(colors.deskLightStart, colors.deskBackdrop, colors.deskLightEnd),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        }
        onDrawBehind {
            drawRect(brush = lightingBrush)
        }
    }
