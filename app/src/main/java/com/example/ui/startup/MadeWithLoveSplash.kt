package com.example.ui.startup

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.DeckledEdgeShape
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.DoubleSidedFoldBox
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.TiltOffset
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.motion.rememberTiltOffset
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.PaperStudioTheme
import com.example.ui.theme.paperDeskBackdrop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Easily customizable dedication copy displayed inside the pop-up keepsake card. */
const val DEFAULT_DEDICATION_TITLE = "Made with love"
const val DEFAULT_DEDICATION_SUBLINE = "a quiet place, just for you"

private val InkWriteEase = CubicBezierEasing(0.32f, 0.04f, 0.24f, 1f)
private val SettleEase = CubicBezierEasing(0.20f, 0.96f, 0.34f, 1f)

/**
 * Handcrafted 3D Pop-Up "Made with Love" startup dedication sequence.
 *
 * A miniature top-fold bi-fold cotton greeting card settles onto the warm desk, its oxblood
 * wax heart seal catches a diagonal metallic glint, the cover hinges upward with a botanical
 * inner liner, and a 5-layered faceted origami paper heart pops upright off the center seam
 * casting a soft umber shadow while "Made with love" writes itself in fountain-pen ink below.
 *
 * - Tap anywhere to fast-fade (200ms) straight to the next screen.
 * - Honors [LocalReducedMotion] with a calm 350ms open-card fade-in/out fallback.
 * - Supports [previewStaticOpen] for Compose Previews.
 */
