package com.example.ui.craft

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.TiltOffset
import com.example.ui.motion.foilShimmer
import com.example.ui.theme.PaperStudio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Irregular organic wax seal button with raised bevel rim, embossed inner ring,
 * glossy specular arc, animated foil glint, and splitting crack state with wax flecks.
 */
@Composable
fun WaxSealButton(
    sealColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Eco,
    contentDescription: String = "Wax seal",
    size: Dp = 64.dp,
    isCracked: Boolean = false,
    tilt: TiltOffset = TiltOffset(),
    hapticsEnabled: Boolean = true
) {
    val view = LocalView.current
    val splitProgress by animateFloatAsState(
        targetValue = if (isCracked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "wax_crack_split"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isCracked) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.6f),
        label = "wax_press_scale"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = size * 0.6f)
            ) {
                PaperHaptics.waxCrack(view, hapticsEnabled)
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val darker = Color(
                red = (sealColor.red * 0.68f).coerceIn(0f, 1f),
                green = (sealColor.green * 0.68f).coerceIn(0f, 1f),
                blue = (sealColor.blue * 0.68f).coerceIn(0f, 1f)
            )
            val lighter = Color(
                red = (sealColor.red * 1.18f).coerceIn(0f, 1f),
                green = (sealColor.green * 1.18f).coerceIn(0f, 1f),
                blue = (sealColor.blue * 1.18f).coerceIn(0f, 1f)
            )

            // Warm umber contact drop shadow
            drawCircle(
                color = Color(0xFF3E2D20).copy(alpha = 0.28f),
                radius = r * 0.94f,
                center = center + Offset(1.5.dp.toPx(), 3.dp.toPx())
            )

            // Irregular scalloped organic wax rim
            val blob = Path()
            val steps = 64
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2.0 * PI
                val wobble = 0.90f + 0.07f * sin(theta * 5.0 + 0.4).toFloat() + 0.04f * cos(theta * 9.0 + 1.1).toFloat()
                val px = center.x + (r * wobble) * cos(theta).toFloat()
                val py = center.y + (r * wobble) * sin(theta).toFloat()
                if (i == 0) blob.moveTo(px, py) else blob.lineTo(px, py)
            }
            blob.close()

            drawPath(
                path = blob,
                brush = Brush.radialGradient(
                    colors = listOf(lighter, sealColor, darker),
                    center = center + Offset(-r * 0.24f + tilt.x * 10f, -r * 0.26f + tilt.y * 8f),
                    radius = r * 1.45f
                )
            )

            // Raised bevel inner rim
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = r * 0.72f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.18f),
                radius = r * 0.65f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Glossy top-left specular arc
            drawArc(
                color = Color.White.copy(alpha = 0.34f),
                startAngle = 205f + tilt.x * 18f,
                sweepAngle = 62f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.76f, center.y - r * 0.76f),
                size = Size(r * 1.52f, r * 1.52f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Splitting crack & scattering wax flecks when cracked
            if (splitProgress > 0.02f) {
                val crackPath = Path().apply {
                    moveTo(center.x - r * 0.16f, center.y - r * 0.85f)
                    lineTo(center.x + r * 0.10f, center.y - r * 0.24f)
                    lineTo(center.x - r * 0.11f, center.y + r * 0.22f)
                    lineTo(center.x + r * 0.18f, center.y + r * 0.86f)
                }
                drawPath(
                    path = crackPath,
                    color = Color(0xFFFAF6F0).copy(alpha = 0.92f * splitProgress),
                    style = Stroke(width = (2.4f * splitProgress).dp.toPx(), cap = StrokeCap.Round)
                )
                val fleckAngles = listOf(-0.6f, 0.5f, 1.8f, 2.7f, -2.1f)
                fleckAngles.forEachIndexed { i, ang ->
                    val dist = r * (0.95f + splitProgress * (0.28f + (i % 2) * 0.14f))
                    val fx = center.x + cos(ang) * dist
                    val fy = center.y + sin(ang) * dist
                    drawCircle(
                        color = sealColor.copy(alpha = (1f - splitProgress * 0.55f).coerceIn(0f, 1f)),
                        radius = (2.2f + (i % 2)).dp.toPx(),
                        center = Offset(fx, fy)
                    )
                }
            }
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFFAF6F0).copy(alpha = if (isCracked) 0.7f else 0.92f),
            modifier = Modifier
                .size((size * 0.36f).coerceAtLeast(18.dp))
                .foilShimmer(tilt.x, tilt.y, enabled = !isCracked)
        )
    }
}

/**
 * Translucent angled washi tape strip (alpha ~0.72f) with flat torn ends and subtle diagonal stripe pattern.
 */
