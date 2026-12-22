package com.example.ui.cards

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperfoldSettings
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.TornSlipShape
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.PaperStudioTheme
import com.example.ui.theme.paperDeskBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

private val QUICK_SNAP_PHRASES = listOf(
    "Nee poda",
    "Leave me alone",
    "Ugh, stop",
    "Not today",
    "Too much"
)

private enum class ReleaseMode { CRUMPLE_TOSS, FLOAT_AWAY }

/**
 * Zero-typing, zero-analysis, zero-storage cathartic paper release card.
 *
 * STRICT PRIVACY: Vent text lives strictly in local Compose memory (`remember`) and is wiped
 * immediately on release. Nothing is ever passed to ViewModels, Room, DataStore, or logs.
 * The keyboard never opens automatically.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrumpleTossCardScreen(
    settings: PaperfoldSettings,
    onBack: () -> Unit,
    onTakeBreather: () -> Unit
) {
    BackHandler { onBack() }

    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val context = LocalContext.current
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    // Ephemeral in-memory only — NEVER persisted anywhere.
    var ventText by remember { mutableStateOf("") }
    var releaseMode by remember { mutableStateOf(ReleaseMode.CRUMPLE_TOSS) }
    var crumpleStage by remember { mutableIntStateOf(0) } // 0 = flat, 1..3 = progressively crumpled
    var isReleasing by remember { mutableStateOf(false) }
    var isReleased by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val launchProgress = remember { Animatable(0f) }
    val paperShape = remember { TornSlipShape(seed = 29, tearAmplitudeDp = 4.2.dp, stepDp = 8.dp) }

    fun resetFreshScrap() {
        ventText = ""
        crumpleStage = 0
        isReleasing = false
        isReleased = false
        dragX = 0f
        dragY = 0f
        scope.launch { launchProgress.snapTo(0f) }
        PaperHaptics.softTick(view, settings.hapticsEnabled)
    }

    fun triggerRelease() {
        if (isReleasing || isReleased) return
        focusManager.clearFocus()
        isReleasing = true

        scope.launch {
            if (reducedMotion) {
                PaperHaptics.softTick(view, settings.hapticsEnabled)
                launchProgress.animateTo(1f, tween(280, easing = EaseInOutSine))
                ventText = ""
                isReleased = true
                isReleasing = false
                return@launch
            }

            if (releaseMode == ReleaseMode.CRUMPLE_TOSS) {
                // 3 crisp staggered crumple polygon stages + delicate paper-crumple micro-haptics
                PaperHaptics.crumpleBurst(context, settings.hapticsEnabled)
                sound.playPaperTear(volume = 0.56f)
                crumpleStage = 1
                delay(90L)
                crumpleStage = 2
                delay(95L)
                crumpleStage = 3
                delay(110L)
                PaperHaptics.paperTear(view, settings.hapticsEnabled)
                launchProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            } else {
                // Gentle "Float Away" folded scrap gliding softly upward
                PaperHaptics.softTick(view, settings.hapticsEnabled)
                sound.playBreathOut(volume = 0.28f)
                crumpleStage = 1
                delay(140L)
                launchProgress.animateTo(1f, tween(820, easing = EaseInOutSine))
            }

            // Immediately wipe ephemeral vent text from memory
            ventText = ""
            isReleased = true
            isReleasing = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("crumple_toss_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Quiet Header
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    ventText = ""
                    onBack()
                },
                modifier = Modifier.testTag("crumple_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Desk", tint = colors.inkPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RubberInkStamp(
                    text = "Quick Release · Nothing Saved",
                    inkColor = colors.terracottaDeep,
                    rotationDegrees = -0.8f
                )
                Spacer(Modifier.height(2.dp))
                Text("Crumple & Toss", style = typo.cardCover, color = colors.inkPrimary)
            }
            Spacer(Modifier.size(48.dp))
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Don't want to analyze it? Just toss it.",
            style = typo.handwrittenAccent.copy(fontSize = 23.sp),
            color = colors.inkSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(14.dp))

        // Mode selector: Crumple & Toss vs gentle Float Away
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.cardstockSecondary.copy(alpha = 0.72f))
                .border(0.8.dp, colors.hairline, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReleaseModeChip(
                label = "Crumple & Toss",
                selected = releaseMode == ReleaseMode.CRUMPLE_TOSS,
                icon = Icons.Outlined.DeleteSweep,
                onClick = {
                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                    releaseMode = ReleaseMode.CRUMPLE_TOSS
                },
                modifier = Modifier.weight(1f).testTag("crumple_mode_toss")
            )
            ReleaseModeChip(
                label = "Float Away",
                selected = releaseMode == ReleaseMode.FLOAT_AWAY,
                icon = Icons.Outlined.Air,
                onClick = {
                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                    releaseMode = ReleaseMode.FLOAT_AWAY
                },
                modifier = Modifier.weight(1f).testTag("crumple_mode_float")
            )
        }

        Spacer(Modifier.height(18.dp))

        AnimatedContent(
            targetState = isReleased,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
            label = "crumple_state",
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)
        ) { released ->
            if (!released) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Interactive torn scrap sheet resting on the desk
                    val p = launchProgress.value
                    val stageScale = when (crumpleStage) {
                        1 -> 0.86f
                        2 -> 0.64f
                        3 -> 0.42f
                        else -> 1f
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .pointerInput(isReleasing, releaseMode) {
                                if (isReleasing) return@pointerInput
                                detectDragGestures(
                                    onDragEnd = {
                                        if (abs(dragY) > 72f || abs(dragX) > 100f) {
                                            triggerRelease()
                                        } else {
                                            dragX = 0f
                                            dragY = 0f
                                        }
                                    },
                                    onDragCancel = {
                                        dragX = 0f
                                        dragY = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragX += amount.x * 0.6f
                                        dragY += amount.y * 0.6f
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (crumpleStage == 0) {
                            // Fresh flat torn ruled notebook paper scrap
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(198.dp)
                                    .graphicsLayer {
                                        translationX = dragX
                                        translationY = dragY - (if (reducedMotion) 0f else p * 28f)
                                        rotationZ = (dragX * 0.04f).coerceIn(-12f, 12f) - 1.2f
                                        alpha = 1f - p
                                    }
                                    .paperElevationShadow(elevationDp = 6.dp, shape = paperShape)
                                    .clip(paperShape)
                                    .background(colors.cardstockPrimary)
                                    .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha * 1.15f, seed = 521)
                                    .border(1.dp, colors.hairline, paperShape)
                            ) {
                                // Subtle ruled lines & faint rose margin rule
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val marginX = 34.dp.toPx()
                                    drawLine(
                                        color = colors.dustyRose.copy(alpha = 0.45f),
                                        start = Offset(marginX, 0f),
                                        end = Offset(marginX, size.height),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    val lineSpacing = 28.dp.toPx()
                                    var y = 38.dp.toPx()
                                    while (y < size.height - 14.dp.toPx()) {
                                        drawLine(
                                            color = colors.ruledLine,
                                            start = Offset(10.dp.toPx(), y),
                                            end = Offset(size.width - 10.dp.toPx(), y),
                                            strokeWidth = 1.dp.toPx()
                                        )
                                        y += lineSpacing
                                    }
                                }

                                // Optional messy scribble area (never auto-focused)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(start = 44.dp, end = 20.dp, top = 26.dp, bottom = 24.dp),
                                    contentAlignment = Alignment.TopStart
                                ) {
                                    if (ventText.isEmpty()) {
                                        Text(
                                            text = "Tap a quick phrase below — or scribble whatever you want here.\nIt disappears completely when tossed.",
                                            style = typo.handwrittenAccent.copy(fontSize = 20.sp, lineHeight = 28.sp),
                                            color = colors.inkMuted.copy(alpha = 0.72f)
                                        )
                                    }
                                    BasicTextField(
                                        value = ventText,
                                        onValueChange = { ventText = it },
                                        textStyle = typo.handwrittenAccent.copy(
                                            fontSize = 24.sp,
                                            lineHeight = 28.sp,
                                            color = colors.inkPrimary
                                        ),
                                        cursorBrush = SolidColor(colors.terracottaDeep),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .testTag("crumple_vent_input")
                                    )
                                }
                            }
                        } else {
                            // 3-stage organic crumpled paper ball / gentle folded float-away scrap
                            Canvas(
                                modifier = Modifier
                                    .size(200.dp)
                                    .graphicsLayer {
                                        if (releaseMode == ReleaseMode.CRUMPLE_TOSS) {
                                            translationX = dragX + p * 220.dp.toPx()
                                            translationY = dragY - p * 310.dp.toPx() + (p * p * 120.dp.toPx())
                                            rotationZ = p * 320f + crumpleStage * 18f
                                            val s = stageScale * (1f - p * 0.72f)
                                            scaleX = s
                                            scaleY = s
                                        } else {
                                            translationX = sin(p * Math.PI * 2.0).toFloat() * 24.dp.toPx()
                                            translationY = -p * 260.dp.toPx()
                                            rotationZ = sin(p * Math.PI * 2.0).toFloat() * 14f
                                            val s = 0.92f - p * 0.25f
                                            scaleX = s
                                            scaleY = s
                                        }
                                        alpha = (1f - p * 1.05f).coerceIn(0f, 1f)
                                    }
                            ) {
                                if (releaseMode == ReleaseMode.FLOAT_AWAY) {
                                    // Soft folded paper boat/cloud silhouette drifting upward
                                    val w = size.width
                                    val h = size.height
                                    val boat = Path().apply {
                                        moveTo(w * 0.14f, h * 0.56f)
                                        lineTo(w * 0.50f, h * 0.24f)
                                        lineTo(w * 0.86f, h * 0.56f)
                                        lineTo(w * 0.70f, h * 0.74f)
                                        lineTo(w * 0.30f, h * 0.74f)
                                        close()
                                    }
                                    drawPath(boat, colors.cardstockPrimary)
                                    drawPath(boat, colors.dustySlate.copy(alpha = 0.55f), style = Stroke(1.4.dp.toPx()))
                                    drawLine(
                                        color = colors.dustySlate.copy(alpha = 0.4f),
                                        start = Offset(w * 0.50f, h * 0.24f),
                                        end = Offset(w * 0.50f, h * 0.74f),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                } else {
                                    drawCrumpledPaperStage(
                                        stage = crumpleStage,
                                        paperBase = colors.cardstockPrimary,
                                        paperShade = lerp(colors.cardstockPrimary, colors.shadowUmber, 0.14f),
                                        creaseColor = colors.inkMuted.copy(alpha = 0.50f),
                                        shadowColor = colors.shadowUmber.copy(alpha = 0.24f)
                                    )
                                }
                            }
                        }
                    }

                    // Zero-Typing Quick-Snap Chips
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ONE-TAP SNAP PHRASES",
                            style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 1.5.sp),
                            color = colors.inkMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QUICK_SNAP_PHRASES.forEachIndexed { idx, phrase ->
                                val rot = listOf(-2.0f, 1.4f, -1.1f, 1.8f, -1.4f)[idx % 5]
                                val selected = ventText.trim() == phrase
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("crumple_snap_$idx")
                                        .clickable {
                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                            ventText = phrase
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    RubberInkStamp(
                                        text = phrase,
                                        inkColor = if (selected) colors.waxOxbloodRose else colors.terracottaDeep,
                                        rotationDegrees = rot,
                                        pressed = selected,
                                        modifier = Modifier.background(
                                            if (selected) colors.dustyRose.copy(alpha = 0.22f) else colors.cardstockSecondary.copy(alpha = 0.55f),
                                            RoundedCornerShape(4.dp)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Button(
                        onClick = ::triggerRelease,
                        enabled = !isReleasing,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (releaseMode == ReleaseMode.CRUMPLE_TOSS) colors.terracottaDeep else colors.dustySlateDeep,
                            contentColor = Color(0xFFFAF6F0)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("crumple_toss_action_button")
                    ) {
                        Icon(
                            imageVector = if (releaseMode == ReleaseMode.CRUMPLE_TOSS) Icons.Outlined.DeleteSweep else Icons.Outlined.Air,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (releaseMode == ReleaseMode.CRUMPLE_TOSS) "Crumple & Toss" else "Let It Float Away",
                            style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp)
                        )
                    }
                    Text(
                        text = "Tip: you can also flick the paper upward or sideways.",
                        style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkMuted
                    )
                }
            } else {
                // Calm zero-judgment completion state
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardstockPrimary,
                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .paperElevationShadow(elevationDp = 4.dp, shape = RoundedCornerShape(18.dp))
                        .paperFiberGrain()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        RubberInkStamp(
                            text = if (releaseMode == ReleaseMode.CRUMPLE_TOSS) "Tossed · Nothing kept" else "Floated away · Nothing kept",
                            inkColor = colors.sageLeafDeep,
                            rotationDegrees = -1f
                        )
                        Text(
                            text = "Tossed. Nothing kept. Breathe.",
                            style = typo.displayTitle.copy(fontSize = 27.sp, lineHeight = 32.sp),
                            color = colors.inkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "No lesson. No log. Just a little more breathing room.",
                            style = typo.handwrittenAccent.copy(fontSize = 21.sp),
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = ::resetFreshScrap,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.terracottaDeep.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("crumple_toss_another_button")
                            ) {
                                Text("Toss another", color = colors.inkPrimary)
                            }
                            Button(
                                onClick = onTakeBreather,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.dustyRoseDeep,
                                    contentColor = Color(0xFFFAF6F0)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("crumple_take_breather_button")
                            ) {
                                Icon(Icons.Outlined.Spa, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Take a breather", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ReleaseModeChip(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) colors.cardstockPrimary else Color.Transparent,
        border = if (selected) BorderStroke(0.8.dp, colors.antiqueBrass.copy(alpha = 0.55f)) else null,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) colors.inkPrimary else colors.inkMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = typo.bodyUi.copy(
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) colors.inkPrimary else colors.inkMuted,
                maxLines = 1
            )
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrumpledPaperStage(
    stage: Int,
    paperBase: Color,
    paperShade: Color,
    creaseColor: Color,
    shadowColor: Color
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.minDimension * when (stage) {
        1 -> 0.44f
        2 -> 0.38f
        else -> 0.34f
    }

    val offsets = when (stage) {
        1 -> listOf(
            Offset(-0.92f, -0.78f), Offset(0.15f, -0.96f), Offset(0.95f, -0.62f),
            Offset(0.84f, 0.25f), Offset(0.68f, 0.90f), Offset(-0.18f, 0.86f),
            Offset(-0.88f, 0.64f), Offset(-0.96f, -0.10f)
        )
        2 -> listOf(
            Offset(-0.78f, -0.90f), Offset(0.28f, -0.82f), Offset(0.94f, -0.35f),
            Offset(0.76f, 0.56f), Offset(0.12f, 0.96f), Offset(-0.62f, 0.78f),
            Offset(-0.96f, 0.14f), Offset(-0.72f, -0.42f)
        )
        else -> listOf(
            Offset(-0.56f, -0.88f), Offset(0.32f, -0.94f), Offset(0.88f, -0.44f),
            Offset(0.92f, 0.32f), Offset(0.40f, 0.90f), Offset(-0.42f, 0.86f),
            Offset(-0.90f, 0.36f), Offset(-0.84f, -0.34f)
        )
    }

    val blob = Path().apply {
        offsets.forEachIndexed { i, o ->
            val px = cx + o.x * r
            val py = cy + o.y * r
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }

    // Soft contact shadow
    val shadow = Path().apply {
        offsets.forEachIndexed { i, o ->
            val px = cx + o.x * r + 6.dp.toPx()
            val py = cy + o.y * r + 9.dp.toPx()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(shadow, shadowColor)
    drawPath(blob, paperBase)

    // Shaded inner origami crush facets
    val facet1 = Path().apply {
        moveTo(cx, cy)
        lineTo(cx + offsets[1].x * r, cy + offsets[1].y * r)
        lineTo(cx + offsets[3].x * r, cy + offsets[3].y * r)
        close()
    }
    val facet2 = Path().apply {
        moveTo(cx, cy)
        lineTo(cx + offsets[4].x * r, cy + offsets[4].y * r)
        lineTo(cx + offsets[6].x * r, cy + offsets[6].y * r)
        close()
    }
    drawPath(facet1, paperShade)
    drawPath(facet2, lerp(paperBase, paperShade, 0.65f))

    // Crisp random crease fold lines
    drawLine(creaseColor, Offset(cx + offsets[0].x * r, cy + offsets[0].y * r), Offset(cx + offsets[4].x * r, cy + offsets[4].y * r), 1.1.dp.toPx(), StrokeCap.Round)
    drawLine(creaseColor, Offset(cx + offsets[2].x * r, cy + offsets[2].y * r), Offset(cx + offsets[6].x * r, cy + offsets[6].y * r), 1.1.dp.toPx(), StrokeCap.Round)
    drawLine(creaseColor.copy(alpha = 0.6f), Offset(cx + offsets[1].x * r, cy + offsets[1].y * r), Offset(cx + offsets[5].x * r, cy + offsets[5].y * r), 0.9.dp.toPx(), StrokeCap.Round)
    drawPath(blob, creaseColor.copy(alpha = 0.72f), style = Stroke(1.3.dp.toPx()))
}

@Preview(name = "Crumple & Toss — Daylight", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun CrumpleTossDaylightPreview() {
    PaperStudioTheme(darkTheme = false) {
        Box(Modifier.fillMaxSize().paperDeskBackdrop()) {
            CrumpleTossCardScreen(PaperfoldSettings(), {}, {})
        }
    }
}

@Preview(name = "Crumple & Toss — Lamplight", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun CrumpleTossLamplightPreview() {
    PaperStudioTheme(darkTheme = true) {
        Box(Modifier.fillMaxSize().paperDeskBackdrop()) {
            CrumpleTossCardScreen(PaperfoldSettings(), {}, {})
        }
    }
}
