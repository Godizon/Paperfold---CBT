package com.example.ui.cards

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.testTag
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-layered die-cut origami lotus / pleated paper fan mounted on a center crease.
 * 9 overlapping translucent ivory, blush, and muted rose cardstock petals lift upward
 * strictly coupled to [openProgress] and expand/fold in sync with [breathLevel] (0f..1f).
 *
 * Under Reduced Motion, degrades peacefully to calm 2D concentric watercolor fades.
 */
@Composable
fun OrigamiLotus3D(
    openProgress: Float,
    breathLevel: Float,
    isHolding: Boolean,
    rippleProgress: Float,
    holdPollenProgress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 228.dp
) {
    val colors = PaperStudio.colors
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    val outerPetalColor = lerp(colors.dustyRose, colors.dustyRoseDeep, if (colors.isDark) 0.35f else 0.28f)
    val midPetalColor = lerp(colors.cardstockPrimary, colors.dustyRose, if (colors.isDark) 0.42f else 0.48f)
    val innerPetalColor = lerp(colors.cardstockPrimary, colors.dustyRose, if (colors.isDark) 0.16f else 0.18f)
    val creaseHighlight = Color(0xFFFAF6F0).copy(alpha = if (colors.isDark) 0.38f else 0.72f)

    val safeOpen = openProgress.coerceIn(0f, 1f)
    val safeBreath = breathLevel.coerceIn(0f, 1f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (reducedMotion) {
            // Reduced Motion fallback: calm 2D concentric watercolor fades
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val maxR = this.size.minDimension * 0.46f
                val outerAlpha = (0.14f + safeBreath * 0.18f) * safeOpen
                val midAlpha = (0.20f + safeBreath * 0.22f) * safeOpen
                val innerAlpha = (0.30f + safeBreath * 0.20f) * safeOpen

                drawCircle(color = outerPetalColor.copy(alpha = outerAlpha), radius = maxR * (0.82f + safeBreath * 0.16f), center = c)
                drawCircle(color = midPetalColor.copy(alpha = midAlpha), radius = maxR * (0.62f + safeBreath * 0.12f), center = c)
                drawCircle(color = innerPetalColor.copy(alpha = innerAlpha), radius = maxR * (0.40f + safeBreath * 0.10f), center = c)
                drawCircle(color = colors.antiqueBrass.copy(alpha = 0.65f * safeOpen), radius = maxR * 0.11f, center = c)
            }
        } else {
            // Concentric watercolor ripple rings fading outward on exhale
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(this.size.width / 2f, this.size.height * 0.56f)
                val baseR = this.size.minDimension * 0.24f
                if (rippleProgress > 0.01f && rippleProgress < 0.99f) {
                    val r1 = baseR + rippleProgress * this.size.minDimension * 0.30f
                    val r2 = baseR + ((rippleProgress - 0.18f).coerceAtLeast(0f)) * this.size.minDimension * 0.30f
                    drawCircle(
                        color = colors.dustyRose.copy(alpha = (1f - rippleProgress) * 0.34f * safeOpen),
                        radius = r1,
                        center = c,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    if (rippleProgress > 0.18f) {
                        drawCircle(
                            color = colors.dustyRose.copy(alpha = (1f - rippleProgress) * 0.22f * safeOpen),
                            radius = r2,
                            center = c,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }
            }

            // Ground shadow beneath the 3D pleated fan anchored on center crease
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val spreadW = w * (0.36f + safeOpen * 0.26f + safeBreath * 0.12f)
                val spreadH = h * (0.10f + safeBreath * 0.05f)
                drawOval(
                    color = colors.shadowUmber.copy(alpha = (0.11f + safeBreath * 0.07f) * safeOpen),
                    topLeft = Offset((w - spreadW) / 2f, h * 0.67f - spreadH / 2f),
                    size = Size(spreadW, spreadH)
                )
            }

            // 9-Petal Layered Center-Fold 3D Origami Lotus
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(0.5f, 0.72f)
                        rotationX = (1f - safeOpen) * 78f + (1f - safeBreath) * 14f
                        scaleX = 0.72f + safeOpen * 0.24f + safeBreath * 0.10f
                        scaleY = 0.66f + safeOpen * 0.28f + safeBreath * 0.12f
                    }
            ) {
                val w = this.size.width
                val h = this.size.height
                val pivot = Offset(w * 0.5f, h * 0.72f)

                fun drawOrigamiPetal(
                    angleDeg: Float,
                    lengthFrac: Float,
                    widthFrac: Float,
                    fill: Color,
                    alpha: Float
                ) {
                    val len = h * lengthFrac
                    val halfW = w * widthFrac
                    rotate(degrees = angleDeg, pivot = pivot) {
                        val path = Path().apply {
                            moveTo(pivot.x, pivot.y)
                            cubicTo(
                                pivot.x - halfW, pivot.y - len * 0.34f,
                                pivot.x - halfW * 0.72f, pivot.y - len * 0.80f,
                                pivot.x, pivot.y - len
                            )
                            cubicTo(
                                pivot.x + halfW * 0.72f, pivot.y - len * 0.80f,
                                pivot.x + halfW, pivot.y - len * 0.34f,
                                pivot.x, pivot.y
                            )
                            close()
                        }
                        // Soft translucent fill with subtle vertical shading
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    fill.copy(alpha = alpha),
                                    lerp(fill, colors.shadowUmber, 0.14f).copy(alpha = alpha)
                                ),
                                startY = pivot.y - len,
                                endY = pivot.y
                            )
                        )
                        // Outer crisp deckle ink stroke
                        drawPath(
                            path = path,
                            color = colors.dustyRoseDeep.copy(alpha = 0.24f * alpha),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        // Origami center fold crease highlight
                        drawLine(
                            color = creaseHighlight.copy(alpha = creaseHighlight.alpha * alpha),
                            start = Offset(pivot.x, pivot.y - 4.dp.toPx()),
                            end = Offset(pivot.x, pivot.y - len * 0.88f),
                            strokeWidth = 1.1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Staggered outward blossom coupling: inner unfolds slightly ahead of outer
                val innerOpen = (safeOpen * 1.25f).coerceIn(0f, 1f)
                val midOpen = ((safeOpen - 0.12f) * 1.22f).coerceIn(0f, 1f)
                val outerOpen = ((safeOpen - 0.24f) * 1.32f).coerceIn(0f, 1f)

                val breathFan = safeBreath * 12f

                // Outer layer (3 wide muted rose petals)
                val outerAngles = listOf(-56f, 0f, 56f)
                outerAngles.forEachIndexed { idx, base ->
                    val sign = if (base < 0) -1f else if (base > 0) 1f else 0f
                    val ang = (base + sign * breathFan) * outerOpen
                    drawOrigamiPetal(ang, lengthFrac = 0.56f, widthFrac = 0.175f, fill = outerPetalColor, alpha = 0.72f + idx % 2 * 0.08f)
                }

                // Mid layer (3 blush petals)
                val midAngles = listOf(-32f, 0f, 32f)
                midAngles.forEach { base ->
                    val sign = if (base < 0) -1f else if (base > 0) 1f else 0f
                    val ang = (base + sign * breathFan * 0.75f) * midOpen
                    drawOrigamiPetal(ang, lengthFrac = 0.49f, widthFrac = 0.155f, fill = midPetalColor, alpha = 0.85f)
                }

                // Inner layer (3 translucent ivory petals closest to center)
                val innerAngles = listOf(-16f, 0f, 16f)
                innerAngles.forEach { base ->
                    val sign = if (base < 0) -1f else if (base > 0) 1f else 0f
                    val ang = (base + sign * breathFan * 0.50f) * innerOpen
                    drawOrigamiPetal(ang, lengthFrac = 0.41f, widthFrac = 0.135f, fill = innerPetalColor, alpha = 0.94f)
                }

                // Horizontal fold crease guide beneath lotus base
                drawLine(
                    color = colors.hairline.copy(alpha = 0.75f),
                    start = Offset(w * 0.16f, pivot.y + 1.dp.toPx()),
                    end = Offset(w * 0.84f, pivot.y + 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Antique brass lotus heart
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow),
                        center = Offset(pivot.x - 2f, pivot.y - 10.dp.toPx()),
                        radius = 12.dp.toPx()
                    ),
                    radius = 7.dp.toPx(),
                    center = Offset(pivot.x, pivot.y - 8.dp.toPx())
                )

                // Glowing antique-gold pollen speck drifting gently upward during Hold
                if (isHolding || holdPollenProgress > 0.02f) {
                    val speckY = pivot.y - 18.dp.toPx() - holdPollenProgress * 34.dp.toPx()
                    val speckX = pivot.x + sin(holdPollenProgress * PI * 2.0).toFloat() * 7.dp.toPx()
                    val speckAlpha = (1f - kotlin.math.abs(holdPollenProgress - 0.4f) / 0.6f).coerceIn(0f, 0.92f)
                    drawCircle(
                        color = colors.brassHighlight.copy(alpha = speckAlpha * 0.45f),
                        radius = 8.dp.toPx(),
                        center = Offset(speckX, speckY)
                    )
                    drawCircle(
                        color = colors.antiqueBrass.copy(alpha = speckAlpha),
                        radius = 3.2.dp.toPx(),
                        center = Offset(speckX, speckY)
                    )
                }
            }
        }
    }
}

