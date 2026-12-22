package com.example.ui.music

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.music.CatalogItemType
import com.example.data.music.MusicCatalogItem
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.paperFiberGrain
import com.example.ui.theme.PaperStudio
import kotlin.math.sin

/**
 * Back well and side walls of the physical 3D wooden vinyl record bin.
 * Drawn behind the stacked sleeves to create warm inner depth.
 */
@Composable
internal fun WoodenCrateBackWell(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val rimColor = if (isDark) Color(0xFF47372C) else Color(0xFFCFA982)
    val innerWellTop = if (isDark) Color(0xFF231A15) else Color(0xFF8C7258)
    val innerWellBottom = if (isDark) Color(0xFF140F0C) else Color(0xFF6B5540)
    val deskShadow = if (isDark) Color.Black.copy(alpha = 0.42f) else Color(0xFF5D4632).copy(alpha = 0.22f)

    Canvas(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val insetSide = w * 0.045f
            val corner = 16.dp.toPx()
            val innerCorner = 12.dp.toPx()

            onDrawBehind {
                // Directional warm drop shadow on linen desk
                drawRoundRect(
                    color = deskShadow,
                    topLeft = Offset(3.dp.toPx(), 8.dp.toPx()),
                    size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                    cornerRadius = CornerRadius(corner, corner)
                )

                // Outer wooden box walls
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(rimColor, if (isDark) Color(0xFF2F231C) else Color(0xFFB58E68))
                    ),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(corner, corner)
                )

                // Inner dark well cavity
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(innerWellTop, innerWellBottom)
                    ),
                    topLeft = Offset(insetSide, 10.dp.toPx()),
                    size = Size(w - insetSide * 2f, h - 18.dp.toPx()),
                    cornerRadius = CornerRadius(innerCorner, innerCorner)
                )

                // Subtle side-wall bevel highlights
                drawLine(
                    color = Color.White.copy(alpha = if (isDark) 0.06f else 0.16f),
                    start = Offset(insetSide, 12.dp.toPx()),
                    end = Offset(insetSide, h - 10.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = if (isDark) 0.06f else 0.16f),
                    start = Offset(w - insetSide, 12.dp.toPx()),
                    end = Offset(w - insetSide, h - 10.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    ) {}
}

/**
 * Front wooden panel drawn IN FRONT OF the lower ~22% of seated vinyl sleeves so records sit tucked
 * cleanly inside the crate. Includes pre-computed wood grain, curved thumb-scoop notch, corner
 * brass rivets, and an engraved antique-brass divider nameplate.
 */
