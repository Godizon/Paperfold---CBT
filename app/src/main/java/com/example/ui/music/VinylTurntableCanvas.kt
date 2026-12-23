package com.example.ui.music

import android.graphics.Bitmap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.BrassBrad
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun formatMmSs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

internal fun formatSecondsMmSs(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(clamped / 60, clamped % 60)
}

/**
 * Handcrafted cotton-and-walnut vinyl turntable rendered with Compose Canvas + graphicsLayer.
 * Smooth 33⅓ RPM inertia (eases to a gentle stop when paused), counter-rotating window sheen,
 * textured paper center label (real Bitmap or botanical fallback), and swinging antique brass tonearm.
 */
@Composable
fun VintageVinylTurntable(
    isPlaying: Boolean,
    albumArtBitmap: Bitmap?,
    hapticsEnabled: Boolean,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    frameless: Boolean = false
) {
    val colors = PaperStudio.colors
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current

    // Smooth angular velocity inertia (33⅓ RPM ≈ 200°/sec -> calm 96°/sec for relaxing visual pace)
    var spinAngleDeg by remember { mutableFloatStateOf(0f) }
    var angularVelocityDegPerSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (reducedMotion) {
            angularVelocityDegPerSec = 0f
            return@LaunchedEffect
        }
        val targetVel = if (isPlaying) 92f else 0f
        var lastFrameNanos = 0L
        while (true) {
            val frameNanos = withFrameNanos { it }
            if (lastFrameNanos != 0L) {
                val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                val accel = if (isPlaying) 2.4f else 1.8f
                angularVelocityDegPerSec += (targetVel - angularVelocityDegPerSec) * (accel * dt).coerceAtMost(1f)
                if (!isPlaying && angularVelocityDegPerSec < 0.35f) {
                    angularVelocityDegPerSec = 0f
                    break
                }
                spinAngleDeg = (spinAngleDeg + angularVelocityDegPerSec * dt) % 360f
            }
            lastFrameNanos = frameNanos
        }
    }

    val tonearmRotation by animateFloatAsState(
        targetValue = if (isPlaying) -2f else -28f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 160)
        } else {
            spring(dampingRatio = 0.72f, stiffness = 135f)
        },
        label = "tonearm_rotation"
    )

    val labelBitmap = remember(albumArtBitmap) { albumArtBitmap?.asImageBitmap() }

    val plinthColor = if (colors.isDark) Color(0xFF2D2520) else Color(0xFFE7D9C6)
    val plinthBorder = if (colors.isDark) colors.antiqueBrass.copy(alpha = 0.42f) else colors.brassShadow.copy(alpha = 0.36f)
    val matInnerColor = if (colors.isDark) Color(0xFF392F29) else colors.cardstockPrimary
    val vinylBase = if (colors.isDark) Color(0xFF1A1614) else Color(0xFF26201D)
    val vinylGrooveLight = Color(0xFF4C433D)
    val vinylGrooveDark = Color(0xFF120F0D)

    Surface(
        shape = if (frameless) RoundedCornerShape(0.dp) else RoundedCornerShape(24.dp),
        color = if (frameless) Color.Transparent else plinthColor,
        border = if (frameless) null else BorderStroke(1.25.dp, plinthBorder),
        modifier = modifier
            .widthIn(max = 330.dp)
            .fillMaxWidth()
            .aspectRatio(1.06f)
            .then(
                if (frameless) Modifier
                else Modifier
                    .paperElevationShadow(10.dp, shape = RoundedCornerShape(24.dp))
                    .paperFiberGrain()
                    .stitchedBorder(insetDp = 9.dp, cornerRadiusDp = 17.dp)
            )
            .testTag("vinyl_turntable_plinth")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val discSize = minOf(maxWidth, maxHeight) * 0.98f
            val labelSize = discSize * 0.37f

            // The reference uses one continuous cream platter; the outer console owns its frame.
            if (!frameless) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    matInnerColor,
                                    if (colors.isDark) Color(0xFF2F2621) else colors.cardstockSecondary
                                )
                            )
                        )
                        .border(0.75.dp, colors.hairline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                )
                BrassBrad(size = 10.dp, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                BrassBrad(size = 10.dp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp))
                BrassBrad(size = 10.dp, modifier = Modifier.align(Alignment.BottomStart).padding(6.dp))
                BrassBrad(size = 10.dp, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp))
            }

            // Spinning Vinyl Disc + Paper Label
            Box(
                modifier = Modifier
                    .size(discSize)
                    .align(Alignment.CenterStart)
                    .offset(x = 1.dp)
                    .clip(CircleShape)
                    .clickable(
                        onClickLabel = if (isPlaying) "Pause record" else "Play record"
                    ) {
                        PaperHaptics.claspClick(view, hapticsEnabled)
                        onTogglePlay()
                    }
                    .semantics { contentDescription = "Vinyl turntable record" }
                    .testTag("vinyl_record_disc"),
                contentAlignment = Alignment.Center
            ) {
                // Grooved record body (rotates via graphicsLayer for zero per-frame allocations)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = spinAngleDeg }
                        .drawWithCache {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f
                            onDrawBehind {
                                // Drop shadow cushion
                                drawCircle(
                                    color = Color.Black.copy(alpha = 0.28f),
                                    radius = radius,
                                    center = center
                                )
                                // Matte charcoal-sepia vinyl surface
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(Color(0xFF2E2724), vinylBase, Color(0xFF14110F)),
                                        center = center,
                                        radius = radius
                                    ),
                                    radius = radius * 0.985f,
                                    center = center
                                )
                                // Concentric fine groove rings
                                var r = radius * 0.42f
                                var idx = 0
                                while (r < radius * 0.955f) {
                                    val c = if (idx % 3 == 0) vinylGrooveLight.copy(alpha = 0.22f) else vinylGrooveDark.copy(alpha = 0.36f)
                                    drawCircle(
                                        color = c,
                                        radius = r,
                                        center = center,
                                        style = Stroke(width = if (idx % 7 == 0) 1.4f else 0.75f)
                                    )
                                    r += radius * 0.026f
                                    idx++
                                }
                                // The reflection is part of the vinyl surface itself, so it turns
                                // with the grooves and label as one physical record.
                                val sheenBrush = Brush.sweepGradient(
                                    0.00f to Color.Transparent,
                                    0.08f to Color(0xFFF6EBD8).copy(alpha = if (colors.isDark) 0.075f else 0.11f),
                                    0.18f to Color.Transparent,
                                    0.50f to Color.Transparent,
                                    0.58f to Color(0xFFF6EBD8).copy(alpha = if (colors.isDark) 0.045f else 0.07f),
                                    0.68f to Color.Transparent,
                                    1.00f to Color.Transparent,
                                    center = center
                                )
                                drawCircle(brush = sheenBrush, radius = radius * 0.96f, center = center)
                                // Subtle warm outer rim bevel
                                drawCircle(
                                    color = colors.antiqueBrass.copy(alpha = 0.16f),
                                    radius = radius * 0.98f,
                                    center = center,
                                    style = Stroke(width = 1.1f)
                                )
                            }
                        }
                ) {}

                // Rotating Center Cotton-Paper Record Label
                Box(
                    modifier = Modifier
                        .size(labelSize)
                        .graphicsLayer { rotationZ = spinAngleDeg }
                        .clip(CircleShape)
                        .background(
                            if (labelBitmap != null) {
                                colors.cardstockPrimary
                            } else {
                                colors.dustyRose.copy(alpha = if (colors.isDark) 0.48f else 0.55f)
                            }
                        )
                        .border(1.5.dp, colors.antiqueBrass.copy(alpha = 0.85f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (labelBitmap != null) {
                        Image(
                            bitmap = labelBitmap,
                            contentDescription = "Album cover label",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            colors.cardstockPrimary.copy(alpha = 0.88f),
                                            colors.dustyRose.copy(alpha = if (colors.isDark) 0.35f else 0.42f),
                                            colors.sageLeaf.copy(alpha = if (colors.isDark) 0.30f else 0.36f)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            PressedBotanical(
                                kind = BotanicalKind.WildRosePetal,
                                tint = if (colors.isDark) colors.brassHighlight else colors.waxOxbloodRose,
                                modifier = Modifier.size(labelSize * 0.62f)
                            )
                        }
                    }
                    // Tiny inner paper ring + brass spindle hole
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(colors.antiqueBrass)
                            .border(1.dp, colors.brassShadow, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (colors.isDark) Color(0xFF171310) else Color(0xFF3E342C))
                        )
                    }
                }
            }

            // Swinging Antique Brass Tonearm (pivots from top-right gimbal mount)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .zIndex(2f)
                    .padding(top = 12.dp, end = 0.dp)
                    .offset(x = 0.dp)
                    .size(width = 128.dp, height = discSize * 0.82f)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        // Keep the hit target on the same transformed plane as the visible
                        // arm. A parent-sized click target stays behind when the arm swings
                        // outward in its lifted/paused position.
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(pivotFractionX = 0.78f, pivotFractionY = 0.14f)
                            rotationZ = tonearmRotation
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClickLabel = if (isPlaying) "Lift tonearm and pause" else "Drop tonearm and play"
                        ) {
                            PaperHaptics.claspClick(view, hapticsEnabled)
                            onTogglePlay()
                        }
                        .semantics { contentDescription = "Turntable tonearm" }
                        .testTag("vinyl_tonearm")
                ) {
                    val pivot = Offset(size.width * 0.78f, size.height * 0.14f)
                    val elbow = Offset(size.width * 0.53f, size.height * 0.72f)
                    // The wider arm canvas lets the cartridge reach inward over the record.
                    // Keep the gimbal at the same screen position while moving the stylus
                    // approximately 28dp toward the platter from its previous off-disc position.
                    val head = Offset(size.width * 0.42f, size.height * 0.82f)

                    // Subtle shadow beneath arm
                    drawLine(
                        color = colors.shadowUmber.copy(alpha = 0.25f),
                        start = pivot + Offset(3f, 5f),
                        end = elbow + Offset(3f, 5f),
                        strokeWidth = 7f,
                        cap = StrokeCap.Round
                    )
                    // Counterweight rear barrel
                    drawRoundRect(
                        color = colors.brassShadow,
                        topLeft = Offset(pivot.x - 12f, pivot.y - 26f),
                        size = Size(24f, 18f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Main antique brass arm tube
                    val brassBrush = Brush.linearGradient(
                        colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                        start = pivot,
                        end = head
                    )
                    drawLine(
                        brush = brassBrush,
                        start = pivot,
                        end = elbow,
                        strokeWidth = 6.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = brassBrush,
                        start = elbow,
                        end = head,
                        strokeWidth = 5.5f,
                        cap = StrokeCap.Round
                    )
                    // Headshell cartridge
                    rotate(degrees = 26f, pivot = head) {
                        drawRoundRect(
                            color = colors.inkPrimary,
                            topLeft = Offset(head.x - 10f, head.y - 12f),
                            size = Size(20f, 28f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = colors.antiqueBrass,
                            topLeft = Offset(head.x - 6f, head.y - 6f),
                            size = Size(12f, 6f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                    // Circular gimbal pivot mount
                    drawCircle(
                        color = colors.shadowUmber.copy(alpha = 0.32f),
                        radius = 22f,
                        center = pivot + Offset(1f, 3f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                            center = pivot - Offset(5f, 5f),
                            radius = 22f
                        ),
                        radius = 20f,
                        center = pivot
                    )
                    drawCircle(
                        color = colors.brassShadow,
                        radius = 8f,
                        center = pivot
                    )
                }
            }
        }
    }
}

/**
 * Miniature engraved antique brass pocket-watch matching Card 02 ("Sit on the balcony") styling.
 */
@Composable
fun PocketWatchSleepIcon(
    active: Boolean,
    size: Dp = 26.dp,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h * 0.56f)
        val r = minOf(w, h) * 0.36f

        // Top winding crown & bow
        drawRoundRect(
            color = colors.antiqueBrass,
            topLeft = Offset(center.x - r * 0.24f, center.y - r * 1.38f),
            size = Size(r * 0.48f, r * 0.32f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawCircle(
            color = colors.brassShadow,
            radius = r * 0.28f,
            center = Offset(center.x, center.y - r * 1.46f),
            style = Stroke(width = 1.6f)
        )
        // Outer brass bezel
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                center = center - Offset(r * 0.25f, r * 0.25f),
                radius = r * 1.25f
            ),
            radius = r * 1.06f,
            center = center
        )
        // Ivory watch face
        drawCircle(
            color = if (active) colors.brassHighlight.copy(alpha = 0.9f) else colors.cardstockPrimary,
            radius = r * 0.84f,
            center = center
        )
        // 12 radial ticks
        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * PI / 180.0
            val inner = if (i % 3 == 0) r * 0.56f else r * 0.66f
            val outer = r * 0.78f
            drawLine(
                color = colors.inkSecondary.copy(alpha = if (i % 3 == 0) 0.9f else 0.45f),
                start = Offset(center.x + (cos(angle) * inner).toFloat(), center.y + (sin(angle) * inner).toFloat()),
                end = Offset(center.x + (cos(angle) * outer).toFloat(), center.y + (sin(angle) * outer).toFloat()),
                strokeWidth = if (i % 3 == 0) 1.5f else 0.9f,
                cap = StrokeCap.Round
            )
        }
        // Watch hands
        drawLine(
            color = colors.inkPrimary,
            start = center,
            end = Offset(center.x, center.y - r * 0.48f),
            strokeWidth = 1.7f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = if (active) colors.waxOxbloodRose else colors.brassShadow,
            start = center,
            end = Offset(center.x + r * 0.34f, center.y + r * 0.14f),
            strokeWidth = 1.5f,
            cap = StrokeCap.Round
        )
        drawCircle(color = colors.brassShadow, radius = 1.8f, center = center)
    }
}

