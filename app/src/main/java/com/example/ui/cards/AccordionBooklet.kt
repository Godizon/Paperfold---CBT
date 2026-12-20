package com.example.ui.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.BrassEyelet
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.TwineRibbon
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dusty Slate hardcover exterior for Exercise 2 wrapped with curved cotton TwineRibbon + bow
 * and pressed lavender motif. Tap the bow to untie & unfold the concertina booklet.
 */
@Composable
fun AccordionBookletCover(
    isUntying: Boolean,
    onUntieRequested: () -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    val unfoldAngle = remember { Animatable(0f) }
    LaunchedEffect(isUntying) {
        if (isUntying) {
            sound.playPaperFold()
            if (!reducedMotion) {
                delay(240L)
                unfoldAngle.animateTo(1f, tween(420, easing = PaperMotionSpecs.EnvelopeSlideEase))
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(380.dp)
            .graphicsLayer {
                this.cameraDistance = cameraDistance
                rotationY = if (reducedMotion) 0f else unfoldAngle.value * -22f
                alpha = (1f - unfoldAngle.value * 0.9f).coerceIn(0f, 1f)
            }
            .paperElevationShadow(elevationDp = 8.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(colors.dustySlate)
            .paperFiberGrain()
            .stitchedBorder(color = Color.White.copy(alpha = 0.28f), insetDp = 10.dp, cornerRadiusDp = 12.dp)
            .clickable {
                PaperHaptics.softTick(view, hapticsEnabled)
                onUntieRequested()
            }
            .testTag("ex2_twine_cover"),
        contentAlignment = Alignment.Center
    ) {
        // Subtle zig-zag concertina side shadow edge
        Canvas(modifier = Modifier.fillMaxWidth().height(380.dp)) {
            drawLine(
                color = colors.dustySlateDeep.copy(alpha = 0.5f),
                start = Offset(size.width * 0.33f, 0f),
                end = Offset(size.width * 0.33f, size.height),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
            drawLine(
                color = colors.dustySlateDeep.copy(alpha = 0.5f),
                start = Offset(size.width * 0.67f, 0f),
                end = Offset(size.width * 0.67f, size.height),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
            )
        }

        // Delicate pressed lavender motif
        PressedBotanical(
            kind = BotanicalKind.Lavender,
            size = 92.dp,
            tint = Color(0xFFFAF6F0).copy(alpha = 0.60f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-16).dp, y = 18.dp)
                .rotate(14f)
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RubberInkStamp(
                text = "6-panel concertina",
                inkColor = Color(0xFFFAF6F0),
                rotationDegrees = -1.5f
            )
            Text(
                text = "Unfold the\nThought",
                style = typo.displayTitle.copy(fontSize = 36.sp, lineHeight = 40.sp),
                color = Color(0xFFFAF6F0),
                textAlign = TextAlign.Center
            )
            TwineRibbon(
                isUntied = isUntying,
                twineColor = colors.brassHighlight
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.cardstockPrimary.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, colors.hairline)
            ) {
                Text(
                    text = "Tap the bow to untie",
                    style = typo.bodyUi.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                    color = colors.inkPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/**
 * 6 miniature engraved BrassEyelet dots linked by a thin dashed thread line,
 * filling with antique brass ink as panels are visited/completed.
 */
@Composable
fun AccordionEyeletProgress(
    currentPanel: Int,
    visitedPanels: Set<Int>,
    labels: List<String>,
    onSelectPanel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            // Dashed connecting thread behind eyelets
            Canvas(modifier = Modifier.fillMaxWidth().height(18.dp).padding(horizontal = 24.dp)) {
                drawLine(
                    color = colors.inkMuted.copy(alpha = 0.45f),
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                labels.forEachIndexed { idx, label ->
                    val isActive = idx == currentPanel
                    val isVisited = idx in visitedPanels || idx <= currentPanel
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectPanel(idx) }
                            .testTag("ex2_panel_tab_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BrassEyelet(size = if (isActive) 20.dp else 16.dp)
                            if (isVisited) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isActive) 11.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isActive) colors.brassHighlight else colors.antiqueBrass
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = typo.stampMono.copy(
                                fontSize = 9.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isActive) colors.inkPrimary else colors.inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dynamic layered procedural watercolor wash behind Panels 2 & 6.
 * Expands and deepens smoothly from pale airy mist (1/10) to rich moody indigo/rose-umber (10/10).
 */
@Composable
fun WatercolorIntensityWash(
    intensity: Int,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val norm by animateFloatAsState(
        targetValue = ((intensity - 1).coerceIn(0, 9)) / 9f,
        animationSpec = tween(260),
        label = "watercolor_norm"
    )
    val calmMist = colors.sageLeaf
    val deepMood = if (colors.isDark) Color(0xFF6B5360) else Color(0xFF6B7490)
    val umberWash = if (colors.isDark) Color(0xFF7D534D) else Color(0xFFB3867E)
    val activeTint = lerp(calmMist, deepMood, norm)
    val secondaryTint = lerp(colors.dustySlate, umberWash, norm)
    val washAlpha = 0.08f + norm * 0.28f

    Canvas(modifier = modifier) {
        val r1 = size.maxDimension * (0.34f + norm * 0.24f)
        val r2 = size.maxDimension * (0.28f + norm * 0.22f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(activeTint.copy(alpha = washAlpha), Color.Transparent),
                center = Offset(size.width * 0.25f, size.height * 0.30f),
                radius = r1
            ),
            radius = r1,
            center = Offset(size.width * 0.25f, size.height * 0.30f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondaryTint.copy(alpha = washAlpha * 0.85f), Color.Transparent),
                center = Offset(size.width * 0.78f, size.height * 0.65f),
                radius = r2
            ),
            radius = r2,
            center = Offset(size.width * 0.78f, size.height * 0.65f)
        )
    }
}

/**
 * Twin parallel folded paper strips showing Before -> After watercolor shift with a hand-drawn ink arc.
 */
@Composable
fun IntensityShiftComparisonRibbon(
    initialIntensity: Int,
    newIntensity: Int,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val delta = initialIntensity - newIntensity
    val initNorm = ((initialIntensity - 1).coerceIn(0, 9)) / 9f
    val newNorm = ((newIntensity - 1).coerceIn(0, 9)) / 9f
    val initHue = lerp(colors.sageLeaf, Color(0xFF6B7490), initNorm)
    val newHue = lerp(colors.sageLeaf, Color(0xFF6B7490), newNorm)

    val message = if (delta > 0) {
        "Intensity softened by $delta ${if (delta == 1) "point" else "points"}"
    } else {
        "Thank you for checking in with yourself."
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.cardstockSecondary,
        border = BorderStroke(1.dp, colors.hairline),
        modifier = modifier.fillMaxWidth().paperFiberGrain()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Initial intensity strip
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(initHue.copy(alpha = 0.45f + initNorm * 0.35f))
                            .border(1.dp, initHue.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$initialIntensity / 10", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.inkPrimary)
                    }

                    // New intensity strip
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(newHue.copy(alpha = 0.45f + newNorm * 0.35f))
                            .border(1.dp, newHue.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$newIntensity / 10", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.inkPrimary)
                    }
                }

                // Hand-drawn ink arc connecting Before -> After
                Canvas(modifier = Modifier.fillMaxWidth().height(34.dp).align(Alignment.TopCenter)) {
                    val startX = size.width * 0.25f
                    val endX = size.width * 0.75f
                    val arc = Path().apply {
                        moveTo(startX, size.height - 4.dp.toPx())
                        quadraticTo(size.width * 0.5f, 2.dp.toPx(), endX, size.height - 4.dp.toPx())
                    }
                    drawPath(
                        arc,
                        color = colors.inkSecondary.copy(alpha = 0.75f),
                        style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f)))
                    )
                    // Small arrowhead at right
                    drawLine(colors.inkSecondary, Offset(endX - 6.dp.toPx(), size.height - 8.dp.toPx()), Offset(endX, size.height - 4.dp.toPx()), 1.4.dp.toPx(), StrokeCap.Round)
                }
            }
            Text(
                text = message,
                style = typo.handwrittenAccent.copy(fontSize = 21.sp),
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Compact closing overlay when wrapping the accordion booklet in twine & pressing the date stamp.
 */
@Composable
fun AccordionCloseWrapOverlay(
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val progress = remember { Animatable(0f) }
    val stampScale = remember { Animatable(0f) }
    val dateLabel = remember {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date()).uppercase()
    }

    LaunchedEffect(Unit) {
        launch { progress.animateTo(1f, tween(340, easing = PaperMotionSpecs.EnvelopeSlideEase)) }
        delay(220L)
        stampScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 240f))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(340.dp)
            .graphicsLayer {
                scaleX = 1f - progress.value * 0.08f
                scaleY = 1f - progress.value * 0.08f
                translationY = progress.value * 80f
                alpha = 0.95f
            }
            .paperElevationShadow(8.dp, shape = RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(colors.dustySlate)
            .paperFiberGrain()
            .stitchedBorder(color = Color.White.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TwineRibbon(isUntied = false, twineColor = colors.brassHighlight)
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = stampScale.value
                        scaleY = stampScale.value
                        rotationZ = -6f
                    }
                    .size(86.dp)
                    .clip(CircleShape)
                    .background(colors.cardstockPrimary.copy(alpha = 0.92f))
                    .border(2.dp, colors.waxSlateInk, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SAVED", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.waxSlateInk)
                    Text(dateLabel, style = typo.stampMono.copy(fontSize = 11.sp), color = colors.inkPrimary)
                }
            }
            Text("Tucking into your Memory Box…", style = typo.handwrittenAccent, color = Color(0xFFFAF6F0))
        }
    }
}