@Composable
internal fun WoodenCrateFrontLip(
    plateLabel: String,
    counterLabel: String = "",
    onOpenIndex: () -> Unit = {},
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val typo = PaperStudio.typography
    val colors = PaperStudio.colors

    val lipTop = if (isDark) Color(0xFF423329) else Color(0xFFE0C3A4)
    val lipMain = if (isDark) Color(0xFF3A2C23) else Color(0xFFD8B998)
    val lipBottom = if (isDark) Color(0xFF2B2019) else Color(0xFFC5A27D)
    val grainStroke = if (isDark) Color(0xFFEFE8DE).copy(alpha = 0.055f) else Color(0xFF5A3E24).copy(alpha = 0.085f)
    val brassFill = if (isDark) Color(0xFFC5A467) else Color(0xFFD2B376)
    val brassBorder = if (isDark) Color(0xFF836839) else Color(0xFF937743)

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val notchHalfW = w * 0.145f
                    val notchDepth = h * 0.19f
                    val corner = 16.dp.toPx()

                    // Front lip outline with centered curved thumb-scoop notch along top edge
                    val panelPath = Path().apply {
                        moveTo(0f, corner * 0.45f)
                        quadraticTo(0f, 0f, corner * 0.45f, 0f)
                        lineTo(w * 0.5f - notchHalfW, 0f)
                        cubicTo(
                            w * 0.5f - notchHalfW * 0.55f, 0f,
                            w * 0.5f - notchHalfW * 0.42f, notchDepth,
                            w * 0.5f, notchDepth
                        )
                        cubicTo(
                            w * 0.5f + notchHalfW * 0.42f, notchDepth,
                            w * 0.5f + notchHalfW * 0.55f, 0f,
                            w * 0.5f + notchHalfW, 0f
                        )
                        lineTo(w - corner * 0.45f, 0f)
                        quadraticTo(w, 0f, w, corner * 0.45f)
                        lineTo(w, h - corner)
                        quadraticTo(w, h, w - corner, h)
                        lineTo(corner, h)
                        quadraticTo(0f, h, 0f, h - corner)
                        close()
                    }

                    val bevelPath = Path().apply {
                        moveTo(corner * 0.45f, 1.dp.toPx())
                        lineTo(w * 0.5f - notchHalfW, 1.dp.toPx())
                        cubicTo(
                            w * 0.5f - notchHalfW * 0.55f, 1.dp.toPx(),
                            w * 0.5f - notchHalfW * 0.42f, notchDepth + 1.dp.toPx(),
                            w * 0.5f, notchDepth + 1.dp.toPx()
                        )
                        cubicTo(
                            w * 0.5f + notchHalfW * 0.42f, notchDepth + 1.dp.toPx(),
                            w * 0.5f + notchHalfW * 0.55f, 1.dp.toPx(),
                            w * 0.5f + notchHalfW, 1.dp.toPx()
                        )
                        lineTo(w - corner * 0.45f, 1.dp.toPx())
                    }

                    // Precompute gentle horizontal wood grain wave paths once per resize
                    val grainPaths = List(7) { idx ->
                        val baseY = h * (0.20f + idx * 0.115f)
                        val amp = (1.6f + (idx % 3) * 0.7f).dp.toPx()
                        Path().apply {
                            moveTo(6.dp.toPx(), baseY)
                            val segs = 6
                            for (s in 1..segs) {
                                val xPrev = w * ((s - 1f) / segs)
                                val xCur = w * (s.toFloat() / segs)
                                val xMid = (xPrev + xCur) * 0.5f
                                val dy = sin(s * 1.4f + idx * 0.9f) * amp
                                quadraticTo(xMid, baseY + dy, xCur - 4.dp.toPx(), baseY - dy * 0.4f)
                            }
                        }
                    }

                    onDrawBehind {
                        // Subtle shadow cast downward onto lower wood seam
                        drawPath(
                            path = panelPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(lipTop, lipMain, lipBottom)
                            )
                        )
                        // Wood grain lines
                        grainPaths.forEachIndexed { idx, path ->
                            drawPath(
                                path = path,
                                color = grainStroke,
                                style = Stroke(width = if (idx % 2 == 0) 1.1.dp.toPx() else 0.75.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                        // Top carved plywood bevel highlight
                        drawPath(
                            path = bevelPath,
                            color = Color.White.copy(alpha = if (isDark) 0.11f else 0.34f),
                            style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round)
                        )
                        // Corner brass brads
                        val bradRadius = 3.dp.toPx()
                        val padX = 14.dp.toPx()
                        val padY = 14.dp.toPx()
                        listOf(
                            Offset(padX, padY),
                            Offset(w - padX, padY),
                            Offset(padX, h - padY),
                            Offset(w - padX, h - padY)
                        ).forEach { pt ->
                            drawCircle(color = brassBorder, radius = bradRadius + 0.8.dp.toPx(), center = pt)
                            drawCircle(color = brassFill, radius = bradRadius, center = pt)
                        }
                    }
                }
        ) {}

        // Antique brass nameplate plaque centered on front wooden lip
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 11.dp)
                .clip(RoundedCornerShape(5.dp))
                .clickable(onClick = onOpenIndex)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(brassBorder, brassFill, brassBorder)
                    )
                )
                .border(0.8.dp, brassBorder, RoundedCornerShape(5.dp))
                .padding(horizontal = 14.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = plateLabel.uppercase(),
                    style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 1.1.sp),
                    color = if (isDark) Color(0xFF1F1610) else Color(0xFF332619),
                    maxLines = 1
                )
                if (counterLabel.isNotBlank()) {
                    Text("· $counterLabel ▾", style = typo.stampMono.copy(fontSize = 7.sp), color = if (isDark) Color(0xFF1F1610).copy(alpha = 0.78f) else Color(0xFF332619).copy(alpha = 0.82f), maxLines = 1)
                }
            }
        }
    }
}

