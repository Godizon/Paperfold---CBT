package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PaperTheme
import com.example.ui.theme.StampTextStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates a subtle seamless cotton-paper noise tile once and caches it for fast 60/120Hz rendering.
 */
@Composable
fun rememberPaperGrainBrush(isDark: Boolean, alpha: Float): Brush {
    return remember(isDark, alpha) {
        val size = 128
        val pixels = IntArray(size * size)
        val rng = Random(42)
        val baseLum = if (isDark) 245 else 54
        for (i in pixels.indices) {
            val v = rng.nextFloat()
            val a = when {
                v > 0.72f -> (alpha * 255f * (0.4f + rng.nextFloat() * 0.6f)).toInt()
                v < 0.14f -> (alpha * 180f * rng.nextFloat()).toInt()
                else -> 0
            }.coerceIn(0, 48)
            val shade = if (v > 0.5f) baseLum else if (isDark) 18 else 120
            pixels[i] = (a shl 24) or (shade shl 16) or (shade shl 8) or shade
        }
        val bitmap = android.graphics.Bitmap.createBitmap(pixels, size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val imageBitmap = ImageBitmap(bitmap.width, bitmap.height)
        val androidCanvas = android.graphics.Canvas(
            android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        )
        androidCanvas.drawBitmap(bitmap, 0f, 0f, null)
        ShaderBrush(
            ImageShader(
                image = bitmap.asComposeBitmapCompat(),
                tileModeX = TileMode.Repeated,
                tileModeY = TileMode.Repeated
            )
        ).also {
            // Keep lint quiet on unused helper
            @Suppress("UNUSED_EXPRESSION")
            imageBitmap
        }
    }
}

private fun android.graphics.Bitmap.asComposeBitmapCompat(): ImageBitmap = this.asImageBitmap()

/**
 * Full-bleed handcrafted paper desk surface with subtle fiber grain & warm radial lamp lighting.
 */
@Composable
fun PaperDeskBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = PaperTheme.palette
    val grainBrush = rememberPaperGrainBrush(palette.isDark, palette.grainAlpha)

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(palette.desk)
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (palette.isDark) palette.brass.copy(alpha = 0.08f)
                            else palette.cardPrimary.copy(alpha = 0.65f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.maxDimension * 0.72f
                    )
                )
                drawRect(brush = grainBrush)
            },
        content = content
    )
}

/**
 * Tactile cardstock container with subtle paper grain, hairline deckle border, and optional stitched seam.
 */
@Composable
fun CardstockSurface(
    modifier: Modifier = Modifier,
    color: Color = PaperTheme.palette.cardPrimary,
    borderColor: Color = PaperTheme.palette.hairline,
    shape: Shape = RoundedCornerShape(16.dp),
    elevation: Dp = 4.dp,
    stitched: Boolean = false,
    ruledLines: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = PaperTheme.palette
    val grainBrush = rememberPaperGrainBrush(palette.isDark, palette.grainAlpha * 0.9f)

    Surface(
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = if (palette.isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF5D4D3D).copy(alpha = 0.18f),
            spotColor = if (palette.isDark) Color.Black.copy(alpha = 0.45f) else Color(0xFF5D4D3D).copy(alpha = 0.16f)
        ),
        shape = shape,
        color = color,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.75f))
    ) {
        Box(
            modifier = Modifier
                .drawWithContent {
                    drawRect(brush = grainBrush)
                    if (ruledLines) {
                        val spacing = 28.dp.toPx()
                        var y = spacing * 1.4f
                        while (y < size.height - 16.dp.toPx()) {
                            drawLine(
                                color = palette.ruledLine,
                                start = Offset(18.dp.toPx(), y),
                                end = Offset(size.width - 18.dp.toPx(), y),
                                strokeWidth = 1.dp.toPx()
                            )
                            y += spacing
                        }
                    }
                    if (stitched) {
                        val inset = 7.dp.toPx()
                        drawRoundRect(
                            color = palette.inkMuted.copy(alpha = 0.35f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            cornerRadius = CornerRadius(11.dp.toPx(), 11.dp.toPx()),
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        )
                    }
                    drawContent()
                },
            content = content
        )
    }
}

