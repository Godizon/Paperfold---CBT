package com.example.ui.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityTicketEntity
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PerforatedTicketShape
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.foilShimmer
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.motion.rememberTiltOffset
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Die-cut kraft pocket front silhouette featuring a true carved semi-circular thumb notch
 * along its upper lip so peeking tickets rest cleanly behind the curved edge.
 */
fun kraftPocketFrontShape(notchWidthDp: Dp = 66.dp, notchDepthDp: Dp = 24.dp, cornerDp: Dp = 20.dp) =
    GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val r = (cornerDp.value * (w / 320f)).coerceIn(14f, 44f)
        val nw = (notchWidthDp.value * (w / 320f)).coerceAtMost(w * 0.36f)
        val nd = (notchDepthDp.value * (w / 320f)).coerceAtMost(h * 0.25f)
        val cx = w / 2f

        moveTo(r, 0f)
        lineTo(cx - nw, 0f)
        cubicTo(
            cx - nw * 0.62f, nd * 1.15f,
            cx + nw * 0.62f, nd * 1.15f,
            cx + nw, 0f
        )
        lineTo(w - r, 0f)
        quadraticTo(w, 0f, w, r)
        lineTo(w, h - r)
        quadraticTo(w, h, w - r, h)
        lineTo(r, h)
        quadraticTo(0f, h, 0f, h - r)
        lineTo(0f, r)
        quadraticTo(0f, 0f, r, 0f)
        close()
    }

/**
 * Unique engraved vector glyphs rendered with Compose Canvas for each vintage activity ticket.
 */