/**
 * Clean square matte cardboard LP sleeve with subtle 2.dp cream spine/edge thickness and
 * full-bleed album cover (zero badges or text overlays cluttering artwork).
 */
@Composable
internal fun LpJacketSleeveCard(
    item: MusicCatalogItem,
    dimAlpha: Float,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    val cardboardEdge = if (colors.isDark) Color(0xFF6B5D52) else Color(0xFFE9DEC9)
    val fallbackBgTop = when (item.type) {
        CatalogItemType.PLAYLIST -> if (colors.isDark) Color(0xFF38413A) else Color(0xFFDCE4DC)
        CatalogItemType.ALBUM -> if (colors.isDark) Color(0xFF473732) else Color(0xFFE8D5CD)
        else -> if (colors.isDark) Color(0xFF3F3530) else Color(0xFFEAE0D0)
    }
    val fallbackBgBottom = if (colors.isDark) Color(0xFF28221F) else Color(0xFFD9C7B2)
    val botanical = when (item.type) {
        CatalogItemType.PLAYLIST -> BotanicalKind.Eucalyptus
        CatalogItemType.ALBUM -> BotanicalKind.OliveLeaf
        else -> BotanicalKind.WildRosePetal
    }

    Box(
        modifier = modifier
            .background(cardboardEdge, RoundedCornerShape(8.dp))
            .padding(top = 2.dp, end = 2.dp) // Subtle 2.dp cardboard lip thickness
            .clip(RoundedCornerShape(7.dp))
            .background(Brush.linearGradient(listOf(fallbackBgTop, fallbackBgBottom)))
            .border(0.8.dp, colors.inkMuted.copy(alpha = 0.28f), RoundedCornerShape(7.dp))
            .paperFiberGrain(seed = item.id.hashCode())
    ) {
        // Printed vintage botanical LP jacket fallback
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            PressedBotanical(
                kind = botanical,
                tint = colors.antiqueBrass.copy(alpha = 0.65f),
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = item.title,
                style = typo.cardCover.copy(fontSize = 18.sp),
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.subtitle,
                    style = typo.bodyWarm.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Clean full-bleed album cover artwork (zero pills/badges covering it)
        if (!item.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = item.artworkUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Left cardboard spine fold shadow + faint corner paper highlight
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        )

        if (dimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0f, 0.58f)))
            )
        }
    }
}

/**
 * Peeking vinyl disc sliding out the right edge of the front LP sleeve when pulled upward.
 */
@Composable
internal fun PeekingVinylDisc(
    artworkUrl: String?,
    labelTint: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF28221F), Color(0xFF171311), Color(0xFF0E0C0A)),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Fine vinyl grooves
            var r = radius * 0.40f
            var idx = 0
            while (r < radius * 0.96f) {
                drawCircle(
                    color = Color.White.copy(alpha = if (idx % 2 == 0) 0.09f else 0.04f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 0.9.dp.toPx())
                )
                r += 4.2.dp.toPx()
                idx++
            }
        }

        // Paper center record label
        Box(
            modifier = Modifier
                .fillMaxSize(0.36f)
                .clip(CircleShape)
                .background(labelTint)
                .border(0.8.dp, Color(0xFFC2A265), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (!artworkUrl.isNullOrBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            // Tiny brass spindle hole
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF26201D))
                    .border(1.dp, Color(0xFFC2A265), CircleShape)
            )
        }
    }
}