@Composable
fun MadeWithLoveSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    dedicationTitle: String = DEFAULT_DEDICATION_TITLE,
    dedicationSubline: String = DEFAULT_DEDICATION_SUBLINE,
    hapticsEnabled: Boolean = true,
    soundEnabled: Boolean = true,
    previewStaticOpen: Boolean = false
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val context = LocalContext.current
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()
    val scope = rememberCoroutineScope()

    var isExiting by remember { mutableStateOf(false) }

    // Live gyroscope/accelerometer tilt parallax; automatically unregisters on dispose.
    val tiltState = rememberTiltOffset(enabled = !reducedMotion && !previewStaticOpen && !isExiting)
    val tilt = if (reducedMotion || previewStaticOpen) TiltOffset(0.18f, -0.10f) else tiltState.value

    // Phase animatables (all driven smoothly on hardware render layers)
    val arriveProgress = remember { Animatable(if (reducedMotion || previewStaticOpen) 1f else 0f) }
    val sealGlint = remember { Animatable(if (previewStaticOpen) 1.2f else -0.4f) }
    val coverOpen = remember { Animatable(if (reducedMotion || previewStaticOpen) 1f else 0f) }
    val heartLayerRise = remember {
        List(5) { Animatable(if (reducedMotion || previewStaticOpen) 1f else 0f) }
    }
    val coreShimmer = remember { Animatable(if (previewStaticOpen) 0.52f else -0.4f) }
    val inkWrite = remember { Animatable(if (reducedMotion || previewStaticOpen) 1f else 0f) }
    val flourishDraw = remember { Animatable(if (reducedMotion || previewStaticOpen) 1f else 0f) }
    val sublineAlpha = remember { Animatable(if (reducedMotion || previewStaticOpen) 1f else 0f) }
    val exitAlpha = remember { Animatable(if (reducedMotion && !previewStaticOpen) 0f else 1f) }
    val exitScale = remember { Animatable(1f) }

    // Gentle rest breathing for the embossed gold heart core
    val breathingScale = if (reducedMotion || previewStaticOpen) 1f else {
        val inf = rememberInfiniteTransition(label = "core_heart_breath")
        val s by inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.022f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "core_breath_scale"
        )
        s
    }

    // Subtle slow-drifting bokeh-like paper dust motes & tiny pressed rose petals
    val moteDrift = if (reducedMotion || previewStaticOpen) 0.35f else {
        val inf = rememberInfiniteTransition(label = "desk_mote_drift")
        val d by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(11500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "mote_phase"
        )
        d
    }

    fun skipNow() {
        if (previewStaticOpen || isExiting) return
        isExiting = true
        scope.launch {
            coroutineScope {
                launch { exitAlpha.animateTo(0f, tween(200, easing = LinearEasing)) }
                launch { exitScale.animateTo(0.97f, tween(200, easing = SettleEase)) }
            }
            onFinished()
        }
    }

    // Choreographed ~2.65s calm, deliberate startup timeline
    LaunchedEffect(reducedMotion, previewStaticOpen) {
        if (previewStaticOpen) return@LaunchedEffect

        if (reducedMotion) {
            exitAlpha.animateTo(1f, tween(350, easing = EaseInOutSine))
            delay(1050L)
            if (!isExiting) {
                isExiting = true
                exitAlpha.animateTo(0f, tween(350, easing = EaseInOutSine))
                onFinished()
            }
            return@LaunchedEffect
        }

        // Let the first frame finish layout & shader upload before starting the animation clock
        withFrameNanos { }

        // Phase 1: Arrive & Settle (0ms -> 420ms)
        arriveProgress.animateTo(1f, tween(420, easing = SettleEase))

        // Phase 2 & 3 & 4 overlapped gracefully
        coroutineScope {
            // Phase 2: Seal glint sweep & soft haptic (420ms -> 1150ms)
            launch {
                sealGlint.animateTo(1.35f, tween(460, easing = EaseInOutSine))
            }
            launch {
                delay(180L)
                if (!isExiting) PaperHaptics.softTick(view, hapticsEnabled)
                // Hinges open upward like a classic top-fold greeting card
                coverOpen.animateTo(1f, PaperMotionSpecs.FlapHingeSpring)
            }

            // Phase 3: 5-layer origami heart pops upright off the center seam (780ms -> 1550ms)
            launch {
                delay(360L) // ~780ms absolute
                if (!isExiting && soundEnabled && isDeviceRingerNormal(context)) {
                    sound.playBreathIn(volume = 0.28f)
                }
                heartLayerRise.forEachIndexed { idx, anim ->
                    launch {
                        delay(idx * 40L)
                        anim.animateTo(1f, PaperMotionSpecs.PopUpRiseSpring)
                    }
                }
            }

            // Phase 4: Ink-write reveal + brass flourish + core foil shimmer (1200ms -> 1980ms)
            launch {
                delay(780L) // ~1200ms absolute
                inkWrite.animateTo(1f, tween(760, easing = InkWriteEase))
            }
            launch {
                delay(1060L) // ~1480ms absolute
                flourishDraw.animateTo(1f, tween(520, easing = EaseInOutSine))
            }
            launch {
                delay(1180L) // ~1600ms absolute
                coreShimmer.animateTo(1.35f, tween(680, easing = EaseInOutSine))
            }
            launch {
                delay(1280L) // ~1700ms absolute
                sublineAlpha.animateTo(1f, tween(420, easing = EaseInOutSine))
            }
        }

        // Phase 5: Rest ~650ms for live parallax appreciation, then seamless 380ms cross-fade out
        delay(650L)
        if (!isExiting) {
            isExiting = true
            coroutineScope {
                launch { exitAlpha.animateTo(0f, tween(380, easing = EaseInOutSine)) }
                launch { exitScale.animateTo(0.96f, tween(380, easing = SettleEase)) }
            }
            onFinished()
        }
    }

    val deckledCardShape = remember { DeckledEdgeShape(seed = 73, roughnessDp = 2.0.dp, segmentDp = 12.dp) }
    val normalizedHeartPaths = remember { buildNormalizedHeartPaths() }
    val flourishPaths = remember { buildCenterFlourishPaths() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .paperDeskBackdrop(colors)
            .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha)
            .testTag("startup_splash_overlay")
            .semantics {
                contentDescription = "$dedicationTitle dedication card. Tap anywhere to continue."
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::skipNow
            ),
        contentAlignment = Alignment.Center
    ) {
        // Ultra-subtle drifting paper dust motes & tiny pressed rose petals
        if (!reducedMotion) {
            AmbientDeskMotes(
                drift = moteDrift,
                dustColor = if (colors.isDark) colors.brassHighlight else colors.cardstockPrimary,
                petalColor = colors.dustyRose,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Slight top-left directional desk vignette for museum-grade warmth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val sheen = Brush.radialGradient(
                        colors = listOf(
                            colors.brassHighlight.copy(alpha = if (colors.isDark) 0.08f else 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.24f, size.height * 0.18f),
                        radius = size.maxDimension * 0.62f
                    )
                    onDrawBehind { drawRect(sheen) }
                }
        )

        // Centered miniature bi-fold pop-up keepsake card stage
        val settleProgress = arriveProgress.value
        val openProgress = coverOpen.value.coerceIn(0f, 1.04f)
        val panelHeight = 166.dp

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp)
                .widthIn(max = 316.dp)
                .graphicsLayer {
                    val settleOffset = (1f - settleProgress) * -28.dp.toPx()
                    translationY = settleOffset + openProgress * (panelHeight.toPx() * 0.34f)
                    val s = 0.94f + settleProgress * 0.06f
                    scaleX = s
                    scaleY = s
                    rotationZ = (1f - settleProgress) * -4f
                },
            contentAlignment = Alignment.TopCenter
        ) {
            // Dynamic warm-umber contact shadow on the desk underneath the card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(panelHeight)
                    .graphicsLayer {
                        val liftSpread = 1f + (1f - settleProgress) * 0.22f
                        scaleX = 0.98f * liftSpread
                        scaleY = 0.99f * liftSpread
                        translationX = (6.dp + 5.dp * (1f - settleProgress)).toPx()
                        translationY = (10.dp + 14.dp * (1f - settleProgress)).toPx()
                    }
                    .clip(deckledCardShape)
                    .background(
                        colors.shadowUmber.copy(
                            alpha = (0.14f + settleProgress * 0.12f).coerceIn(0f, 0.32f)
                        )
                    )
            )

            // Secondary open upper-panel shadow cast onto the desk once cover hinges back
            if (openProgress > 0.32f) {
                val upperShadowAlpha = ((openProgress - 0.32f) / 0.68f).coerceIn(0f, 1f) * 0.20f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(panelHeight)
                        .offset(y = -panelHeight)
                        .graphicsLayer {
                            translationX = 5.dp.toPx()
                            translationY = 7.dp.toPx()
                            alpha = upperShadowAlpha
                        }
                        .clip(deckledCardShape)
                        .background(colors.shadowUmber)
                )
            }

            // LOWER PANEL — Cotton Ivory interior with cast shadow, ink-write text & flourish
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(panelHeight)
                    .zIndex(1f)
                    .clip(deckledCardShape)
                    .background(colors.cardstockPrimary)
                    .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha)
                    .border(1.dp, colors.antiqueBrass.copy(alpha = 0.45f), deckledCardShape)
            ) {
                // Engraved double-line brass inner border
                EngravedBrassDoubleBorder(
                    brassColor = colors.antiqueBrass,
                    modifier = Modifier.fillMaxSize().padding(8.dp)
                )

                // Faint crease shadow along the top hinge seam
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colors.shadowUmber.copy(alpha = 0.13f * openProgress.coerceIn(0f, 1f)),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Elongated warm-umber cast shadow stretching downward as the origami heart rises
                val avgRise = heartLayerRise.map { it.value }.average().toFloat().coerceIn(0f, 1.1f)
                if (avgRise > 0.02f) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(78.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        val shadowW = size.width * (0.28f + avgRise * 0.24f)
                        val shadowH = size.height * (0.14f + avgRise * 0.62f)
                        val cx = size.width * 0.5f + 5.dp.toPx() + tilt.x * 12f
                        val topY = 0f
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    colors.shadowUmber.copy(alpha = 0.22f * avgRise),
                                    colors.shadowUmber.copy(alpha = 0.08f * avgRise),
                                    Color.Transparent
                                ),
                                center = Offset(cx, topY + shadowH * 0.46f),
                                radius = (shadowW * 0.56f).coerceAtLeast(1f)
                            ),
                            topLeft = Offset(cx - shadowW * 0.5f, topY - shadowH * 0.15f),
                            size = Size(shadowW, shadowH)
                        )
                    }
                }

                // Dedication ink-write block resting cleanly beneath the pop-up heart
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 66.dp, bottom = 14.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Fountain-pen ink-write left-to-right feathered reveal
                    Box(contentAlignment = Alignment.Center) {
                        val reveal = inkWrite.value.coerceIn(0f, 1f)
                        Text(
                            text = dedicationTitle,
                            style = typo.handwrittenAccent.copy(
                                fontSize = 31.sp,
                                lineHeight = 36.sp,
                                fontWeight = FontWeight.Medium,
                                fontStyle = FontStyle.Normal
                            ),
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    if (reveal <= 0.005f) return@drawWithContent
                                    drawContent()
                                    if (reveal < 0.995f) {
                                        val edge = reveal * size.width
                                        val feather = 22.dp.toPx()
                                        drawRect(
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Black,
                                                    Color.Black,
                                                    Color.Transparent
                                                ),
                                                startX = (edge - feather).coerceAtLeast(0f),
                                                endX = (edge + feather * 0.25f).coerceAtLeast(1f)
                                            ),
                                            blendMode = BlendMode.DstIn
                                        )
                                    }
                                }
                        )

                        // Tiny brass fountain-nib glint tracking across during ink-write
                        if (reveal > 0.03f && reveal < 0.98f) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val nx = reveal * size.width
                                val ny = size.height * 0.56f + sin(reveal * PI * 6.0).toFloat() * 2.dp.toPx()
                                drawCircle(
                                    color = colors.antiqueBrass.copy(alpha = 0.72f),
                                    radius = 2.4.dp.toPx(),
                                    center = Offset(nx, ny)
                                )
                                drawCircle(
                                    color = colors.brassHighlight.copy(alpha = 0.45f),
                                    radius = 5.dp.toPx(),
                                    center = Offset(nx, ny)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(3.dp))

                    // Hand-drawn antique brass heart flourish & dotted underline drawn outward from center
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(14.dp)
                    ) {
                        val p = flourishDraw.value.coerceIn(0f, 1f)
                        if (p > 0.01f) {
                            drawCenterFlourish(
                                paths = flourishPaths,
                                progress = p,
                                brassColor = colors.antiqueBrass,
                                roseAccent = colors.dustyRoseDeep
                            )
                        }
                    }

                    Spacer(Modifier.height(5.dp))

                    // Subtle small-caps muted sepia dedication sub-line
                    if (dedicationSubline.isNotBlank()) {
                        Text(
                            text = dedicationSubline.uppercase(),
                            style = typo.stampMono.copy(
                                fontSize = 9.sp,
                                lineHeight = 12.sp,
                                letterSpacing = 1.9.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = colors.inkSecondary.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer { alpha = sublineAlpha.value }
                        )
                    }
                }
            }

            // TOP-FOLD COVER — Double-sided 3D hinge around top seam (TransformOrigin 0.5f, 0f)
            val coverAngle = openProgress * 175f
            DoubleSidedFoldBox(
                rotationX = coverAngle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(panelHeight)
                    .zIndex(if (coverAngle < 90f) 4f else 0.5f)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        this.cameraDistance = cameraDistance
                    },
                front = {
                    // Closed Cotton Cover with engraved border & Oxblood Rose wax heart seal
                    CardClosedFrontCover(
                        shape = deckledCardShape,
                        sealGlint = sealGlint.value,
                        tilt = tilt
                    )
                },
                back = {
                    // Inner top flap botanical patterned liner (cleanly oriented, never mirrored)
                    CardInnerBotanicalLiner(
                        shape = deckledCardShape,
                        openProgress = openProgress
                    )
                }
            )

            // 5-LAYER 3D ORIGAMI HEART POP-UP — Anchored along the center seam crease
            // Couples to coverOpen so it never clips through the closed front cover.
            val gateFactor = ((openProgress - 0.16f) / 0.34f).coerceIn(0f, 1f)
            if (gateFactor > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-76).dp)
                        .size(width = 166.dp, height = 136.dp)
                        .zIndex(3f)
                        .graphicsLayer {
                            alpha = gateFactor
                            transformOrigin = TransformOrigin(0.5f, 0.90f)
                            this.cameraDistance = cameraDistance
                        },
                    contentAlignment = Alignment.Center
                ) {
                    OrigamiHeartPopUp(
                        normalizedPaths = normalizedHeartPaths,
                        layerRise = heartLayerRise.map { it.value },
                        gateFactor = gateFactor,
                        tilt = tilt,
                        coreShimmer = coreShimmer.value,
                        breathingScale = breathingScale,
                        cameraDistance = cameraDistance,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Discreet whisper-quiet tap-to-skip cue near the bottom
        Text(
            text = "TAP TO ENTER",
            style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 1.8.sp),
            color = colors.inkMuted.copy(alpha = 0.56f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .alpha(if (reducedMotion || previewStaticOpen) 0.5f else settleProgress * 0.72f)
        )
    }
}