@Composable
fun TicketGlyphCanvas(
    iconKey: String,
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val softFill = accent.copy(alpha = 0.24f)

        when (iconKey) {
            "walk" -> {
                // Vintage walking boot silhouette + tiny leaf sprig
                val boot = Path().apply {
                    moveTo(w * 0.28f, h * 0.24f)
                    lineTo(w * 0.50f, h * 0.24f)
                    lineTo(w * 0.52f, h * 0.58f)
                    quadraticTo(w * 0.72f, h * 0.58f, w * 0.79f, h * 0.72f)
                    lineTo(w * 0.79f, h * 0.80f)
                    lineTo(w * 0.24f, h * 0.80f)
                    close()
                }
                drawPath(boot, color = softFill)
                drawPath(boot, color = tint, style = stroke)
                drawLine(tint, Offset(w * 0.22f, h * 0.80f), Offset(w * 0.82f, h * 0.80f), 2.2.dp.toPx(), StrokeCap.Round)
                // Little laces
                drawLine(tint, Offset(w * 0.44f, h * 0.36f), Offset(w * 0.55f, h * 0.36f), 1.3.dp.toPx(), StrokeCap.Round)
                drawLine(tint, Offset(w * 0.45f, h * 0.47f), Offset(w * 0.56f, h * 0.47f), 1.3.dp.toPx(), StrokeCap.Round)
                // Leaf sprig beside boot
                val leaf = Path().apply {
                    moveTo(w * 0.66f, h * 0.48f)
                    cubicTo(w * 0.62f, h * 0.28f, w * 0.76f, h * 0.16f, w * 0.86f, h * 0.20f)
                    cubicTo(w * 0.88f, h * 0.36f, w * 0.78f, h * 0.46f, w * 0.66f, h * 0.48f)
                    close()
                }
                drawPath(leaf, color = accent.copy(alpha = 0.36f))
                drawPath(leaf, color = tint.copy(alpha = 0.8f), style = Stroke(width = 1.2.dp.toPx()))
            }

            "music" -> {
                // Engraved vinyl disc with label + sheen arc
                val c = Offset(w * 0.5f, h * 0.5f)
                val r = minOf(w, h) * 0.42f
                drawCircle(color = tint.copy(alpha = 0.85f), radius = r, center = c)
                drawCircle(color = Color.White.copy(alpha = 0.20f), radius = r * 0.80f, center = c, style = Stroke(0.9.dp.toPx()))
                drawCircle(color = Color.White.copy(alpha = 0.14f), radius = r * 0.63f, center = c, style = Stroke(0.9.dp.toPx()))
                drawArc(
                    color = Color.White.copy(alpha = 0.35f),
                    startAngle = 210f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.78f),
                    size = Size(r * 1.56f, r * 1.56f),
                    style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(color = accent, radius = r * 0.36f, center = c)
                drawCircle(color = Color(0xFFFAF6F0), radius = r * 0.10f, center = c)
            }

            "friend" -> {
                // Steaming teacup & saucer
                val cup = Path().apply {
                    moveTo(w * 0.22f, h * 0.44f)
                    lineTo(w * 0.70f, h * 0.44f)
                    lineTo(w * 0.66f, h * 0.70f)
                    quadraticTo(w * 0.46f, h * 0.80f, w * 0.26f, h * 0.70f)
                    close()
                }
                drawPath(cup, color = softFill)
                drawPath(cup, color = tint, style = stroke)
                // Handle
                drawArc(
                    color = tint,
                    startAngle = -80f,
                    sweepAngle = 165f,
                    useCenter = false,
                    topLeft = Offset(w * 0.62f, h * 0.47f),
                    size = Size(w * 0.20f, h * 0.20f),
                    style = stroke
                )
                // Saucer
                drawLine(tint, Offset(w * 0.16f, h * 0.79f), Offset(w * 0.76f, h * 0.79f), 2.dp.toPx(), StrokeCap.Round)
                // Steam curls
                listOf(0.35f, 0.48f, 0.60f).forEach { sx ->
                    val steam = Path().apply {
                        moveTo(w * sx, h * 0.36f)
                        quadraticTo(w * (sx - 0.05f), h * 0.26f, w * (sx + 0.02f), h * 0.17f)
                    }
                    drawPath(steam, color = tint.copy(alpha = 0.65f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            "creative" -> {
                // Vintage palette + angled paintbrush
                val palette = Path().apply {
                    moveTo(w * 0.20f, h * 0.56f)
                    cubicTo(w * 0.16f, h * 0.22f, w * 0.68f, h * 0.16f, w * 0.82f, h * 0.44f)
                    cubicTo(w * 0.88f, h * 0.60f, w * 0.70f, h * 0.64f, w * 0.62f, h * 0.68f)
                    cubicTo(w * 0.56f, h * 0.82f, w * 0.24f, h * 0.84f, w * 0.20f, h * 0.56f)
                    close()
                }
                drawPath(palette, color = softFill)
                drawPath(palette, color = tint, style = stroke)
                drawCircle(color = accent, radius = w * 0.06f, center = Offset(w * 0.36f, h * 0.40f))
                drawCircle(color = tint.copy(alpha = 0.6f), radius = w * 0.05f, center = Offset(w * 0.52f, h * 0.34f))
                drawCircle(color = accent.copy(alpha = 0.75f), radius = w * 0.05f, center = Offset(w * 0.66f, h * 0.44f))
                drawCircle(color = tint, radius = w * 0.05f, center = Offset(w * 0.38f, h * 0.62f), style = Stroke(1.2.dp.toPx()))
                // Brush handle across
                drawLine(tint, Offset(w * 0.26f, h * 0.82f), Offset(w * 0.74f, h * 0.22f), 2.dp.toPx(), StrokeCap.Round)
            }

            "task" -> {
                // Folded note card + crisp check
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(w * 0.20f, h * 0.18f),
                    size = Size(w * 0.60f, h * 0.66f),
                    cornerRadius = CornerRadius(4.dp.toPx())
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.20f, h * 0.18f),
                    size = Size(w * 0.60f, h * 0.66f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                    style = stroke
                )
                // Dog-ear corner
                drawLine(tint, Offset(w * 0.62f, h * 0.18f), Offset(w * 0.80f, h * 0.36f), 1.3.dp.toPx())
                // Ruled mini lines
                drawLine(tint.copy(alpha = 0.45f), Offset(w * 0.30f, h * 0.38f), Offset(w * 0.58f, h * 0.38f), 1.1.dp.toPx())
                drawLine(tint.copy(alpha = 0.45f), Offset(w * 0.30f, h * 0.70f), Offset(w * 0.70f, h * 0.70f), 1.1.dp.toPx())
                // Crisp checkmark
                val check = Path().apply {
                    moveTo(w * 0.33f, h * 0.54f)
                    lineTo(w * 0.45f, h * 0.64f)
                    lineTo(w * 0.66f, h * 0.43f)
                }
                drawPath(check, color = accent, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            else -> {
                // Engraved 4-point stationery star
                val star = Path().apply {
                    moveTo(w * 0.5f, h * 0.14f)
                    quadraticTo(w * 0.55f, h * 0.45f, w * 0.86f, h * 0.5f)
                    quadraticTo(w * 0.55f, h * 0.55f, w * 0.5f, h * 0.86f)
                    quadraticTo(w * 0.45f, h * 0.55f, w * 0.14f, h * 0.5f)
                    quadraticTo(w * 0.45f, h * 0.45f, w * 0.5f, h * 0.14f)
                    close()
                }
                drawPath(star, color = softFill)
                drawPath(star, color = tint, style = stroke)
            }
        }
    }
}

/**
 * Peeking vintage admission ticket with PerforatedTicketShape, pastel tint,
 * double engraved ink border, dashed stub perforation, and unique Canvas glyph.
 */
@Composable
fun VintageActivityTicket(
    ticket: ActivityTicketEntity,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val ticketTint = remember(colors.cardstockPrimary, accent, colors.isDark) {
        lerp(colors.cardstockPrimary, accent, if (colors.isDark) 0.18f else 0.13f)
    }
    val shape = remember { PerforatedTicketShape(notchRadiusDp = 8.dp, scallopCountVertical = 6, scallopDepthDp = 2.4.dp) }

    Box(
        modifier = modifier
            .paperElevationShadow(elevationDp = 4.dp, shape = shape)
            .clip(shape)
            .background(ticketTint)
            .paperFiberGrain(seed = 200 + ticket.id.toInt())
            .clickable(onClick = onClick)
            .testTag("ticket_${ticket.iconKey}")
    ) {
        // Double engraved ink border + dashed bottom stub perforation
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outer = 6.dp.toPx()
            val inner = 10.dp.toPx()
            drawRoundRect(
                color = accent.copy(alpha = 0.55f),
                topLeft = Offset(outer, outer),
                size = Size(size.width - outer * 2f, size.height - outer * 2f),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            drawRoundRect(
                color = colors.inkMuted.copy(alpha = 0.35f),
                topLeft = Offset(inner, inner),
                size = Size(size.width - inner * 2f, size.height - inner * 2f),
                cornerRadius = CornerRadius(2.dp.toPx()),
                style = Stroke(width = 0.75.dp.toPx())
            )
            val perfY = size.height * 0.78f
            drawLine(
                color = colors.inkMuted.copy(alpha = 0.45f),
                start = Offset(inner, perfY),
                end = Offset(size.width - inner, perfY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (ticket.suggestedMinutes != null) "${ticket.suggestedMinutes} MIN" else "NO RUSH",
                style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 1.sp),
                color = accent,
                maxLines = 1
            )
            TicketGlyphCanvas(
                iconKey = ticket.iconKey,
                tint = colors.inkPrimary,
                accent = accent,
                size = 42.dp
            )
            Text(
                text = ticket.title,
                style = typo.bodyWarm.copy(fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "ADMIT ONE",
                style = typo.stampMono.copy(fontSize = 7.5.sp, letterSpacing = 1.2.sp),
                color = colors.inkMuted
            )
        }
    }
}

/**
 * Charming blank ivory ticket peeking from the side inviting the user to write a custom step.
 */
@Composable
fun CustomBlankTicket(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val shape = remember { PerforatedTicketShape(notchRadiusDp = 8.dp, scallopCountVertical = 6, scallopDepthDp = 2.4.dp) }

    Box(
        modifier = modifier
            .paperElevationShadow(elevationDp = 3.dp, shape = shape)
            .clip(shape)
            .background(colors.cardstockPrimary)
            .paperFiberGrain(seed = 909)
            .clickable(onClick = onClick)
            .testTag("ticket_custom_blank")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val inset = 8.dp.toPx()
            drawRoundRect(
                color = colors.inkMuted.copy(alpha = 0.45f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(
                    width = 1.1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.terracotta.copy(alpha = 0.2f))
                    .border(1.dp, colors.terracottaDeep.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.terracottaDeep, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "+ Write\nyour own",
                style = typo.handwrittenAccent.copy(fontSize = 19.sp, lineHeight = 22.sp),
                color = colors.inkPrimary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Stitched warm terracotta & kraft pocket envelope holding fanned peeking vintage tickets.
 * Supports staggered fan-out entry and a ~650ms physical riffle shuffle animation.
 */
@Composable
fun DieCutKraftPocket(
    modifier: Modifier = Modifier,
    pocketContent: @Composable BoxScope.() -> Unit,
    fanContent: @Composable BoxScope.() -> Unit
) {
    val colors = PaperStudio.colors
    val tilt by rememberTiltOffset(enabled = true)
    val pocketShape = remember { kraftPocketFrontShape(notchWidthDp = 56.dp, notchDepthDp = 22.dp, cornerDp = 20.dp) }
    val reducedMotion = LocalReducedMotion.current
    val slideOffset = remember { Animatable(if (reducedMotion) 0f else 36f) }

    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            slideOffset.animateTo(
                targetValue = 0f,
                animationSpec = PaperMotionSpecs.PopUpRiseSpring
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = slideOffset.value.dp.toPx()
            }
    ) {
        // Back lining wall inside pocket so tickets sit between back wall & front lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp)
                .height(220.dp)
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
                            colors.terracotta.copy(alpha = if (colors.isDark) 0.48f else 0.62f)
                        )
                    )
                )
                .paperFiberGrain(seed = 313)
        )

        // Peeking fanned tickets behind the carved lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 112.dp),
            contentAlignment = Alignment.BottomCenter,
            content = fanContent
        )

        // Front stitched die-cut kraft pocket lip overlapping lower portion of tickets
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(top = 128.dp)
                .paperElevationShadow(elevationDp = 7.dp, shape = pocketShape)
                .clip(pocketShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(colors.cardstockKraft, colors.terracotta, 0.36f),
                            lerp(colors.cardstockKraft, colors.terracottaDeep, if (colors.isDark) 0.42f else 0.24f)
                        )
                    )
                )
                .paperFiberGrain(seed = 407)
                .stitchedBorder(
                    color = colors.cardstockPrimary.copy(alpha = if (colors.isDark) 0.32f else 0.62f),
                    insetDp = 9.dp,
                    cornerRadiusDp = 13.dp,
                    strokeWidthDp = 1.4.dp
                )
        ) {
            // Subtle warm rim shadow along the curved top lip
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
            ) {
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(18.dp.toPx(), 1.5.dp.toPx()),
                    end = Offset(size.width * 0.33f, 1.5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(size.width * 0.67f, 1.5.dp.toPx()),
                    end = Offset(size.width - 18.dp.toPx(), 1.5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Delicate pressed botanical corner accent
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 6.dp)
                    .graphicsLayer {
                        translationX = tilt.x * 4f
                        translationY = tilt.y * 3f
                        rotationZ = -18f
                    }
                    .alpha(0.75f)
            ) {
                PressedBotanical(
                    kind = BotanicalKind.OliveLeaf,
                    size = 38.dp,
                    tint = colors.sageLeafDeep
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 6.dp)
                    .graphicsLayer {
                        translationX = -tilt.x * 3f
                        translationY = tilt.y * 2f
                        rotationZ = 14f
                    }
                    .alpha(0.82f)
            ) {
                PressedBotanical(
                    kind = BotanicalKind.Chamomile,
                    size = 34.dp,
                    tint = colors.antiqueBrass
                )
            }

            pocketContent()
        }
    }
}

/**
 * Engraved antique brass pocket-watch dial with a sweeping fountain-pen hand and
 * a tactile crown play/pause button at the top.
 */
@Composable
fun BrassPocketWatchDial(
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val tilt by rememberTiltOffset(enabled = true)
    val mins = (remainingSeconds / 60).coerceAtLeast(0)
    val secs = (remainingSeconds % 60).coerceAtLeast(0)
    val formatted = "%02d:%02d".format(mins, secs)

    val safeTotal = totalSeconds.coerceAtLeast(1)
    val targetSweep = (1f - (remainingSeconds.toFloat() / safeTotal.toFloat())).coerceIn(0f, 1f)
    val sweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
        label = "watch_sweep"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            // Top winding crown acting as Play/Pause control (48.dp touch target)
            Box(
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .minimumInteractiveComponentSize()
                    .size(width = 48.dp, height = 48.dp)
                    .clickable(onClick = onToggle)
                    .testTag("ex3_watch_crown_toggle"),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)
                                )
                            )
                            .border(0.8.dp, colors.brassShadow.copy(alpha = 0.7f), RoundedCornerShape(5.dp))
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 8.dp, height = 10.dp)
                            .background(colors.antiqueBrass)
                    )
                }
            }

            // Antique brass dial face
            Box(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .size(134.dp)
                    .paperElevationShadow(elevationDp = 6.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                            start = Offset(0f, 0f),
                            end = Offset(140f, 140f)
                        )
                    )
                    .foilShimmer(tilt.x, tilt.y, enabled = true)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(120.dp)) {
                    val r = size.minDimension / 2f
                    val c = Offset(size.width / 2f, size.height / 2f)

                    // Ivory porcelain dial
                    drawCircle(color = colors.cardstockPrimary, radius = r, center = c)
                    drawCircle(
                        color = colors.antiqueBrass.copy(alpha = 0.55f),
                        radius = r * 0.92f,
                        center = c,
                        style = Stroke(1.dp.toPx())
                    )

                    // Elapsed progress arc
                    drawArc(
                        color = accent.copy(alpha = 0.30f),
                        startAngle = -90f,
                        sweepAngle = sweep * 360f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.79f, c.y - r * 0.79f),
                        size = Size(r * 1.58f, r * 1.58f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 12 engraved ticks
                    repeat(12) { i ->
                        val ang = (i * 30.0 - 90.0) * PI / 180.0
                        val isQuarter = i % 3 == 0
                        val innerR = r * if (isQuarter) 0.70f else 0.77f
                        val outerR = r * 0.87f
                        drawLine(
                            color = if (isQuarter) colors.inkPrimary else colors.inkMuted.copy(alpha = 0.65f),
                            start = Offset(c.x + cos(ang).toFloat() * innerR, c.y + sin(ang).toFloat() * innerR),
                            end = Offset(c.x + cos(ang).toFloat() * outerR, c.y + sin(ang).toFloat() * outerR),
                            strokeWidth = if (isQuarter) 1.9.dp.toPx() else 1.1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Sweeping fountain-pen clock hand
                    val handDeg = sweep * 360f
                    rotate(degrees = handDeg, pivot = c) {
                        drawLine(
                            color = colors.inkPrimary,
                            start = Offset(c.x, c.y + r * 0.14f),
                            end = Offset(c.x, c.y - r * 0.64f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Nib diamond tip
                        val nib = Path().apply {
                            moveTo(c.x, c.y - r * 0.74f)
                            lineTo(c.x + 3.2.dp.toPx(), c.y - r * 0.56f)
                            lineTo(c.x, c.y - r * 0.60f)
                            lineTo(c.x - 3.2.dp.toPx(), c.y - r * 0.56f)
                            close()
                        }
                        drawPath(nib, color = accent)
                    }

                    // Center brass pin
                    drawCircle(color = colors.antiqueBrass, radius = 4.dp.toPx(), center = c)
                    drawCircle(color = colors.inkPrimary, radius = 1.6.dp.toPx(), center = c)
                }

                // Crisp monospace dial readout tucked below center pin
                Text(
                    text = formatted,
                    style = typo.stampMono.copy(fontSize = 13.sp, letterSpacing = 1.2.sp),
                    color = colors.inkPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp)
                )
            }
        }

        // Gentle play/pause + reset row (all 48.dp touch targets)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onToggle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isRunning) "Pause timer" else "Start timer",
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isRunning) "Pause" else "Start",
                        style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                        color = colors.inkPrimary
                    )
                }
            }
            IconButton(
                onClick = onReset,
                modifier = Modifier.testTag("ex3_watch_reset")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer", tint = colors.inkSecondary)
            }
        }
    }
}

