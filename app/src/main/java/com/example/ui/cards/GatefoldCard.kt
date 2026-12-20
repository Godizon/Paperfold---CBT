package com.example.ui.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.DeckledEdgeShape
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.WaxSealButton
import com.example.ui.craft.foldCreaseOverlay
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.DoubleSidedFoldBox
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.TiltOffset
import com.example.ui.motion.foilShimmer
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Handcrafted Gatefold Reveal Greeting Card with twin 3D hinged Sage Leaf flaps,
 * botanical inner liner, cracking central wax seal with drifting wax flecks,
 * and fold-shut + circular date stamp close sequence.
 */
@Composable
fun GatefoldCard(
    isOpen: Boolean,
    isClosing: Boolean,
    onOpenRequested: () -> Unit,
    tilt: TiltOffset,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    interiorContent: @Composable BoxScope.() -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val cameraDistance = rememberCameraDistancePx()

    var sealCracked by remember { mutableStateOf(false) }
    val leftAngle = remember { Animatable(0f) }
    val rightAngle = remember { Animatable(0f) }
    val closeStampScale = remember { Animatable(0f) }
    val cardGlideY = remember { Animatable(0f) }
    val fleckProgress = remember { Animatable(0f) }

    val dateLabel = remember {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date()).uppercase()
    }

    LaunchedEffect(isOpen, isClosing, reducedMotion) {
        if (isClosing) {
            // Smoothly fold both flaps shut -> press date stamp -> glide down to Memory Box
            if (reducedMotion) {
                closeStampScale.animateTo(1f, tween(180))
                delay(120L)
                cardGlideY.animateTo(180f, tween(260))
            } else {
                sound.playPaperFold(volume = 0.62f)
                launch { leftAngle.animateTo(0f, tween(240, easing = PaperMotionSpecs.EnvelopeSlideEase)) }
                launch { rightAngle.animateTo(0f, tween(240, easing = PaperMotionSpecs.EnvelopeSlideEase)) }
                delay(200L)
                PaperHaptics.softTick(view, hapticsEnabled)
                sound.playSoftTick()
                closeStampScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 260f))
                delay(110L)
                cardGlideY.animateTo(220f, tween(240, easing = PaperMotionSpecs.EnvelopeSlideEase))
            }
        } else if (isOpen) {
            sealCracked = true
            sound.playWaxCrack()
            if (reducedMotion) {
                leftAngle.snapTo(-168f)
                rightAngle.snapTo(168f)
            } else {
                sound.playPaperFold()
                // 4 tiny wax flecks scatter & fade over 180ms
                launch { fleckProgress.animateTo(1f, tween(180)) }
                launch {
                    leftAngle.animateTo(-168f, PaperMotionSpecs.FlapHingeSpring)
                }
                delay(40L) // Staggered human pacing
                launch {
                    rightAngle.animateTo(168f, PaperMotionSpecs.FlapHingeSpring)
                }
            }
        }
    }

    val openProgress = (leftAngle.value / -168f).coerceIn(0f, 1f)
    val showCoverOverlay = !isOpen || isClosing || openProgress < 0.96f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = cardGlideY.value
                alpha = (1f - (cardGlideY.value / 240f)).coerceIn(0f, 1f)
            }
    ) {
        // Center Interior Sheet: Cotton Ivory deckled lined writing paper
        val sheetShape = DeckledEdgeShape(seed = 14, roughnessDp = 2.dp, segmentDp = 14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .paperElevationShadow(elevationDp = 6.dp, shape = sheetShape)
                .clip(sheetShape)
                .background(colors.cardstockPrimary)
                .paperFiberGrain()
                .drawBehind {
                    // Subtle warm sepia left margin rule
                    drawLine(
                        color = colors.dustyRose.copy(alpha = if (colors.isDark) 0.20f else 0.30f),
                        start = Offset(22.dp.toPx(), 16.dp.toPx()),
                        end = Offset(22.dp.toPx(), size.height - 16.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                    // Delicate ruled writing lines
                    val spacing = 28.dp.toPx()
                    var y = spacing * 1.8f
                    while (y < size.height - 18.dp.toPx()) {
                        drawLine(
                            color = colors.ruledLine,
                            start = Offset(14.dp.toPx(), y),
                            end = Offset(size.width - 14.dp.toPx(), y),
                            strokeWidth = 0.9.dp.toPx()
                        )
                        y += spacing
                    }
                }
                .border(1.dp, colors.sageLeaf.copy(alpha = 0.5f), sheetShape)
        ) {
            // Faint pressed fern corner flourish
            PressedBotanical(
                kind = BotanicalKind.FernFrond,
                size = 76.dp,
                tint = colors.sageLeafDeep.copy(alpha = 0.22f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 12.dp, y = 10.dp)
                    .rotate(-28f)
            )
            interiorContent()
        }

        // Twin 3D Gatefold Flaps Overlay (visible while closed, opening, or folding shut)
        if (showCoverOverlay) {
            val coverAlpha = if (reducedMotion && isOpen && !isClosing) {
                0f
            } else if (isOpen && !isClosing) {
                (1f - ((openProgress - 0.55f) / 0.41f)).coerceIn(0f, 1f)
            } else {
                1f
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(5f)
                    .graphicsLayer { alpha = coverAlpha }
            ) {
                // Left Sage Leaf Flap hinged at left edge
                val leftPastMid = !reducedMotion && leftAngle.value < -90f
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.5f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            this.cameraDistance = cameraDistance
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            rotationY = if (reducedMotion) 0f else leftAngle.value
                        }
                ) {
                    if (!leftPastMid) {
                        GatefoldFlapExterior(
                            isLeft = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .foldCreaseOverlay(progress = openProgress, isVertical = true, isValley = true)
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = -1f }) {
                            GatefoldFlapInnerLiner(modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                // Right Sage Leaf Flap hinged at right edge
                val rightPastMid = !reducedMotion && rightAngle.value > 90f
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.5f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            this.cameraDistance = cameraDistance
                            transformOrigin = TransformOrigin(1f, 0.5f)
                            rotationY = if (reducedMotion) 0f else rightAngle.value
                        }
                ) {
                    if (!rightPastMid) {
                        GatefoldFlapExterior(
                            isLeft = false,
                            modifier = Modifier
                                .fillMaxSize()
                                .foldCreaseOverlay(progress = openProgress, isVertical = true, isValley = true)
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().graphicsLayer { scaleX = -1f }) {
                            GatefoldFlapInnerLiner(modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                // Central Wax Seal + 4 drifting wax flecks while closed/cracking
                if (!isOpen && !isClosing) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            // 4 drifting wax flecks over 180ms
                            if (fleckProgress.value > 0.01f && !reducedMotion) {
                                Canvas(Modifier.size(120.dp)) {
                                    val c = Offset(size.width / 2f, size.height / 2f)
                                    val dirs = listOf(
                                        Offset(-1f, -0.8f),
                                        Offset(1f, -0.6f),
                                        Offset(-0.7f, 1f),
                                        Offset(0.9f, 0.9f)
                                    )
                                    dirs.forEach { d ->
                                        drawCircle(
                                            color = colors.waxBotanicalSage.copy(alpha = (1f - fleckProgress.value).coerceIn(0f, 1f)),
                                            radius = 3.2.dp.toPx(),
                                            center = c + d * (34.dp.toPx() + fleckProgress.value * 26.dp.toPx())
                                        )
                                    }
                                }
                            }
                            WaxSealButton(
                                sealColor = colors.waxBotanicalSage,
                                icon = Icons.Outlined.Eco,
                                contentDescription = "Tap seal to unfold Pause & Check card",
                                size = 78.dp,
                                isCracked = sealCracked,
                                tilt = tilt,
                                hapticsEnabled = hapticsEnabled,
                                onClick = {
                                    if (!sealCracked) {
                                        sealCracked = true
                                        onOpenRequested()
                                    }
                                },
                                modifier = Modifier.testTag("ex1_wax_seal")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.cardstockPrimary.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, colors.hairline)
                        ) {
                            Text(
                                text = "Tap the wax seal to unfold",
                                style = typo.bodyUi.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                color = colors.inkPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Fresh circular date stamp pressed onto front when folding shut
                if (isClosing && closeStampScale.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                scaleX = closeStampScale.value
                                scaleY = closeStampScale.value
                                rotationZ = -8f
                            }
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(colors.cardstockPrimary.copy(alpha = 0.90f))
                            .border(2.dp, colors.waxBotanicalSage.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("SAVED", style = typo.stampMono.copy(fontSize = 10.sp), color = colors.waxBotanicalSage)
                            Text(dateLabel, style = typo.stampMono.copy(fontSize = 11.sp), color = colors.inkPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GatefoldFlapExterior(
    isLeft: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val shape = if (isLeft) RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
    else RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (isLeft) colors.sageLeaf else colors.sageLeaf.copy(alpha = 0.93f))
            .paperFiberGrain()
            .border(1.dp, colors.sageLeafDeep.copy(alpha = 0.42f), shape)
    ) {
        if (isLeft) {
            // Subtle pressed eucalyptus shadow on lower-left flap corner
            PressedBotanical(
                kind = BotanicalKind.Eucalyptus,
                size = 86.dp,
                tint = colors.sageLeafDeep.copy(alpha = 0.34f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 10.dp)
                    .rotate(18f)
            )
            Text(
                text = "Pause\n&",
                style = typo.displayTitle.copy(fontSize = 28.sp, lineHeight = 32.sp),
                color = Color(0xFFFAF6F0).copy(alpha = 0.92f),
                textAlign = TextAlign.End,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, end = 12.dp)
            )
        } else {
            Text(
                text = "\nCheck",
                style = typo.displayTitle.copy(fontSize = 28.sp, lineHeight = 32.sp),
                color = Color(0xFFFAF6F0).copy(alpha = 0.92f),
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 56.dp, start = 12.dp)
            )
        }
    }
}

@Composable
private fun GatefoldFlapInnerLiner(modifier: Modifier = Modifier) {
    val colors = PaperStudio.colors
    Box(
        modifier = modifier
            .background(colors.sageLeaf.copy(alpha = if (colors.isDark) 0.25f else 0.20f))
            .paperFiberGrain()
            .padding(8.dp)
            .border(1.dp, colors.sageLeafDeep.copy(alpha = 0.45f))
            .padding(4.dp)
            .border(0.6.dp, colors.sageLeafDeep.copy(alpha = 0.30f))
    )
}

/**
 * Curled top-right dog-ear corner flap revealing the built-in example inside a mini washi-taped slip.
 */
@Composable
fun DogEarExampleFlap(
    expanded: Boolean,
    onToggle: () -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    val peelRot by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (reducedMotion) tween(200) else PaperMotionSpecs.FlapHingeSpring,
        label = "dog_ear_peel"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Box(
                modifier = Modifier
                    .testTag("ex1_example_dogear")
                    .minimumInteractiveComponentSize()
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(1f, 0f)
                        rotationX = if (reducedMotion) 0f else peelRot * 14f
                        rotationY = if (reducedMotion) 0f else -peelRot * 10f
                    }
                    .paperElevationShadow(elevationDp = if (expanded) 4.dp else 2.dp, shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 12.dp, topEnd = 12.dp, bottomEnd = 4.dp))
                    .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 12.dp, topEnd = 12.dp, bottomEnd = 4.dp))
                    .background(colors.cardstockSecondary)
                    .border(1.dp, colors.antiqueBrass.copy(alpha = 0.55f), RoundedCornerShape(topStart = 4.dp, bottomStart = 12.dp, topEnd = 12.dp, bottomEnd = 4.dp))
                    .clickable(role = Role.Button) {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onToggle()
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(
                    text = if (expanded) "Tuck Example ✕" else "Example ↴",
                    style = typo.stampMono.copy(fontSize = 10.sp),
                    color = colors.brassShadow
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(spring(dampingRatio = 0.78f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardstockSecondary,
                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .paperElevationShadow(2.dp, shape = RoundedCornerShape(12.dp))
                        .paperFiberGrain()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        content()
                    }
                }
                WashiTapeStrip(
                    color = colors.sageLeaf,
                    rotationDegrees = -4f,
                    width = 46.dp,
                    height = 12.dp,
                    modifier = Modifier.align(Alignment.TopCenter).offset(y = (-5).dp)
                )
            }
        }
    }
}

/**
 * Signature Exercise 1 interaction: notched cardstock sleeve with a protruding die-cut
 * brass pull-tab handle that physically slides out the Alternative Thought card strip.
 * Includes damped drag friction, rhythmic haptics every ~15%, >=85% snap open, and tap fallback.
 */
@Composable
fun BrassPullTabSleeve(
    isRevealed: Boolean,
    onRevealed: () -> Unit,
    tilt: TiltOffset,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    revealedContent: @Composable () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current

    var trackWidthPx by remember { mutableIntStateOf(1) }
    var dragFraction by remember { mutableFloatStateOf(if (isRevealed) 1f else 0f) }
    var lastHapticBucket by remember { mutableIntStateOf(0) }

    val thumbWidthDp = 52.dp
    val thumbWidthPx = with(LocalDensity.current) { thumbWidthDp.toPx() }
    val usablePx = (trackWidthPx - thumbWidthPx).coerceAtLeast(1f)

    val animatedFrac by animateFloatAsState(
        targetValue = if (isRevealed) 1f else dragFraction,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 200f),
        label = "pull_sleeve_frac"
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Notched cardstock sleeve track
        Box(
            modifier = Modifier
                .testTag("ex1_pull_tab")
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (isRevealed) colors.sageLeaf.copy(alpha = 0.25f) else colors.cardstockSecondary)
                .border(
                    width = 1.dp,
                    color = if (isRevealed) colors.sageLeafDeep.copy(alpha = 0.65f) else colors.hairline,
                    shape = RoundedCornerShape(14.dp)
                )
                .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                .clickable(enabled = !isRevealed) {
                    PaperHaptics.claspClick(view, hapticsEnabled)
                    dragFraction = 1f
                    onRevealed()
                }
                .pointerInput(isRevealed, reducedMotion) {
                    if (isRevealed || reducedMotion) return@pointerInput
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val damped = dragAmount * 0.88f
                            val next = (dragFraction + damped / usablePx).coerceIn(0f, 1f)
                            val bucket = (next / 0.15f).toInt()
                            if (bucket != lastHapticBucket) {
                                lastHapticBucket = bucket
                                PaperHaptics.softTick(view, hapticsEnabled)
                            }
                            dragFraction = next
                            if (next >= 0.85f) {
                                PaperHaptics.claspClick(view, hapticsEnabled)
                                dragFraction = 1f
                                onRevealed()
                            }
                        },
                        onDragEnd = {
                            if (dragFraction < 0.85f) {
                                dragFraction = 0f
                                lastHapticBucket = 0
                            }
                        }
                    )
                }
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = if (isRevealed) "A steadier view unfolded" else "Slide for a steadier view →",
                style = typo.bodyUi.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                color = if (isRevealed) colors.inkPrimary else colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 52.dp)
            )

            // Protruding die-cut brass pull-tab handle with reactive foil shimmer
            Box(
                modifier = Modifier
                    .offset { IntOffset((animatedFrac * usablePx).roundToInt(), 0) }
                    .size(width = thumbWidthDp, height = 46.dp)
                    .paperElevationShadow(3.dp, shape = RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colors.brassHighlight, colors.antiqueBrass, colors.brassShadow)
                        )
                    )
                    .foilShimmer(tilt.x, tilt.y, highlightColor = colors.brassHighlight, enabled = !reducedMotion)
                    .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (isRevealed) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color(0xFFFAF6F0), modifier = Modifier.size(20.dp))
                } else {
                    Text("→", color = Color(0xFFFAF6F0), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }

        // Hidden ivory card strip sliding gently out beneath the sleeve
        AnimatedVisibility(
            visible = isRevealed,
            enter = expandVertically(spring(dampingRatio = 0.78f)) + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                revealedContent()
                // Embossed keepsake footer stamp
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.sageLeaf.copy(alpha = if (colors.isDark) 0.16f else 0.18f),
                    border = BorderStroke(1.dp, colors.sageLeafDeep.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "“The objective isn't forced positivity. It's realistic thinking.”",
                        style = typo.handwrittenAccent.copy(fontSize = 20.sp),
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}