/**
 * Closed exterior cotton card cover with antique brass framing and tiny Oxblood Rose wax heart seal.
 */
@Composable
private fun CardClosedFrontCover(
    shape: RoundedCornerShapeShapeOrGeneric,
    sealGlint: Float,
    tilt: TiltOffset
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(colors.cardstockPrimary)
            .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha)
            .border(1.dp, colors.antiqueBrass.copy(alpha = 0.52f), shape),
        contentAlignment = Alignment.Center
    ) {
        EngravedBrassDoubleBorder(
            brassColor = colors.antiqueBrass,
            modifier = Modifier.fillMaxSize().padding(9.dp)
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tiny Oxblood Rose wax heart seal with cached scalloped rim, heart path & metallic glint
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .drawWithCache {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val seal = colors.waxOxbloodRose
                        val sealDark = lerp(seal, Color.Black, 0.30f)
                        val sealLight = lerp(seal, Color.White, 0.16f)

                        val rim = Path()
                        val steps = 40
                        for (i in 0..steps) {
                            val theta = (i.toFloat() / steps) * 2.0 * PI
                            val wobble = 0.89f + 0.06f * sin(theta * 5.0 + 0.4).toFloat() + 0.03f * cos(theta * 9.0).toFloat()
                            val px = c.x + r * wobble * cos(theta).toFloat()
                            val py = c.y + r * wobble * sin(theta).toFloat()
                            if (i == 0) rim.moveTo(px, py) else rim.lineTo(px, py)
                        }
                        rim.close()

                        val hs = r * 0.42f
                        val heart = Path().apply {
                            moveTo(c.x, c.y + hs * 0.82f)
                            cubicTo(c.x - hs * 1.1f, c.y + hs * 0.1f, c.x - hs * 1.0f, c.y - hs * 0.82f, c.x - hs * 0.36f, c.y - hs * 0.72f)
                            cubicTo(c.x - hs * 0.12f, c.y - hs * 0.68f, c.x - hs * 0.03f, c.y - hs * 0.42f, c.x, c.y - hs * 0.28f)
                            cubicTo(c.x + hs * 0.03f, c.y - hs * 0.42f, c.x + hs * 0.12f, c.y - hs * 0.68f, c.x + hs * 0.36f, c.y - hs * 0.72f)
                            cubicTo(c.x + hs * 1.0f, c.y - hs * 0.82f, c.x + hs * 1.1f, c.y + hs * 0.1f, c.x, c.y + hs * 0.82f)
                            close()
                        }

                        val sealBrush = Brush.radialGradient(
                            colors = listOf(sealLight, seal, sealDark),
                            center = c + Offset(-r * 0.25f, -r * 0.25f),
                            radius = r * 1.4f
                        )
                        val shadowColor = colors.shadowUmber.copy(alpha = 0.28f)
                        val shadowCenter = c + Offset(1.5.dp.toPx(), 2.6.dp.toPx())
                        val ringColor = colors.brassHighlight.copy(alpha = 0.35f)
                        val ringStroke = Stroke(width = 1.dp.toPx())
                        val heartFill = colors.brassHighlight.copy(alpha = 0.82f)
                        val heartEdgeColor = sealDark.copy(alpha = 0.4f)
                        val heartEdgeStroke = Stroke(width = 0.8.dp.toPx())

                        onDrawBehind {
                            drawCircle(color = shadowColor, radius = r * 0.90f, center = shadowCenter)
                            drawPath(path = rim, brush = sealBrush)
                            drawCircle(color = ringColor, radius = r * 0.68f, center = c, style = ringStroke)
                            drawPath(heart, color = heartFill)
                            drawPath(heart, color = heartEdgeColor, style = heartEdgeStroke)

                            val gx = (sealGlint + tilt.x * 0.28f) * size.width
                            if (gx > -24f && gx < size.width + 32f) {
                                clipPath(rim) {
                                    drawRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                colors.brassHighlight.copy(alpha = 0.46f),
                                                Color.White.copy(alpha = 0.38f),
                                                Color.Transparent
                                            ),
                                            start = Offset(gx - 26f, 0f),
                                            end = Offset(gx + 18f, size.height)
                                        )
                                    )
                                }
                            }
                        }
                    }
            )

            Text(
                text = "A SMALL KEEPSAKE",
                style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 2.0.sp),
                color = colors.inkSecondary.copy(alpha = 0.78f)
            )
        }
    }
}