private val TriangleEnvelopeFlapShape = GenericShape { size, _ ->
    moveTo(0f, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width / 2f, size.height)
    close()
}

/**
 * Miniature kraft "Hold for Later" envelope with a movable antique brass clasp.
 * Sealing folds the note slip behind the pocket lip, hinges the flap shut (-175° → 0°),
 * and rotates the brass clasp downward to lock.
 */
@Composable
fun BrassClaspVaultEnvelope(
    isSealed: Boolean,
    notePreview: String,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    val flapAngle by animateFloatAsState(
        targetValue = if (isSealed) 0f else -152f,
        animationSpec = if (reducedMotion) tween(140) else spring(dampingRatio = 0.70f, stiffness = 170f),
        label = "vault_flap"
    )
    val noteDrop by animateFloatAsState(
        targetValue = if (isSealed) 1f else 0f,
        animationSpec = if (reducedMotion) tween(140) else spring(dampingRatio = 0.78f, stiffness = 190f),
        label = "vault_note_drop"
    )
    val claspRot by animateFloatAsState(
        targetValue = if (isSealed) 0f else -78f,
        animationSpec = if (reducedMotion) tween(120) else spring(dampingRatio = 0.56f, stiffness = 260f),
        label = "vault_clasp"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Folded inner note slip sliding cleanly behind the envelope lip
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = colors.cardstockPrimary,
            border = BorderStroke(1.dp, colors.hairline),
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .height(64.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    this.cameraDistance = cameraDistance
                    translationY = (8f + noteDrop * 42f).dp.toPx()
                    scaleX = 1f - noteDrop * 0.14f
                    scaleY = 1f - noteDrop * 0.18f
                    rotationX = if (reducedMotion) 0f else noteDrop * 22f
                    alpha = (1f - noteDrop * 0.55f).coerceIn(0f, 1f)
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (notePreview.isBlank()) "An impulse parked gently for tomorrow…" else notePreview,
                    style = typo.bodyWarm.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkSecondary,
                    maxLines = 2,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Kraft envelope body
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(102.dp)
                .paperElevationShadow(elevationDp = 4.dp, shape = RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cardstockKraft)
                .paperFiberGrain(seed = 812)
                .stitchedBorder(
                    color = colors.brassShadow.copy(alpha = 0.42f),
                    insetDp = 6.dp,
                    cornerRadiusDp = 8.dp,
                    strokeWidthDp = 1.1.dp
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = if (isSealed) "HOLDING FOR CALMER EYES" else "HOLD FOR LATER",
                style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.2.sp),
                color = colors.inkSecondary,
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }

        // Hinged top triangular flap
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(58.dp)
                .align(Alignment.BottomCenter)
                .offset(y = (-44).dp)
                .graphicsLayer {
                    this.cameraDistance = cameraDistance
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    rotationX = flapAngle
                }
                .clip(TriangleEnvelopeFlapShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            lerp(colors.cardstockKraft, colors.cardstockPrimary, 0.12f),
                            lerp(colors.cardstockKraft, colors.shadowUmber, 0.10f)
                        )
                    )
                )
        )

        // Movable antique brass clasp
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = (-34).dp)
                .size(28.dp)
                .graphicsLayer {
                    rotationZ = claspRot
                }
                .paperElevationShadow(elevationDp = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)
                    )
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.brassShadow.copy(alpha = 0.8f))
            )
        }
    }
}