@Composable
fun WashiTapeStrip(
    modifier: Modifier = Modifier,
    color: Color = PaperStudio.colors.sageLeaf,
    rotationDegrees: Float = -5f,
    width: Dp = 58.dp,
    height: Dp = 15.dp,
    floralDots: Boolean = false
) {
    Box(
        modifier = modifier
            .rotate(rotationDegrees)
            .size(width = width, height = height)
            .paperElevationShadow(elevationDp = 1.5.dp, shape = TornSlipShape(seed = 88, tearAmplitudeDp = 1.8.dp))
            .clip(RoundedCornerShape(1.5.dp))
            .drawBehind {
                drawRect(color = color.copy(alpha = 0.72f))
                if (floralDots) {
                    val step = 12.dp.toPx()
                    var x = 6.dp.toPx()
                    while (x < size.width - 4.dp.toPx()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.34f),
                            radius = 2.dp.toPx(),
                            center = Offset(x, size.height * 0.45f)
                        )
                        x += step
                    }
                } else {
                    val stripeSpacing = 8.dp.toPx()
                    var x = -size.height
                    while (x < size.width + size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(x, size.height),
                            end = Offset(x + size.height * 0.85f, 0f),
                            strokeWidth = 2.2.dp.toPx()
                        )
                        x += stripeSpacing
                    }
                }
            }
    )
}

/**
 * Dashed rounded ink thread stitching border (1.5.dp).
 */
fun Modifier.stitchedBorder(
    color: Color? = null,
    insetDp: Dp = 7.dp,
    cornerRadiusDp: Dp = 11.dp,
    strokeWidthDp: Dp = 1.5.dp
): Modifier = composed {
    val threadColor = color ?: PaperStudio.colors.inkMuted.copy(alpha = 0.45f)
    drawWithCache {
        val inset = insetDp.toPx()
        val corner = cornerRadiusDp.toPx()
        val stroke = Stroke(
            width = strokeWidthDp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            cap = StrokeCap.Round
        )
        onDrawWithContent {
            drawContent()
            drawRoundRect(
                color = threadColor,
                topLeft = Offset(inset, inset),
                size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(corner, corner),
                style = stroke
            )
        }
    }
}

/**
 * Concentric metallic antique brass eyelet with dark punched hole & specular highlight.
 */
@Composable
fun BrassEyelet(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tilt: TiltOffset = TiltOffset()
) {
    val colors = PaperStudio.colors
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                center = c + Offset(-r * 0.3f + tilt.x * 3f, -r * 0.3f + tilt.y * 3f),
                radius = r * 1.3f
            ),
            radius = r,
            center = c
        )
        drawCircle(color = colors.inkPrimary.copy(alpha = 0.72f), radius = r * 0.45f, center = c)
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = r * 0.78f,
            center = c,
            style = Stroke(width = 0.8.dp.toPx())
        )
    }
}

/**
 * Solid antique brass brad fastener with specular glint.
 */
@Composable
fun BrassBrad(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tilt: TiltOffset = TiltOffset()
) {
    val colors = PaperStudio.colors
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(color = colors.shadowUmber.copy(alpha = 0.32f), radius = r * 0.96f, center = c + Offset(0.8f, 1.8f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                center = c + Offset(-r * 0.35f + tilt.x * 4f, -r * 0.35f + tilt.y * 4f),
                radius = r * 1.4f
            ),
            radius = r,
            center = c
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.52f),
            radius = r * 0.24f,
            center = c + Offset(-r * 0.28f, -r * 0.28f)
        )
    }
}

/**
 * Gently curved braided cotton twine with hand-tied bow silhouette and animated untied state.
 */
