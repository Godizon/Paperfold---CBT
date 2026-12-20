package com.example.ui.cards

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ui.craft.BrassBrad
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.TornSlipShape
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/**
 * Brass-slot paper shredder animation (680ms):
 * Clips an envelope card beneath an engraved horizontal antique brass shredder slot
 * and splits it into 9 wavy vertical paper strips that curl slightly, sway horizontally,
 * stagger downward, and fade cleanly away while pulsing gentle fading paperTear() haptics.
 *
 * Under Reduced Motion, degrades cleanly into a calm 260ms fade-out.
 */
@Composable
fun BrassShredderStripEffect(
    envelopeAccent: Color,
    title: String,
    hapticsEnabled: Boolean,
    onShredComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            PaperHaptics.softTick(view, hapticsEnabled)
            sound.playSoftTick()
            progress.animateTo(1f, tween(260))
            onShredComplete()
        } else {
            sound.playPaperTear()
            // Gentle fading paper-tear haptic rhythm paired with the shred pass
            val hapticJob = launch {
                repeat(4) { i ->
                    PaperHaptics.paperTear(view, hapticsEnabled)
                    delay(120L + i * 28L)
                }
            }
            progress.animateTo(1f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
            hapticJob.cancel()
            onShredComplete()
        }
    }

    val p = progress.value
    val stripCount = 9

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (reducedMotion) 78.dp else 132.dp)
            .clip(RoundedCornerShape(14.dp))
    ) {
        if (reducedMotion) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardstockPrimary,
                border = BorderStroke(1.dp, envelopeAccent.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .graphicsLayer { alpha = (1f - p).coerceIn(0f, 1f) }
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = title,
                        style = typo.bodyWarm,
                        color = colors.inkPrimary,
                        maxLines = 1
                    )
                }
            }
        } else {
            // 9 wavy vertical paper strips translating downward beneath the brass slot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, start = 10.dp, end = 10.dp)
                    .height(106.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    repeat(stripCount) { idx ->
                        val stagger = (idx % 4) * 0.08f + (idx / 8f) * 0.04f
                        val localP = ((p - stagger) / (1f - stagger)).coerceIn(0f, 1f)
                        val stripBg = if (idx % 2 == 0) {
                            lerp(colors.cardstockPrimary, envelopeAccent, 0.14f)
                        } else {
                            lerp(colors.cardstockSecondary, envelopeAccent, 0.10f)
                        }
                        val swayX = sin(localP * 6.0 + idx * 1.1).toFloat() * (4f + idx % 3 * 1.5f)
                        val curlX = if (idx % 2 == 0) localP * 24f else -localP * 18f

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp)
                                .graphicsLayer {
                                    this.cameraDistance = cameraDistance
                                    translationY = localP * 64.dp.toPx()
                                    translationX = swayX.dp.toPx()
                                    rotationX = curlX
                                    rotationZ = if (idx % 2 == 0) localP * 6f else -localP * 5f
                                    alpha = (1f - localP * 1.08f).coerceIn(0f, 1f)
                                }
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                val wave = Path().apply {
                                    moveTo(0f, 0f)
                                    lineTo(w, 0f)
                                    quadraticTo(w - 2.dp.toPx(), h * 0.45f, w, h * 0.88f)
                                    lineTo(w * 0.5f, h)
                                    lineTo(0f, h * 0.90f)
                                    quadraticTo(2.dp.toPx(), h * 0.45f, 0f, 0f)
                                    close()
                                }
                                drawPath(wave, color = stripBg)
                                drawPath(wave, color = colors.hairline.copy(alpha = 0.55f), style = Stroke(0.7.dp.toPx()))
                                // Tiny ink rule hint on strip
                                if (idx in 1..7) {
                                    drawLine(
                                        color = envelopeAccent.copy(alpha = 0.35f),
                                        start = Offset(w * 0.2f, h * 0.32f),
                                        end = Offset(w * 0.8f, h * 0.32f),
                                        strokeWidth = 1.2.dp.toPx()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Engraved horizontal antique brass shredder slot bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .paperElevationShadow(elevationDp = 4.dp, shape = RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)
                        )
                    )
                    .border(0.8.dp, colors.brassShadow.copy(alpha = 0.8f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Dark feed slit
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.shadowUmber.copy(alpha = 0.88f))
                )
                // Side brass rivets
                BrassBrad(
                    size = 9.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                )
                BrassBrad(
                    size = 9.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                )
            }
        }
    }
}

/**
 * Pinned torn-slip confirmation dialog for permanently letting go of a saved keepsake entry.
 */
@Composable
fun TornSlipShredDialog(
    onConfirmShred: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val slipShape = remember { TornSlipShape(seed = 73, tearAmplitudeDp = 5.dp, stepDp = 9.dp) }

    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .paperElevationShadow(elevationDp = 10.dp, shape = slipShape)
                    .clip(slipShape)
                    .background(colors.cardstockPrimary)
                    .paperFiberGrain(seed = 733)
                    .border(1.dp, colors.dustyRose.copy(alpha = 0.45f), slipShape)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RubberInkStamp(
                        text = "Brass Shredder",
                        inkColor = colors.dustyRoseDeep,
                        rotationDegrees = -1.5f
                    )
                    Text(
                        text = "Let this note go forever?",
                        style = typo.cardCover,
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "This permanently removes it from your phone. If you simply wanted to vent and release it, shredding clears it cleanly.",
                        style = typo.bodyWarm.copy(fontSize = 14.sp, lineHeight = 20.sp),
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Keep it", color = colors.inkSecondary)
                        }
                        Button(
                            onClick = onConfirmShred,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.dustyRoseDeep,
                                contentColor = Color(0xFFFAF6F0)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("confirm_shred_button")
                        ) {
                            Text("Let it go")
                        }
                    }
                }
            }

            WashiTapeStrip(
                color = colors.dustyRose,
                rotationDegrees = -4f,
                width = 56.dp,
                height = 14.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * Miniature ivory & brass toggle slider replacing default Material switches.
 * Honors 48.dp minimum touch target and fires gentle softTick() haptic on toggle.
 */
@Composable
fun IvoryBrassToggleSlider(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = PaperStudio.colors
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f),
        label = "brass_toggle_pos"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.antiqueBrass else colors.cardstockSecondary,
        animationSpec = tween(180),
        label = "brass_toggle_track"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onValueChange = { next ->
                    PaperHaptics.softTick(view, hapticsEnabled)
                    sound.playSoftTick()
                    onCheckedChange(next)
                }
            )
            .padding(horizontal = 4.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(trackColor)
                .border(
                    width = 1.dp,
                    color = if (checked) colors.brassShadow.copy(alpha = 0.8f) else colors.hairline,
                    shape = RoundedCornerShape(13.dp)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            // Subtle inner recessed groove line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        if (checked) colors.brassHighlight.copy(alpha = 0.45f)
                        else colors.inkMuted.copy(alpha = 0.22f)
                    )
            )
            // Faceted ivory bead thumb
            Box(
                modifier = Modifier
                    .offset(x = (3 + thumbProgress * 24).dp)
                    .size(20.dp)
                    .paperElevationShadow(elevationDp = 2.dp, shape = CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFFFF), colors.cardstockPrimary, colors.cardstockSecondary),
                            center = Offset(7f, 6f),
                            radius = 22f
                        )
                    )
                    .border(0.9.dp, colors.antiqueBrass.copy(alpha = 0.55f), CircleShape)
            )
        }
    }
}