/**
 * Tiny decorative paper vinyl record that slowly rotates while on screen
 * (pauses automatically when Gentle Motion or system reduced motion is active).
 */
@Composable
fun PaperVinylRecord(
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 98.dp
) {
    val colors = PaperStudio.colors
    val reducedMotion = LocalReducedMotion.current
    val rotation = if (reducedMotion) 0f else {
        val transition = rememberInfiniteTransition(label = "vinyl_spin")
        val deg by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing), RepeatMode.Restart),
            label = "vinyl_deg"
        )
        deg
    }

    Box(
        modifier = modifier
            .size(size)
            .paperElevationShadow(elevationDp = 4.dp, shape = CircleShape)
            .rotate(rotation),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f
            drawCircle(color = colors.inkPrimary.copy(alpha = 0.88f), radius = r, center = c)
            listOf(0.86f, 0.74f, 0.62f, 0.50f).forEachIndexed { idx, frac ->
                drawCircle(
                    color = Color.White.copy(alpha = if (idx % 2 == 0) 0.14f else 0.08f),
                    radius = r * frac,
                    center = c,
                    style = Stroke(0.9.dp.toPx())
                )
            }
            // Specular wedge highlight
            drawArc(
                color = Color.White.copy(alpha = 0.18f),
                startAngle = 200f,
                sweepAngle = 42f,
                useCenter = false,
                topLeft = Offset(c.x - r * 0.78f, c.y - r * 0.78f),
                size = Size(r * 1.56f, r * 1.56f),
                style = Stroke(width = 8.dp.toPx())
            )
            // Paper center label
            drawCircle(color = accent, radius = r * 0.36f, center = c)
            drawCircle(
                color = colors.cardstockPrimary.copy(alpha = 0.55f),
                radius = r * 0.30f,
                center = c,
                style = Stroke(1.dp.toPx())
            )
            // Spindle hole
            drawCircle(color = colors.cardstockPrimary, radius = r * 0.09f, center = c)
            // Tiny track mark dot
            drawCircle(color = colors.cardstockPrimary.copy(alpha = 0.72f), radius = 2.dp.toPx(), center = Offset(c.x, c.y - r * 0.21f))
        }
    }
}