@Composable
fun TwineRibbon(
    isUntied: Boolean,
    modifier: Modifier = Modifier,
    twineColor: Color = Color(0xFFB79E7B)
) {
    val untieFrac by animateFloatAsState(
        targetValue = if (isUntied) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 150f),
        label = "twine_untie"
    )
    Canvas(modifier = modifier.fillMaxWidth().height(42.dp)) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val droop = untieFrac * 10.dp.toPx()
        val gap = untieFrac * 24.dp.toPx()

        // Left braided cord
        val leftPath = Path().apply {
            moveTo(0f, cy)
            quadraticTo(cx * 0.5f, cy + droop * 0.4f, cx - gap, cy + droop * 0.6f)
        }
        // Right braided cord
        val rightPath = Path().apply {
            moveTo(size.width, cy)
            quadraticTo(cx * 1.5f, cy + droop * 0.4f, cx + gap, cy + droop * 0.6f)
        }
        val cordStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        drawPath(leftPath, twineColor, style = cordStroke)
        drawPath(rightPath, twineColor, style = cordStroke)
        drawPath(
            leftPath,
            Color.White.copy(alpha = 0.35f),
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f))
        )
        drawPath(
            rightPath,
            Color.White.copy(alpha = 0.35f),
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f))
        )

        // Bow loops & hanging tails (fade & drift apart when untied)
        val bowAlpha = (1f - untieFrac * 0.85f).coerceIn(0f, 1f)
        if (bowAlpha > 0.04f) {
            val leftLoop = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx - 28.dp.toPx(), cy - 18.dp.toPx(), cx - 32.dp.toPx(), cy + 8.dp.toPx(), cx, cy)
            }
            val rightLoop = Path().apply {
                moveTo(cx, cy)
                cubicTo(cx + 28.dp.toPx(), cy - 18.dp.toPx(), cx + 32.dp.toPx(), cy + 8.dp.toPx(), cx, cy)
            }
            drawPath(leftLoop, twineColor.copy(alpha = bowAlpha), style = cordStroke)
            drawPath(rightLoop, twineColor.copy(alpha = bowAlpha), style = cordStroke)
            drawLine(twineColor.copy(alpha = bowAlpha), Offset(cx, cy), Offset(cx - 12.dp.toPx(), cy + 16.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
            drawLine(twineColor.copy(alpha = bowAlpha), Offset(cx, cy), Offset(cx + 12.dp.toPx(), cy + 16.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
            drawCircle(twineColor.copy(alpha = bowAlpha), radius = 3.5.dp.toPx(), center = Offset(cx, cy))
        }
    }
}

/**
 * Slightly rotated rubber ink stamp chip with an ink-soak press bounce animation.
 */
@Composable
fun RubberInkStamp(
    text: String,
    modifier: Modifier = Modifier,
    inkColor: Color = PaperStudio.colors.inkSecondary,
    rotationDegrees: Float = -2f,
    pressed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
        label = "stamp_press"
    )
    val baseModifier = modifier
        .graphicsLayer {
            rotationZ = rotationDegrees.coerceIn(-3f, 3f)
            scaleX = scale
            scaleY = scale
        }
        .clip(RoundedCornerShape(4.dp))
        .border(1.3.dp, inkColor.copy(alpha = 0.68f), RoundedCornerShape(4.dp))
        .then(if (onClick != null) Modifier.minimumInteractiveComponentSize().clickable(onClick = onClick) else Modifier)
        .padding(horizontal = 9.dp, vertical = 4.dp)

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Text(
            text = text.uppercase(),
            style = PaperStudio.typography.stampMono,
            color = inkColor.copy(alpha = 0.88f),
            maxLines = 1
        )
    }
}

enum class BotanicalKind {
    Eucalyptus,
    Lavender,
    Chamomile,
    OliveLeaf,
    WildRosePetal,
    FernFrond
}

/**
 * Delicate flat-vector pressed botanical illustrations rendered with Compose Canvas.
 */