/**
 * Tiny translucent washi-tape corner strip holding notes and cards in place.
 */
@Composable
fun WashiTapeStrip(
    modifier: Modifier = Modifier,
    color: Color = PaperTheme.palette.tape,
    rotationDegrees: Float = -6f,
    width: Dp = 56.dp,
    height: Dp = 15.dp
) {
    Box(
        modifier = modifier
            .rotate(rotationDegrees)
            .size(width = width, height = height)
            .clip(RoundedCornerShape(2.dp))
            .background(color)
            .border(0.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
    )
}

/**
 * Antique brass foil stamp badge with gentle tilt-driven specular shimmer.
 */
@Composable
fun InkStampBadge(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = PaperTheme.palette.inkSecondary,
    background: Color = Color.Transparent,
    rotationDegrees: Float = -1.5f
) {
    Box(
        modifier = modifier
            .rotate(rotationDegrees)
            .clip(RoundedCornerShape(4.dp))
            .background(background)
            .border(1.dp, tint.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            style = StampTextStyle,
            color = tint,
            maxLines = 1
        )
    }
}

/**
 * Tactile wax seal button with scalloped organic wax rim, brass highlight, and optional crack animation.
 */
@Composable
fun WaxSealButton(
    sealColor: Color,
    icon: ImageVector = Icons.Outlined.Eco,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    cracked: Boolean = false,
    tilt: TiltState = TiltState(),
    testTag: String = "wax_seal_button"
) {
    val scale by animateFloatAsState(
        targetValue = if (cracked) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "wax_seal_scale"
    )
    val rimAlpha by animateFloatAsState(
        targetValue = if (cracked) 0.4f else 1f,
        animationSpec = tween(260),
        label = "wax_seal_alpha"
    )

    Box(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .size(size.coerceAtLeast(48.dp))
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = rimAlpha
            }
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = size * 0.6f),
                onClick = onClick
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            // Soft drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.22f),
                radius = r * 0.94f,
                center = center + Offset(0f, 3.dp.toPx())
            )

            // Organic scalloped wax blob
            val blob = Path()
            val lobes = 14
            for (i in 0..lobes * 4) {
                val theta = (i.toFloat() / (lobes * 4)) * (2.0 * PI)
                val wobble = 0.91f + 0.08f * sin(theta * 5.0 + 0.6).toFloat() + 0.04f * cos(theta * 9.0).toFloat()
                val px = center.x + (r * wobble) * cos(theta).toFloat()
                val py = center.y + (r * wobble) * sin(theta).toFloat()
                if (i == 0) blob.moveTo(px, py) else blob.lineTo(px, py)
            }
            blob.close()
            drawPath(
                path = blob,
                brush = Brush.radialGradient(
                    colors = listOf(
                        sealColor.copy(alpha = 0.96f),
                        sealColor,
                        Color(
                            red = (sealColor.red * 0.72f).coerceIn(0f, 1f),
                            green = (sealColor.green * 0.72f).coerceIn(0f, 1f),
                            blue = (sealColor.blue * 0.72f).coerceIn(0f, 1f)
                        )
                    ),
                    center = center + Offset(tilt.x * 16f - r * 0.22f, tilt.y * 12f - r * 0.25f),
                    radius = r * 1.45f
                )
            )

            // Inner stamped depression ring
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = r * 0.70f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.16f),
                radius = r * 0.64f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            if (cracked) {
                val crack = Path().apply {
                    moveTo(center.x - r * 0.15f, center.y - r * 0.75f)
                    lineTo(center.x + r * 0.08f, center.y - r * 0.12f)
                    lineTo(center.x - r * 0.09f, center.y + r * 0.24f)
                    lineTo(center.x + r * 0.16f, center.y + r * 0.76f)
                }
                drawPath(
                    crack,
                    color = Color(0xFFFAF6F0).copy(alpha = 0.9f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFFAF6F0).copy(alpha = 0.92f),
            modifier = Modifier.size((size * 0.38f).coerceAtLeast(18.dp))
        )
    }
}