/**
 * Signature interactive perforated stub tear-off!
 * Dragging left → right progressively unzips a dotted perforation line with widening
 * notch gap and rhythmic softTick() haptics. At >= 85%, fires paperTear() haptic,
 * curls the stub (+18° Z, +22° Y), and flutters it gently downward off-screen (580ms).
 * Includes a discreet tap-to-complete fallback for accessibility / Reduced Motion.
 */
@Composable
fun PerforatedStubTearOff(
    isTorn: Boolean,
    accent: Color,
    hapticsEnabled: Boolean,
    onTorn: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "ex3_tear_stub"
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()
    val scope = rememberCoroutineScope()

    var dragProgress by remember { mutableFloatStateOf(if (isTorn) 1f else 0f) }
    var lastTickBucket by remember { mutableIntStateOf(0) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var isDetaching by remember { mutableStateOf(false) }

    val stubFall = remember { Animatable(if (isTorn) 1f else 0f) }

    LaunchedEffect(isTorn) {
        if (!isTorn) {
            dragProgress = 0f
            lastTickBucket = 0
            isDetaching = false
            stubFall.snapTo(0f)
        }
    }

    fun triggerCompleteTear() {
        if (isDetaching || isTorn) return
        isDetaching = true
        dragProgress = 1f
        PaperHaptics.paperTear(view, hapticsEnabled)
        sound.playPaperTear()
        scope.launch {
            if (reducedMotion) {
                stubFall.snapTo(1f)
            } else {
                stubFall.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 580, easing = FastOutSlowInEasing)
                )
            }
            onTorn()
        }
    }

    val density = LocalDensity.current
    val knobPx = with(density) { 40.dp.toPx() }
    val usablePx = (trackWidthPx - knobPx).coerceAtLeast(1f)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isTorn) {
            // Perforated line + curling tearable stub
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(isTorn, isDetaching) {
                        if (isTorn || isDetaching) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragProgress >= 0.85f) {
                                    triggerCompleteTear()
                                } else {
                                    // Relax gently back if released early
                                    scope.launch {
                                        val start = dragProgress
                                        val anim = Animatable(start)
                                        anim.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 240f)) {
                                            dragProgress = value
                                        }
                                        lastTickBucket = 0
                                    }
                                }
                            },
                            onDragCancel = {
                                dragProgress = 0f
                                lastTickBucket = 0
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val next = ((change.position.x - knobPx * 0.3f) / usablePx).coerceIn(0f, 1f)
                                if (next >= dragProgress) {
                                    dragProgress = next
                                    val bucket = (next * 8f).toInt()
                                    if (bucket > lastTickBucket) {
                                        lastTickBucket = bucket
                                        PaperHaptics.softTick(view, hapticsEnabled)
                                    }
                                    if (next >= 0.85f) {
                                        triggerCompleteTear()
                                    }
                                }
                            }
                        )
                    }
                    .testTag(testTag)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Dotted perforation line unzipping progressively left → right
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                    ) {
                        val splitX = size.width * dragProgress.coerceIn(0f, 1f)
                        val midY = size.height / 2f

                        // Already unzipped gap on the left with tiny torn paper teeth
                        if (splitX > 4f) {
                            val toothStep = 7.dp.toPx()
                            var tx = 0f
                            val topTeeth = Path().apply { moveTo(0f, midY - 2f) }
                            val botTeeth = Path().apply { moveTo(0f, midY + 2f) }
                            while (tx < splitX) {
                                val fracLeft = ((splitX - tx) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
                                val gap = (3.dp.toPx() + fracLeft * 6.dp.toPx())
                                topTeeth.lineTo(tx + toothStep * 0.5f, midY - gap * 0.6f)
                                topTeeth.lineTo((tx + toothStep).coerceAtMost(splitX), midY - gap * 0.2f)
                                botTeeth.lineTo(tx + toothStep * 0.5f, midY + gap * 0.7f)
                                botTeeth.lineTo((tx + toothStep).coerceAtMost(splitX), midY + gap * 0.3f)
                                tx += toothStep
                            }
                            drawPath(topTeeth, color = colors.inkMuted.copy(alpha = 0.55f), style = Stroke(1.dp.toPx()))
                            drawPath(botTeeth, color = accent.copy(alpha = 0.65f), style = Stroke(1.dp.toPx()))
                        }

                        // Remaining intact dotted perforation line on the right
                        if (splitX < size.width) {
                            drawLine(
                                color = colors.inkMuted.copy(alpha = 0.65f),
                                start = Offset(splitX, midY),
                                end = Offset(size.width, midY),
                                strokeWidth = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                                cap = StrokeCap.Round
                            )
                        }

                        // Brass tear-tab pointer indicator along line
                        val markerX = (splitX).coerceIn(10.dp.toPx(), size.width - 10.dp.toPx())
                        drawCircle(color = colors.antiqueBrass, radius = 5.dp.toPx(), center = Offset(markerX, midY))
                        drawCircle(color = Color.White.copy(alpha = 0.6f), radius = 2.dp.toPx(), center = Offset(markerX - 1.dp.toPx(), midY - 1.dp.toPx()))
                    }

                    // The tear-off lower stub card (curls & flutters off-screen after 85% tear)
                    val fall = stubFall.value
                    val liveCurl = (dragProgress * 0.35f + fall * 0.65f).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp),
                        color = lerp(colors.cardstockSecondary, accent, if (colors.isDark) 0.22f else 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.48f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .graphicsLayer {
                                this.cameraDistance = cameraDistance
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.95f, 0f)
                                rotationZ = if (reducedMotion) 0f else (dragProgress * 3.5f + fall * 18f)
                                rotationY = if (reducedMotion) 0f else (fall * 22f)
                                translationY = if (reducedMotion) 0f else (fall * 180.dp.toPx())
                                translationX = if (reducedMotion) 0f else (fall * 36.dp.toPx())
                                alpha = (1f - fall * 1.15f).coerceIn(0f, 1f)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Slide across to tear when done →",
                                    style = typo.bodyUi.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    color = colors.inkPrimary
                                )
                                Text(
                                    text = "STUB · ADMIT ONE GENTLE STEP",
                                    style = typo.stampMono.copy(fontSize = 8.sp, letterSpacing = 1.sp),
                                    color = colors.inkSecondary.copy(alpha = 0.78f + liveCurl * 0.15f)
                                )
                            }
                            Text(
                                text = "✂",
                                fontSize = 18.sp,
                                color = accent
                            )
                        }
                    }
                }
            }

            // Discreet accessible tap-to-complete fallback (48.dp touch target)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = { triggerCompleteTear() })
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (reducedMotion) "Tap to mark step complete" else "Or tap here to complete gently",
                    style = typo.bodyUi.copy(fontSize = 12.sp),
                    color = colors.inkMuted
                )
            }
        } else {
            // Subtle torn-edge completion stamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RubberInkStamp(
                    text = "Stub torn · beautifully done",
                    inkColor = colors.waxBotanicalSage,
                    rotationDegrees = -1.5f,
                    pressed = false
                )
            }
        }
    }
}

