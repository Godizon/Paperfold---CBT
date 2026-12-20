package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.BrassEyelet
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WaxSealButton
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.TiltOffset
import com.example.ui.motion.foilShimmer
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.motion.rememberTiltOffset
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.paperDeskBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Lock Screen — "The Brass-Clasped Keepsake Envelope"
 * Preserves exact 4-digit PIN verification while adding an heirloom wax-sealed
 * envelope, pressed eucalyptus parallax, foil glint, eyelet pop, and 480ms unlock sequence.
 */
@Composable
fun PinLockOverlay(
    onVerify: (String) -> Boolean,
    hapticsEnabled: Boolean = true,
    onUnlockComplete: () -> Unit = {}
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()
    val tilt by rememberTiltOffset(enabled = !reducedMotion)

    var entered by remember { mutableStateOf("") }
    var wrongShakeTrigger by remember { mutableIntStateOf(0) }
    var isError by remember { mutableStateOf(false) }

    // Multi-stage unlock choreography (~480ms total)
    var unlocking by remember { mutableStateOf(false) }
    var waxCracked by remember { mutableStateOf(false) }
    val keypadOffsetY = remember { Animatable(0f) }
    val flapAngle = remember { Animatable(0f) }
    val envelopeExit = remember { Animatable(0f) }
    val shakeOffset = remember { Animatable(0f) }

    // Subtle idle foil glint every ~6 seconds
    val glintTransition = rememberInfiniteTransition(label = "lock_glint")
    val idleGlint by glintTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "idle_glint_x"
    )

    LaunchedEffect(wrongShakeTrigger) {
        if (wrongShakeTrigger == 0) return@LaunchedEffect
        val offsets = listOf(-16f, 14f, -10f, 8f, -4f, 0f)
        offsets.forEach { target ->
            shakeOffset.animateTo(target, tween(45))
        }
    }

    fun startUnlockSequence() {
        if (unlocking) return
        unlocking = true
        scope.launch {
            if (reducedMotion) {
                envelopeExit.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
                onUnlockComplete()
                return@launch
            }
            // Stage 1: Keypad glides gently below bottom edge (180ms)
            launch {
                keypadOffsetY.animateTo(420f, tween(180, easing = PaperMotionSpecs.EnvelopeSlideEase))
            }
            delay(80L)
            // Stage 2: Wax medallion cracks with haptic (160ms)
            waxCracked = true
            PaperHaptics.waxCrack(view, hapticsEnabled)
            sound.playWaxCrack()
            delay(130L)
            // Stage 3: Triangular upper flap hinges upward (-175°)
            sound.playPaperFold()
            launch {
                flapAngle.animateTo(-175f, tween(260, easing = PaperMotionSpecs.EnvelopeSlideEase))
            }
            delay(140L)
            // Stage 4: Envelope eases downward/fades exposing Keepsake Desk underneath
            envelopeExit.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
            onUnlockComplete()
        }
    }

    fun pressDigit(d: String) {
        if (unlocking || entered.length >= 4) return
        isError = false
        PaperHaptics.softTick(view, hapticsEnabled)
        entered += d
        if (entered.length == 4) {
            val ok = onVerify(entered)
            if (ok) {
                startUnlockSequence()
            } else {
                isError = true
                wrongShakeTrigger++
                PaperHaptics.paperTear(view, hapticsEnabled)
                entered = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .paperDeskBackdrop()
            .paperFiberGrain()
            .graphicsLayer { alpha = 1f - envelopeExit.value * 0.96f }
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp)
                .graphicsLayer {
                    translationX = shakeOffset.value
                    translationY = envelopeExit.value * (if (reducedMotion) -18f else 72f)
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // The Heirloom Keepsake Envelope
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentAlignment = Alignment.Center
            ) {
                // Pressed eucalyptus sprig tucked behind upper flap with gentle tilt parallax
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-24).dp, y = (-26).dp)
                        .graphicsLayer {
                            rotationZ = 22f + tilt.x * 3.2f
                            translationX = tilt.x * 8f
                            translationY = tilt.y * 5f
                        }
                ) {
                    PressedBotanical(
                        kind = BotanicalKind.Eucalyptus,
                        size = 86.dp,
                        tint = colors.sageLeafDeep
                    )
                }

                // Inner botanical liner revealed when flap lifts
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .paperElevationShadow(
                            elevationDp = if (isError) 10.dp else 7.dp,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.cardstockPrimary)
                        .paperFiberGrain()
                        .border(
                            width = 1.dp,
                            color = if (isError) colors.waxOxbloodRose.copy(alpha = 0.65f) else colors.hairline,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .stitchedBorder(insetDp = 8.dp, cornerRadiusDp = 12.dp)
                ) {
                    // Botanical inner liner wash at top
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                    ) {
                        drawRect(color = colors.sageLeaf.copy(alpha = if (colors.isDark) 0.16f else 0.22f))
                        val step = 28.dp.toPx()
                        var x = step * 0.6f
                        while (x < size.width) {
                            drawCircle(
                                color = colors.sageLeafDeep.copy(alpha = 0.18f),
                                radius = 3.dp.toPx(),
                                center = Offset(x, size.height * 0.34f)
                            )
                            drawCircle(
                                color = colors.antiqueBrass.copy(alpha = 0.18f),
                                radius = 2.dp.toPx(),
                                center = Offset(x + 12.dp.toPx(), size.height * 0.66f)
                            )
                            x += step
                        }
                    }

                    // Lower envelope fold V-lines & engraved eyelets
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        drawLine(
                            color = colors.hairline.copy(alpha = 0.7f),
                            start = Offset(0f, h),
                            end = Offset(w * 0.5f, h * 0.48f),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = colors.hairline.copy(alpha = 0.7f),
                            start = Offset(w, h),
                            end = Offset(w * 0.5f, h * 0.48f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Paperfold",
                            style = typo.displayTitle.copy(fontSize = 30.sp),
                            color = colors.inkPrimary
                        )
                        RubberInkStamp(
                            text = if (isError) "Try again gently" else "Private Keepsake",
                            inkColor = if (isError) colors.waxOxbloodRose else colors.inkSecondary,
                            rotationDegrees = if (isError) 1.5f else -1f
                        )
                        // Engraved BrassEyelet PIN dots with gold fill pop
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            repeat(4) { i ->
                                val filled = i < entered.length
                                val popScale by animateFloatAsState(
                                    targetValue = if (filled) 1.12f else 0.90f,
                                    animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
                                    label = "pin_dot_scale_$i"
                                )
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = popScale
                                        scaleY = popScale
                                    },
                                    contentAlignment = Alignment.Center
                                ) {
                                    BrassEyelet(size = 18.dp, tilt = tilt)
                                    if (filled) {
                                        Box(
                                            modifier = Modifier
                                                .size(11.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)
                                                    )
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Triangular Upper Envelope Flap hinged at top edge (rotationX: 0 -> -175°)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(132.dp)
                        .graphicsLayer {
                            this.cameraDistance = cameraDistance
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            rotationX = flapAngle.value
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val flap = Path().apply {
                            moveTo(0f, 12.dp.toPx())
                            quadraticTo(0f, 0f, 14.dp.toPx(), 0f)
                            lineTo(w - 14.dp.toPx(), 0f)
                            quadraticTo(w, 0f, w, 12.dp.toPx())
                            lineTo(w * 0.5f, h)
                            close()
                        }
                        // Flap underside vs outer cotton stock
                        val isUnderside = flapAngle.value < -90f
                        drawPath(
                            path = flap,
                            color = if (isUnderside) colors.sageLeaf.copy(alpha = 0.42f) else colors.cardstockSecondary
                        )
                        drawPath(
                            path = flap,
                            color = colors.hairline,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }

                // Embossed Antique Brass / Wax Medallion with ~6s idle diagonal foil glint
                val medallionLift by animateDpAsState(
                    targetValue = if (waxCracked) (-12).dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 140f),
                    label = "medallion_lift"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-6).dp + medallionLift)
                        .alpha(if (flapAngle.value < -65f) 0f else 1f)
                        .clip(CircleShape)
                        .foilShimmer(
                            tiltX = (tilt.x + idleGlint * 0.55f).coerceIn(-1f, 1f),
                            tiltY = tilt.y,
                            highlightColor = colors.brassHighlight,
                            enabled = !reducedMotion
                        )
                ) {
                    WaxSealButton(
                        sealColor = colors.antiqueBrass,
                        icon = Icons.Outlined.Eco,
                        contentDescription = "Brass keepsake seal",
                        isCracked = waxCracked,
                        tilt = TiltOffset(tilt.x + idleGlint * 0.35f, tilt.y),
                        hapticsEnabled = hapticsEnabled,
                        size = 66.dp,
                        onClick = { /* Unlocks via PIN */ }
                    )
                }
            }

            // Quiet Keypad that glides cleanly below bottom edge on unlock
            Column(
                modifier = Modifier.graphicsLayer {
                    translationY = keypadOffsetY.value
                    alpha = (1f - keypadOffsetY.value / 380f).coerceIn(0f, 1f)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "back")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        row.forEach { key ->
                            when (key) {
                                "" -> Spacer(Modifier.size(64.dp))
                                "back" -> Surface(
                                    onClick = {
                                        if (entered.isNotEmpty()) {
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            entered = entered.dropLast(1)
                                            isError = false
                                        }
                                    },
                                    shape = CircleShape,
                                    color = colors.cardstockSecondary,
                                    border = BorderStroke(1.dp, colors.hairline),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .paperElevationShadow(2.dp, shape = CircleShape)
                                        .testTag("pin_backspace")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Backspace",
                                            tint = colors.inkPrimary
                                        )
                                    }
                                }
                                else -> Surface(
                                    onClick = { pressDigit(key) },
                                    shape = CircleShape,
                                    color = colors.cardstockPrimary,
                                    border = BorderStroke(1.dp, colors.hairline),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .paperElevationShadow(3.dp, shape = CircleShape)
                                        .testTag("pin_digit_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = key,
                                            style = typo.cardCover.copy(fontSize = 26.sp, fontWeight = FontWeight.Medium),
                                            color = colors.inkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