/**
 * Persistent "Useful Sentence" Pull-Out Slip docked serenely at the bottom during Steps 1–4.
 * Supports Copy (morphs briefly into checkmark "Copied") and Show Card (full-screen silent mode).
 */
@Composable
fun UsefulSentencePullOutSlip(
    activePhrase: String,
    phraseIndex: Int,
    phraseCount: Int,
    justCopied: Boolean,
    onSwapPhrase: () -> Unit,
    onCopy: () -> Unit,
    onShowFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .paperElevationShadow(elevationDp = 8.dp, shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardstockPrimary,
        border = BorderStroke(1.dp, colors.dustyRose.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .paperFiberGrain(seed = 602)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RubberInkStamp(
                    text = "Useful sentence slip",
                    inkColor = colors.dustyRoseDeep,
                    rotationDegrees = 0f
                )
                if (phraseCount > 1) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onSwapPhrase)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Swap (${phraseIndex + 1}/$phraseCount)",
                            style = typo.stampMono.copy(fontSize = 9.sp),
                            color = colors.antiqueBrass
                        )
                    }
                }
            }
            Text(
                text = "“$activePhrase”",
                style = typo.bodyWarm.copy(fontStyle = FontStyle.Italic, fontSize = 14.sp, lineHeight = 19.sp),
                color = colors.inkPrimary,
                maxLines = 2
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onCopy,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (justCopied) colors.sageLeafDeep else colors.hairline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ex4_copy_phrase_button")
                ) {
                    AnimatedContent(
                        targetState = justCopied,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "copy_state"
                    ) { copied ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = if (copied) colors.sageLeafDeep else colors.inkPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (copied) "Copied" else "Copy",
                                color = if (copied) colors.sageLeafDeep else colors.inkPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                Button(
                    onClick = onShowFullScreen,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.dustyRoseDeep,
                        contentColor = Color(0xFFFAF6F0)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("ex4_fullscreen_phrase_button")
                ) {
                    Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Show Card", fontSize = 13.sp)
                }
            }
        }
    }
}