/**
 * Gentle payoff: 7 soft translucent pressed-rose/lavender paper petals drift peacefully
 * downward while a fresh gold-foil pressed flower sticker stamps onto a linen "Gentle Days" mat.
 * Zero flashy confetti, zero streaks or guilt.
 */
@Composable
fun PressedFlowerKeepsakeMat(
    flowerKey: String,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val reducedMotion = LocalReducedMotion.current
    val tilt by rememberTiltOffset(enabled = true)

    val petalProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val stampScale = remember { Animatable(if (reducedMotion) 1f else 1.55f) }
    val stampAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(flowerKey, reducedMotion) {
        if (!reducedMotion) {
            launch {
                stampAlpha.animateTo(1f, tween(220))
            }
            launch {
                stampScale.animateTo(1f, spring(dampingRatio = 0.56f, stiffness = 200f))
            }
            launch {
                petalProgress.animateTo(1f, tween(durationMillis = 2100, easing = FastOutSlowInEasing))
            }
        }
    }

    val botanical = when (flowerKey) {
        "lavender" -> BotanicalKind.Lavender
        "rose" -> BotanicalKind.WildRosePetal
        "eucalyptus" -> BotanicalKind.Eucalyptus
        else -> BotanicalKind.Chamomile
    }
    val petalColor = when (flowerKey) {
        "lavender" -> colors.dustySlate
        "rose" -> colors.dustyRose
        "eucalyptus" -> colors.sageLeaf
        else -> colors.antiqueBrass
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.cardstockSecondary.copy(alpha = if (colors.isDark) 0.58f else 0.78f))
            .border(1.dp, colors.antiqueBrass.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .paperFiberGrain(seed = 777)
    ) {
        // 7 softly drifting translucent pressed paper petals
        if (!reducedMotion && petalProgress.value < 0.99f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val p = petalProgress.value
                val seeds = listOf(0.10f, 0.24f, 0.39f, 0.54f, 0.68f, 0.81f, 0.92f)
                seeds.forEachIndexed { i, xFrac ->
                    val delayOffset = (i % 3) * 0.10f
                    val localP = ((p - delayOffset) / (1f - delayOffset)).coerceIn(0f, 1f)
                    if (localP > 0f && localP < 1f) {
                        val sway = sin(localP * PI * 2.2 + i * 1.4).toFloat() * 14.dp.toPx()
                        val px = size.width * xFrac + sway
                        val py = -10.dp.toPx() + localP * (size.height + 24.dp.toPx())
                        val alpha = (1f - abs(localP - 0.35f) / 0.65f).coerceIn(0f, 0.58f)
                        val tint = if (i % 2 == 0) colors.dustyRose else colors.dustySlate
                        rotate(degrees = localP * 110f + i * 32f, pivot = Offset(px, py)) {
                            drawOval(
                                color = tint.copy(alpha = alpha),
                                topLeft = Offset(px - 6.dp.toPx(), py - 3.5.dp.toPx()),
                                size = Size(12.dp.toPx(), 7.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Gold-foil pressed flower sticker
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .graphicsLayer {
                        scaleX = stampScale.value
                        scaleY = stampScale.value
                        alpha = stampAlpha.value
                    }
                    .clip(CircleShape)
                    .background(colors.cardstockPrimary)
                    .border(
                        width = 1.8.dp,
                        brush = Brush.linearGradient(
                            listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)
                        ),
                        shape = CircleShape
                    )
                    .foilShimmer(tilt.x, tilt.y, enabled = true),
                contentAlignment = Alignment.Center
            ) {
                PressedBotanical(
                    kind = botanical,
                    size = 34.dp,
                    tint = petalColor
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "GENTLE DAYS MAT",
                    style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                    color = colors.antiqueBrass
                )
                Text(
                    text = "A pressed flower placed on your mat",
                    style = typo.bodyWarm.copy(fontWeight = FontWeight.Medium, fontSize = 14.5.sp),
                    color = colors.inkPrimary
                )
                Text(
                    text = "Every small step simply stays here — no counters, no pressure.",
                    style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary
                )
            }
        }
    }
}