/**
 * Woven silk ribbon seek bar matching Paperfold's SilkRibbonSlider with mm:ss monospace stamps
 * and sliding faceted brass bead + softTick() haptics while scrubbing.
 */
@Composable
fun MusicSeekRibbonSlider(
    positionMs: Long,
    durationMs: Long,
    hapticsEnabled: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    ribbonColor: Color = PaperStudio.colors.antiqueBrass,
    showTimestamps: Boolean = true,
    enabled: Boolean = true
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current

    var trackWidthPx by remember { mutableIntStateOf(1) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    var previewMs by remember { mutableLongStateOf(0L) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val liveFraction = if (durationMs > 0L) (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f) else 0f
    val displayFraction = if (isDragging) dragFraction else liveFraction
    val displayedMs = if (isDragging) previewMs else positionMs

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(enabled, durationMs) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onSeekTo((frac * safeDuration).toLong())
                    }
                }
                .pointerInput(enabled, durationMs) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                            dragFraction = frac
                            previewMs = (frac * safeDuration).toLong()
                            lastHapticBucket = (frac * 20f).roundToInt()
                        },
                        onDragEnd = {
                            onSeekTo(previewMs)
                            isDragging = false
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                            dragFraction = frac
                            previewMs = (frac * safeDuration).toLong()
                            val bucket = (frac * 20f).roundToInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                PaperHaptics.softTick(view, hapticsEnabled)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
                val midY = size.height / 2f
                val padX = 10.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val beadX = padX + usableW * displayFraction

                // Unfilled woven silk track
                drawLine(
                    color = colors.hairline.copy(alpha = 0.85f),
                    start = Offset(padX, midY),
                    end = Offset(size.width - padX, midY),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Active filled ribbon
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(ribbonColor.copy(alpha = 0.72f), ribbonColor)
                    ),
                    start = Offset(padX, midY),
                    end = Offset(beadX, midY),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Faceted brass bead with shadow
                drawCircle(
                    color = colors.shadowUmber.copy(alpha = 0.30f),
                    radius = 9.dp.toPx(),
                    center = Offset(beadX, midY + 1.5.dp.toPx())
                )
                val beadR = 8.dp.toPx()
                val diamond = Path().apply {
                    moveTo(beadX, midY - beadR)
                    lineTo(beadX + beadR * 0.92f, midY)
                    lineTo(beadX, midY + beadR)
                    lineTo(beadX - beadR * 0.92f, midY)
                    close()
                }
                drawPath(
                    path = diamond,
                    brush = Brush.linearGradient(
                        colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                        start = Offset(beadX - beadR, midY - beadR),
                        end = Offset(beadX + beadR, midY + beadR)
                    )
                )
                drawPath(
                    path = diamond,
                    color = colors.brassShadow,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        if (showTimestamps) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMmSs(displayedMs),
                    style = typo.stampMono.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                    color = colors.inkMuted
                )
                Text(
                    text = formatMmSs(durationMs),
                    style = typo.stampMono.copy(fontSize = 10.sp, letterSpacing = 0.8.sp),
                    color = colors.inkMuted
                )
            }
        }
    }
}

@Composable
internal fun VinylDisc(
    isPlaying: Boolean,
    albumArtBitmap: Bitmap?,
    size: Dp,
    modifier: Modifier = Modifier
) {
    VintageVinylTurntable(
        isPlaying = isPlaying,
        albumArtBitmap = albumArtBitmap,
        hapticsEnabled = false,
        onTogglePlay = {},
        modifier = modifier.size(size),
        frameless = true
    )
}