/**
 * Full-Screen Silent Communication Mode:
 * High-contrast cream/lamplight cardstock framed by delicate pressed rose petals
 * so she can simply tilt or hand over her phone without having to speak.
 * Tap anywhere to fold gently back down.
 */
@Composable
fun FullScreenSilentNoteDialog(
    phrase: String,
    onDismiss: () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val reducedMotion = LocalReducedMotion.current
    val scale = remember { Animatable(if (reducedMotion) 1f else 0.92f) }
    val alpha = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            alpha.animateTo(1f, tween(220))
            scale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 200f))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.deskBackdrop)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        this.alpha = alpha.value
                    }
                    .paperElevationShadow(elevationDp = 12.dp, shape = RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.cardstockPrimary)
                    .paperFiberGrain(seed = 707)
                    .border(1.4.dp, colors.dustyRose.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                    .stitchedBorder(
                        color = colors.dustyRose.copy(alpha = 0.35f),
                        insetDp = 12.dp,
                        cornerRadiusDp = 16.dp,
                        strokeWidthDp = 1.dp
                    )
            ) {
                // Delicate corner pressed rose petals
                PressedBotanical(
                    kind = BotanicalKind.WildRosePetal,
                    size = 42.dp,
                    tint = colors.dustyRose,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .alpha(0.75f)
                        .graphicsLayer { rotationZ = -28f }
                )
                PressedBotanical(
                    kind = BotanicalKind.WildRosePetal,
                    size = 42.dp,
                    tint = colors.dustyRose,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(14.dp)
                        .alpha(0.75f)
                        .graphicsLayer { rotationZ = 152f }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 52.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Text(
                        text = phrase,
                        style = typo.displayTitle.copy(
                            fontSize = 32.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    RubberInkStamp(
                        text = "Tap anywhere to fold back",
                        inkColor = colors.inkMuted,
                        rotationDegrees = 0f
                    )
                }
            }
        }
    }
}

/**
 * Single gentle pressed rose petal drifting downward when Exercise 4 folds shut calmly.
 */
@Composable
fun SingleDriftingPetalOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val reducedMotion = LocalReducedMotion.current
    if (!visible || reducedMotion) return

    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        progress.animateTo(1f, tween(580, easing = FastOutSlowInEasing))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val x = size.width * 0.52f + sin(p * PI * 1.8).toFloat() * 32.dp.toPx()
        val y = size.height * 0.24f + p * size.height * 0.45f
        val alpha = (1f - p * 0.85f).coerceIn(0f, 0.82f)
        rotate(degrees = p * 85f - 20f, pivot = Offset(x, y)) {
            drawOval(
                color = colors.dustyRose.copy(alpha = alpha),
                topLeft = Offset(x - 14.dp.toPx(), y - 8.dp.toPx()),
                size = Size(28.dp.toPx(), 16.dp.toPx())
            )
        }
    }
}