/**
 * Tactile silk ribbon slider with a draggable brass bead (values 1..10).
 * Gently shifts a watercolor wash tint behind the slider as intensity changes.
 */
@Composable
fun SilkRibbonSlider(
    value: Int,
    onValueChange: (Int) -> Unit,
    accentColor: Color,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    label: String = "Intensity",
    testTag: String = "silk_ribbon_slider"
) {
    val palette = PaperTheme.palette
    val view = LocalView.current
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var lastEmitted by remember { mutableIntStateOf(value) }
    val normalized = ((value - 1).coerceIn(0, 9)) / 9f
    val animatedWashAlpha by animateFloatAsState(
        targetValue = 0.08f + normalized * 0.24f,
        animationSpec = tween(220),
        label = "wash_alpha"
    )
    val animatedBeadFraction by animateFloatAsState(
        targetValue = normalized,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "bead_pos"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = animatedWashAlpha))
            .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = palette.ink
            )
            InkStampBadge(
                text = "$value / 10",
                tint = palette.ink,
                background = palette.cardPrimary.copy(alpha = 0.85f),
                rotationDegrees = 0f
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        val beadVisualPx = with(LocalDensity.current) { 26.dp.toPx() }
        Box(
            modifier = Modifier
                .testTag(testTag)
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val usable = (trackWidthPx - beadVisualPx).coerceAtLeast(1f)
                            val frac = ((offset.x - beadVisualPx / 2f) / usable).coerceIn(0f, 1f)
                            val next = (1 + (frac * 9f).roundToInt()).coerceIn(1, 10)
                            if (next != lastEmitted) {
                                lastEmitted = next
                                PaperHaptics.softTick(view, hapticsEnabled)
                                onValueChange(next)
                            }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val usable = (trackWidthPx - beadVisualPx).coerceAtLeast(1f)
                            val frac = ((change.position.x - beadVisualPx / 2f) / usable).coerceIn(0f, 1f)
                            val next = (1 + (frac * 9f).roundToInt()).coerceIn(1, 10)
                            if (next != lastEmitted) {
                                lastEmitted = next
                                PaperHaptics.softTick(view, hapticsEnabled)
                                onValueChange(next)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.CenterStart
        ) {
            // Silk ribbon track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(palette.cardSecondary.copy(alpha = 0.9f))
                    .border(0.8.dp, palette.hairline, RoundedCornerShape(5.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = (0.08f + animatedBeadFraction * 0.92f).coerceIn(0f, 1f))
                        .height(10.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.45f), accentColor)
                            )
                        )
                )
            }

            // Draggable brass bead
            val usablePx = (trackWidthPx - beadVisualPx).coerceAtLeast(1f)
            Box(
                modifier = Modifier
                    .offset { IntOffset((animatedBeadFraction * usablePx).roundToInt(), 0) }
                    .size(26.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFF3E2B8),
                                palette.brass,
                                palette.brassDeep
                            ),
                            center = Offset(10f, 10f),
                            radius = 30f
                        )
                    )
                    .border(1.5.dp, Color(0xFFFAF6F0).copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFAF6F0).copy(alpha = 0.7f))
                )
            }
        }

        // Quick tap step pills (accessible alternative to dragging)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Gentle (1)", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            Text("Intense (10)", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}

/**
 * Tactile stamped paper choice chip enforcing a 48.dp minimum touch target.
 */