@Composable
fun PressedBotanical(
    kind: BotanicalKind,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = PaperStudio.colors.sageLeafDeep
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stem = tint.copy(alpha = 0.72f)
        val soft = tint.copy(alpha = 0.42f)

        when (kind) {
            BotanicalKind.Eucalyptus -> {
                drawLine(stem, Offset(w * 0.5f, h * 0.92f), Offset(w * 0.5f, h * 0.14f), 1.8.dp.toPx(), StrokeCap.Round)
                val pairs = listOf(0.70f, 0.48f, 0.28f)
                pairs.forEachIndexed { idx, y ->
                    val s = 1f - idx * 0.16f
                    drawOval(soft, Offset(w * (0.5f - 0.30f * s), h * (y - 0.09f * s)), Size(w * 0.28f * s, h * 0.18f * s))
                    drawOval(soft, Offset(w * 0.52f, h * (y - 0.11f * s)), Size(w * 0.28f * s, h * 0.18f * s))
                }
            }
            BotanicalKind.Lavender -> {
                drawLine(stem, Offset(w * 0.5f, h * 0.94f), Offset(w * 0.5f, h * 0.16f), 1.6.dp.toPx(), StrokeCap.Round)
                listOf(0.20f, 0.30f, 0.40f, 0.50f, 0.60f).forEachIndexed { i, y ->
                    val spread = if (i == 0) 0.06f else 0.12f
                    drawCircle(tint.copy(alpha = 0.70f), radius = w * 0.075f, center = Offset(w * (0.5f - spread), h * y))
                    drawCircle(tint.copy(alpha = 0.55f), radius = w * 0.075f, center = Offset(w * (0.5f + spread), h * y))
                }
                drawCircle(tint.copy(alpha = 0.8f), radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.13f))
            }
            BotanicalKind.Chamomile -> {
                drawLine(stem, Offset(w * 0.5f, h * 0.94f), Offset(w * 0.5f, h * 0.44f), 1.8.dp.toPx(), StrokeCap.Round)
                val cx = w * 0.5f
                val cy = h * 0.38f
                repeat(10) { i ->
                    val ang = (i * 36.0) * PI / 180.0
                    val px = cx + cos(ang).toFloat() * w * 0.24f
                    val py = cy + sin(ang).toFloat() * w * 0.24f
                    drawCircle(Color(0xFFFAF6F0).copy(alpha = 0.92f), radius = w * 0.09f, center = Offset(px, py))
                }
                drawCircle(Color(0xFFD7B257), radius = w * 0.14f, center = Offset(cx, cy))
            }
            BotanicalKind.OliveLeaf -> {
                val leaf = Path().apply {
                    moveTo(w * 0.5f, h * 0.92f)
                    cubicTo(w * 0.14f, h * 0.62f, w * 0.18f, h * 0.20f, w * 0.5f, h * 0.08f)
                    cubicTo(w * 0.82f, h * 0.20f, w * 0.86f, h * 0.62f, w * 0.5f, h * 0.92f)
                    close()
                }
                drawPath(leaf, color = soft)
                drawPath(leaf, color = stem, style = Stroke(width = 1.2.dp.toPx()))
                drawLine(stem, Offset(w * 0.5f, h * 0.92f), Offset(w * 0.5f, h * 0.18f), 1.3.dp.toPx(), StrokeCap.Round)
            }
            BotanicalKind.WildRosePetal -> {
                val petal = Path().apply {
                    moveTo(w * 0.5f, h * 0.90f)
                    cubicTo(w * 0.12f, h * 0.72f, w * 0.10f, h * 0.22f, w * 0.42f, h * 0.14f)
                    quadraticTo(w * 0.5f, h * 0.26f, w * 0.58f, h * 0.14f)
                    cubicTo(w * 0.90f, h * 0.22f, w * 0.88f, h * 0.72f, w * 0.5f, h * 0.90f)
                    close()
                }
                drawPath(petal, color = soft)
                drawPath(petal, color = stem, style = Stroke(width = 1.1.dp.toPx()))
            }
            BotanicalKind.FernFrond -> {
                drawLine(stem, Offset(w * 0.5f, h * 0.94f), Offset(w * 0.5f, h * 0.10f), 1.5.dp.toPx(), StrokeCap.Round)
                repeat(6) { i ->
                    val y = h * (0.80f - i * 0.115f)
                    val len = w * (0.32f - i * 0.036f)
                    drawLine(soft, Offset(w * 0.5f, y), Offset(w * 0.5f - len, y - h * 0.06f), 3.dp.toPx(), StrokeCap.Round)
                    drawLine(soft, Offset(w * 0.5f, y), Offset(w * 0.5f + len, y - h * 0.06f), 3.dp.toPx(), StrokeCap.Round)
                }
            }
        }
    }
}

/**
 * Horizontal woven silk ribbon anchored by brass eyelets with a faceted sliding brass bead
 * and integer haptic ticks.
 */
@Composable
fun SilkRibbonSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 1..10,
    ribbonColor: Color = PaperStudio.colors.dustySlate,
    hapticsEnabled: Boolean = true
) {
    val colors = PaperStudio.colors
    val view = LocalView.current
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var lastEmitted by remember { mutableIntStateOf(value) }
    val span = (range.last - range.first).coerceAtLeast(1)
    val targetFrac = ((value - range.first).toFloat() / span).coerceIn(0f, 1f)
    val beadFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "ribbon_bead_frac"
    )
    val beadPx = with(LocalDensity.current) { 26.dp.toPx() }
    val usablePx = (trackWidthPx - beadPx).coerceAtLeast(1f)

    fun updateFromX(xPx: Float) {
        val f = ((xPx - beadPx / 2f) / usablePx).coerceIn(0f, 1f)
        val next = (range.first + (f * span).roundToInt()).coerceIn(range)
        if (next != lastEmitted) {
            lastEmitted = next
            PaperHaptics.softTick(view, hapticsEnabled)
            onValueChange(next)
        }
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        BrassEyelet(size = 13.dp)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(range) {
                    detectHorizontalDragGestures(
                        onDragStart = { updateFromX(it.x) },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            updateFromX(change.position.x)
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Woven silk ribbon body
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.cardstockSecondary)
                    .border(0.8.dp, colors.hairline, RoundedCornerShape(5.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((0.06f + beadFrac * 0.94f).coerceIn(0f, 1f))
                        .height(10.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(ribbonColor.copy(alpha = 0.42f), ribbonColor)
                            )
                        )
                )
            }

            // Faceted antique brass bead
            Box(
                modifier = Modifier
                    .offset { IntOffset((beadFrac * usablePx).roundToInt(), 0) }
                    .size(26.dp)
                    .paperElevationShadow(3.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                            center = Offset(9f, 9f),
                            radius = 28f
                        )
                    )
                    .border(1.2.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.42f))
                )
            }
        }
        BrassEyelet(size = 13.dp)
    }
}