private typealias RoundedCornerShapeShapeOrGeneric = androidx.compose.ui.graphics.Shape

/**
 * Inside face of the top-fold cover showing a subtle botanical patterned paper liner.
 */
@Composable
private fun CardInnerBotanicalLiner(
    shape: RoundedCornerShapeShapeOrGeneric,
    openProgress: Float
) {
    val colors = PaperStudio.colors
    val linerTint = lerp(colors.cardstockSecondary, colors.dustyRose, if (colors.isDark) 0.16f else 0.18f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(linerTint)
            .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha)
            .border(1.dp, colors.antiqueBrass.copy(alpha = 0.45f), shape)
    ) {
        // Subtle diamond stationery lattice liner (cached path strokes)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .drawWithCache {
                    val step = 18.dp.toPx()
                    val lattice = colors.antiqueBrass.copy(alpha = if (colors.isDark) 0.13f else 0.16f)
                    val strokeW = 0.6.dp.toPx()
                    val lines = Path().apply {
                        var x = -size.height
                        while (x < size.width + size.height) {
                            moveTo(x, 0f)
                            lineTo(x + size.height, size.height)
                            moveTo(x + size.height, 0f)
                            lineTo(x, size.height)
                            x += step
                        }
                    }
                    onDrawBehind {
                        drawPath(lines, color = lattice, style = Stroke(width = strokeW))
                    }
                }
        )

        EngravedBrassDoubleBorder(
            brassColor = colors.antiqueBrass.copy(alpha = 0.72f),
            modifier = Modifier.fillMaxSize().padding(8.dp)
        )

        // Delicate corner pressed botanical sprigs framing the popped-up heart
        PressedBotanical(
            kind = BotanicalKind.Eucalyptus,
            size = 52.dp,
            tint = colors.sageLeafDeep.copy(alpha = 0.42f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 14.dp)
                .graphicsLayer { rotationZ = -22f }
        )
        PressedBotanical(
            kind = BotanicalKind.OliveLeaf,
            size = 48.dp,
            tint = colors.dustyRoseDeep.copy(alpha = 0.36f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .graphicsLayer { rotationZ = 22f }
        )

        // Subtle inner hinge valley shadow softening smoothly as card rests open
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            colors.shadowUmber.copy(alpha = 0.14f * (1f - (openProgress - 0.5f).coerceIn(0f, 0.5f)))
                        )
                    )
                )
        )
    }
}