@Composable
fun PaperStampChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = PaperTheme.palette.sage,
    leadingIcon: ImageVector? = null,
    testTag: String = "stamp_chip"
) {
    val palette = PaperTheme.palette
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.34f) else palette.cardPrimary,
        animationSpec = tween(180),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor else palette.hairline,
        animationSpec = tween(180),
        label = "chip_border"
    )

    Box(
        modifier = modifier
            .testTag(testTag)
            .minimumInteractiveComponentSize()
            .clickable(
                role = Role.Checkbox,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = bgColor,
            border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = palette.ink,
                        modifier = Modifier.size(14.dp)
                    )
                } else if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = palette.ink,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Interactive brass pull-tab slider used to reveal the Alternative Thought (Ex 1) or tear a ticket stub (Ex 3).
 */
@Composable
fun BrassPullTabSlider(
    promptLabel: String,
    completedLabel: String,
    isCompleted: Boolean,
    onCompleted: () -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    accentColor: Color = PaperTheme.palette.brass,
    perforated: Boolean = false,
    testTag: String = "brass_pull_tab"
) {
    val palette = PaperTheme.palette
    val view = LocalView.current
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var dragFraction by remember { mutableFloatStateOf(if (isCompleted) 1f else 0f) }
    val thumbSizeDp = 44.dp
    val thumbSizePx = with(LocalDensity.current) { thumbSizeDp.toPx() }
    val animatedFrac by animateFloatAsState(
        targetValue = if (isCompleted) 1f else dragFraction,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "pull_tab_frac"
    )

    val usablePx = (trackWidthPx - thumbSizePx).coerceAtLeast(1f)

    Box(
        modifier = modifier
            .testTag(testTag)
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isCompleted) palette.sage.copy(alpha = 0.25f) else palette.cardSecondary)
            .border(
                width = 1.dp,
                color = if (isCompleted) palette.sage else palette.hairline,
                shape = RoundedCornerShape(14.dp)
            )
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
            .clickable(enabled = !isCompleted) {
                PaperHaptics.confirmSeal(view, hapticsEnabled)
                dragFraction = 1f
                onCompleted()
            }
            .pointerInput(isCompleted) {
                if (isCompleted) return@pointerInput
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val next = (dragFraction + dragAmount / usablePx).coerceIn(0f, 1f)
                        if ((next * 10).toInt() != (dragFraction * 10).toInt()) {
                            PaperHaptics.softTick(view, hapticsEnabled)
                        }
                        dragFraction = next
                        if (next >= 0.82f) {
                            PaperHaptics.confirmSeal(view, hapticsEnabled)
                            dragFraction = 1f
                            onCompleted()
                        }
                    },
                    onDragEnd = {
                        if (dragFraction < 0.82f) {
                            dragFraction = 0f
                        }
                    }
                )
            }
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (perforated) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawLine(
                    color = palette.inkMuted.copy(alpha = 0.45f),
                    start = Offset(24.dp.toPx(), size.height / 2f),
                    end = Offset(size.width - 24.dp.toPx(), size.height / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
            }
        }
        Text(
            text = if (isCompleted) completedLabel else promptLabel,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = if (isCompleted) palette.ink else palette.inkSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp)
        )
        Box(
            modifier = Modifier
                .offset { IntOffset((animatedFrac * usablePx).roundToInt(), 0) }
                .size(thumbSizeDp)
                .shadow(3.dp, RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFF3E2B8),
                            accentColor,
                            palette.brassDeep
                        )
                    )
                )
                .border(1.dp, Color(0xFFFAF6F0).copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFFFAF6F0), modifier = Modifier.size(20.dp))
            } else {
                Text(
                    text = "→",
                    color = Color(0xFFFAF6F0),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        }
    }
}

/**
 * Tiny pressed flower badge representing earned gentle moments (never resets to zero).
 */
@Composable
fun PressedFlowerIcon(
    flowerKey: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    val icon = when (flowerKey) {
        "daisy" -> Icons.Rounded.LocalFlorist
        "lavender" -> Icons.Rounded.Spa
        "rose" -> Icons.Rounded.Favorite
        "eucalyptus" -> Icons.Outlined.Eco
        else -> Icons.Rounded.LocalFlorist
    }
    Icon(
        imageVector = icon,
        contentDescription = flowerKey,
        tint = tint,
        modifier = modifier.size(size)
    )
}