/**
 * 5-layer stacked faceted 3D origami paper heart pop-up driven strictly by pre-built paths
 * and `graphicsLayer` transforms for silky 60/120fps rendering with zero per-frame allocation.
 */
@Composable
private fun OrigamiHeartPopUp(
    normalizedPaths: NormalizedHeartPaths,
    layerRise: List<Float>,
    gateFactor: Float,
    tilt: TiltOffset,
    coreShimmer: Float,
    breathingScale: Float,
    cameraDistance: Float,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors

    // Palette transitioning outer Dusty Rose -> soft blush -> warm ivory -> embossed gold core
    val layerBaseColors = remember(colors) {
        listOf(
            colors.dustyRose,
            lerp(colors.dustyRose, colors.cardstockPrimary, 0.34f),
            lerp(colors.dustyRose, colors.cardstockPrimary, 0.62f),
            colors.cardstockPrimary,
            colors.antiqueBrass
        )
    }
    val layerScales = remember { listOf(1.00f, 0.81f, 0.63f, 0.46f, 0.29f) }

    Box(modifier = modifier, contentAlignment = Alignment.BottomCenter) {
        // Subtle V-fold cardstock backing gusset anchored right along the center seam
        val gussetRise = layerRise.firstOrNull()?.coerceIn(0f, 1.05f) ?: 0f
        if (gussetRise > 0.08f) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = 72.dp, height = 26.dp)
                    .offset(y = (-2).dp)
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        rotationX = 86f - gussetRise * 66f
                        alpha = gussetRise.coerceIn(0f, 1f) * 0.88f
                    }
            ) {
                val p = Path().apply {
                    moveTo(size.width * 0.16f, size.height)
                    lineTo(size.width * 0.50f, size.height * 0.12f)
                    lineTo(size.width * 0.84f, size.height)
                    close()
                }
                drawPath(p, color = colors.cardstockSecondary)
                drawLine(
                    color = colors.shadowUmber.copy(alpha = 0.22f),
                    start = Offset(size.width * 0.50f, size.height * 0.12f),
                    end = Offset(size.width * 0.50f, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }

        // Five stacked cardstock heart plies fanning forward into real 3D perspective
        for (i in 0 until 5) {
            val isGoldCore = i == 4
            val rise = (layerRise.getOrElse(i) { 0f } * gateFactor).coerceIn(0f, 1.12f)
            val baseColor = layerBaseColors[i]
            val layerScale = layerScales[i]

            val leftFacetColor = if (isGoldCore) {
                colors.brassHighlight
            } else {
                lerp(baseColor, Color.White, if (colors.isDark) 0.10f else 0.16f)
            }
            val rightFacetColor = if (isGoldCore) {
                lerp(colors.antiqueBrass, colors.brassShadow, 0.42f)
            } else {
                lerp(baseColor, colors.shadowUmber, 0.12f)
            }
            val rimColor = if (isGoldCore) {
                colors.brassShadow.copy(alpha = 0.72f)
            } else {
                colors.antiqueBrass.copy(alpha = if (i == 0) 0.48f else 0.36f)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(0.5f, 0.90f)
                        // Stand upright off the center seam (90° flat -> 18° forward presentation)
                        rotationX = (1f - rise.coerceIn(0f, 1f)) * 78f + 18f * rise.coerceAtMost(1f)
                        // Tiny organic wing flare + tilt parallax separation per layer
                        val depthFactor = (i + 1) * 0.85f
                        translationX = tilt.x * depthFactor * 2.1.dp.toPx()
                        translationY = (-i * 4.2.dp.toPx() * rise) + tilt.y * depthFactor * 1.2.dp.toPx()
                        val b = if (isGoldCore) breathingScale else 1f
                        val s = layerScale * (0.86f + rise.coerceAtMost(1.06f) * 0.14f) * b
                        scaleX = s
                        scaleY = s
                        alpha = rise.coerceIn(0f, 1f)
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Slightly offset contact shadow behind each upper cardstock layer for crisp ply depth
                    val shadowDx = if (i > 0) 1.6.dp.toPx() + tilt.x * 2f else 2.dp.toPx()
                    val shadowDy = if (i > 0) 3.2.dp.toPx() else 4.dp.toPx()
                    val shadowAlpha = if (i > 0) {
                        if (colors.isDark) 0.34f else 0.16f
                    } else {
                        if (colors.isDark) 0.36f else 0.18f
                    }
                    withTransform({
                        translate(left = shadowDx, top = shadowDy)
                    }) {
                        drawScaledPath(
                            path = normalizedPaths.full,
                            w = w,
                            h = h,
                            color = colors.shadowUmber.copy(alpha = shadowAlpha)
                        )
                    }

                    // Left facet (lit toward top-left 315° window light)
                    drawScaledPath(normalizedPaths.leftHalf, w, h, leftFacetColor)
                    // Right facet (softly shaded ~10–12% deeper)
                    drawScaledPath(normalizedPaths.rightHalf, w, h, rightFacetColor)

                    // Center vertical origami fold crease highlight & valley shadow
                    drawLine(
                        color = Color.White.copy(alpha = if (isGoldCore) 0.72f else 0.56f),
                        start = Offset(w * 0.50f - 0.7.dp.toPx(), h * 0.28f),
                        end = Offset(w * 0.50f - 0.7.dp.toPx(), h * 0.89f),
                        strokeWidth = 1.1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = colors.shadowUmber.copy(alpha = if (isGoldCore) 0.26f else 0.18f),
                        start = Offset(w * 0.50f + 0.7.dp.toPx(), h * 0.28f),
                        end = Offset(w * 0.50f + 0.7.dp.toPx(), h * 0.89f),
                        strokeWidth = 1.0.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Crisp cardstock deckle edge outline
                    withTransform({ scale(scaleX = w, scaleY = h, pivot = Offset.Zero) }) {
                        drawPath(
                            path = normalizedPaths.full,
                            color = rimColor,
                            style = Stroke(width = (1.1f / w.coerceAtLeast(1f)) * 1.4f * density)
                        )
                    }

                    // Live metallic foil sheen across the embossed antique brass core heart
                    if (isGoldCore) {
                        val shimmerPos = (coreShimmer + tilt.x * 0.42f + tilt.y * 0.18f) * w
                        withTransform({ scale(scaleX = w, scaleY = h, pivot = Offset.Zero) }) {
                            clipPath(normalizedPaths.full) {
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color.White.copy(alpha = 0.55f),
                                            colors.brassHighlight.copy(alpha = 0.45f),
                                            Color.Transparent
                                        ),
                                        start = Offset((shimmerPos - w * 0.22f) / w, 0f),
                                        end = Offset((shimmerPos + w * 0.16f) / w, 1f)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawScaledPath(path: Path, w: Float, h: Float, color: Color) {
    withTransform({
        scale(scaleX = w, scaleY = h, pivot = Offset.Zero)
    }) {
        drawPath(path = path, color = color)
    }
}

/** Double-line engraved antique brass framing border matching the keepsake desk aesthetic. */
@Composable
private fun EngravedBrassDoubleBorder(
    brassColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val outerStroke = 0.9.dp.toPx()
        val innerStroke = 0.55.dp.toPx()
        val inset = 3.5.dp.toPx()
        drawRoundRect(
            color = brassColor.copy(alpha = 0.62f),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = Stroke(width = outerStroke)
        )
        drawRoundRect(
            color = brassColor.copy(alpha = 0.36f),
            topLeft = Offset(inset, inset),
            size = Size((size.width - inset * 2f).coerceAtLeast(1f), (size.height - inset * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = innerStroke)
        )
    }
}

/**
 * 5 ultra-subtle slow-drifting translucent paper dust motes & tiny pressed rose petals.
 */
@Composable
private fun AmbientDeskMotes(
    drift: Float,
    dustColor: Color,
    petalColor: Color,
    modifier: Modifier = Modifier
) {
    val motes = remember {
        listOf(
            MoteSpec(0.14f, 0.20f, 9f, true, 0.18f, 0.0f),
            MoteSpec(0.84f, 0.26f, 5f, false, 0.24f, 0.23f),
            MoteSpec(0.22f, 0.72f, 6f, false, 0.20f, 0.48f),
            MoteSpec(0.79f, 0.68f, 10f, true, 0.16f, 0.67f),
            MoteSpec(0.52f, 0.14f, 4.5f, false, 0.22f, 0.84f)
        )
    }
    Canvas(modifier = modifier) {
        motes.forEachIndexed { idx, m ->
            val phase = (drift + m.phaseOffset) % 1f
            val swayX = sin(phase * 2.0 * PI + idx * 1.1).toFloat() * 14.dp.toPx()
            val swayY = cos(phase * 2.0 * PI + idx * 0.7).toFloat() * 10.dp.toPx()
            val cx = size.width * m.xFrac + swayX
            val cy = size.height * m.yFrac + swayY
            val r = m.radiusDp.dp.toPx()
            if (m.isPetal) {
                rotate(degrees = phase * 48f + idx * 35f, pivot = Offset(cx, cy)) {
                    drawOval(
                        color = petalColor.copy(alpha = m.alpha),
                        topLeft = Offset(cx - r, cy - r * 0.56f),
                        size = Size(r * 2f, r * 1.12f)
                    )
                }
            } else {
                drawCircle(
                    color = dustColor.copy(alpha = m.alpha),
                    radius = r,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

private data class MoteSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val isPetal: Boolean,
    val alpha: Float,
    val phaseOffset: Float
)

private class NormalizedHeartPaths(
    val full: Path,
    val leftHalf: Path,
    val rightHalf: Path
)

private fun buildNormalizedHeartPaths(): NormalizedHeartPaths {
    val full = Path().apply {
        moveTo(0.50f, 0.90f)
        cubicTo(0.11f, 0.66f, 0.04f, 0.26f, 0.27f, 0.14f)
        cubicTo(0.39f, 0.08f, 0.47f, 0.17f, 0.50f, 0.28f)
        cubicTo(0.53f, 0.17f, 0.61f, 0.08f, 0.73f, 0.14f)
        cubicTo(0.96f, 0.26f, 0.89f, 0.66f, 0.50f, 0.90f)
        close()
    }
    val leftHalf = Path().apply {
        moveTo(0.50f, 0.90f)
        cubicTo(0.11f, 0.66f, 0.04f, 0.26f, 0.27f, 0.14f)
        cubicTo(0.39f, 0.08f, 0.47f, 0.17f, 0.50f, 0.28f)
        lineTo(0.50f, 0.90f)
        close()
    }
    val rightHalf = Path().apply {
        moveTo(0.50f, 0.28f)
        cubicTo(0.53f, 0.17f, 0.61f, 0.08f, 0.73f, 0.14f)
        cubicTo(0.96f, 0.26f, 0.89f, 0.66f, 0.50f, 0.90f)
        lineTo(0.50f, 0.28f)
        close()
    }
    return NormalizedHeartPaths(full, leftHalf, rightHalf)
}

private class CenterFlourishPaths(
    val leftMeasure: PathMeasure,
    val rightMeasure: PathMeasure,
    val scratchLeft: Path,
    val scratchRight: Path,
    val scratchMini: Path,
    val scratchMatrix: androidx.compose.ui.graphics.Matrix
)

private fun buildCenterFlourishPaths(): CenterFlourishPaths {
    // Coordinates normalized [0..1] horizontally & vertically, scaled cleanly when drawn
    val left = Path().apply {
        moveTo(0.45f, 0.50f)
        cubicTo(0.32f, 0.50f, 0.18f, 0.44f, 0.02f, 0.52f)
    }
    val right = Path().apply {
        moveTo(0.55f, 0.50f)
        cubicTo(0.68f, 0.50f, 0.82f, 0.44f, 0.98f, 0.52f)
    }
    return CenterFlourishPaths(
        leftMeasure = PathMeasure().apply { setPath(left, false) },
        rightMeasure = PathMeasure().apply { setPath(right, false) },
        scratchLeft = Path(),
        scratchRight = Path(),
        scratchMini = Path(),
        scratchMatrix = androidx.compose.ui.graphics.Matrix()
    )
}

private fun DrawScope.drawCenterFlourish(
    paths: CenterFlourishPaths,
    progress: Float,
    brassColor: Color,
    roseAccent: Color
) {
    val w = size.width
    val h = size.height
    paths.scratchLeft.reset()
    paths.scratchRight.reset()
    paths.leftMeasure.getSegment(0f, paths.leftMeasure.length * progress, paths.scratchLeft, true)
    paths.rightMeasure.getSegment(0f, paths.rightMeasure.length * progress, paths.scratchRight, true)

    paths.scratchMatrix.reset()
    paths.scratchMatrix.scale(w, h)
    paths.scratchLeft.transform(paths.scratchMatrix)
    paths.scratchRight.transform(paths.scratchMatrix)

    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
    val stroke = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash)
    drawPath(path = paths.scratchLeft, color = brassColor.copy(alpha = 0.72f), style = stroke)
    drawPath(path = paths.scratchRight, color = brassColor.copy(alpha = 0.72f), style = stroke)

    // Tiny center hand-drawn heart flourish blooming at the center dot
    val hs = (3.4.dp.toPx() * progress.coerceIn(0f, 1f))
    if (hs > 0.4f) {
        val cx = w * 0.50f
        val cy = h * 0.50f
        paths.scratchMini.reset()
        paths.scratchMini.apply {
            moveTo(cx, cy + hs)
            cubicTo(cx - hs * 1.4f, cy + hs * 0.1f, cx - hs * 1.1f, cy - hs * 1.0f, cx, cy - hs * 0.25f)
            cubicTo(cx + hs * 1.1f, cy - hs * 1.0f, cx + hs * 1.4f, cy + hs * 0.1f, cx, cy + hs)
            close()
        }
        drawPath(paths.scratchMini, color = roseAccent.copy(alpha = 0.85f * progress))
    }
}

private fun isDeviceRingerNormal(context: Context): Boolean {
    return runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am == null || am.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }.getOrDefault(true)
}

@Preview(name = "Made With Love — Daylight Open", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun MadeWithLoveSplashDaylightPreview() {
    PaperStudioTheme(darkTheme = false) {
        MadeWithLoveSplash(
            onFinished = {},
            previewStaticOpen = true
        )
    }
}

@Preview(name = "Made With Love — Lamplight Open", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun MadeWithLoveSplashLamplightPreview() {
    PaperStudioTheme(darkTheme = true) {
        MadeWithLoveSplash(
            onFinished = {},
            previewStaticOpen = true
        )
    }
}
