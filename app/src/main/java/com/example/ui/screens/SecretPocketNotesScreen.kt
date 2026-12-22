package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldSettings
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.DeckledEdgeShape
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.WaxSealButton
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SecretPocketNotesScreen(
    settings: PaperfoldSettings,
    notes: List<KeepsakeNoteEntity>,
    cycleState: CycleState = CycleState(),
    onUnlockNote: (KeepsakeNoteEntity) -> Unit,
    onBack: () -> Unit,
    onReplayStartupCard: () -> Unit = {}
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAppResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isAppResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isAppResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var openedNote by remember { mutableStateOf<KeepsakeNoteEntity?>(null) }

    BackHandler {
        if (openedNote != null) openedNote = null else onBack()
    }

    val animatePetals = openedNote != null && !reducedMotion && isAppResumed
    val drift = if (!animatePetals) 0f else {
        val inf = rememberInfiniteTransition(label = "secret_petals")
        val v by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
            label = "secret_petal_y"
        )
        v
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 7 softly drifting translucent rose & antique-gold paper petals when a keepsake note is open
        if (animatePetals) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val xFracs = listOf(0.10f, 0.24f, 0.39f, 0.54f, 0.69f, 0.82f, 0.91f)
                xFracs.forEachIndexed { i, xFrac ->
                    val yFrac = (drift + i * 0.16f) % 1f
                    val sway = sin(yFrac * PI * 2.0 + i * 1.3).toFloat() * 16.dp.toPx()
                    val px = size.width * xFrac + sway
                    val py = yFrac * size.height
                    val tint = if (i % 2 == 0) colors.dustyRose else colors.antiqueBrass
                    val alpha = (0.30f * (1f - yFrac * 0.45f)).coerceIn(0.08f, 0.32f)
                    rotate(degrees = yFrac * 180f + i * 40f, pivot = Offset(px, py)) {
                        drawOval(
                            color = tint.copy(alpha = alpha),
                            topLeft = Offset(px - 7.dp.toPx(), py - 4.dp.toPx()),
                            size = Size(14.dp.toPx(), 8.dp.toPx())
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { if (openedNote != null) openedNote = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.inkPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RubberInkStamp(text = "Sealed for you", inkColor = colors.antiqueBrass, rotationDegrees = 0f)
                    Spacer(Modifier.height(3.dp))
                    Text("Secret Pocket Notes", style = typo.cardCover, color = colors.inkPrimary)
                }
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = openedNote,
                transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                label = "secret_note_open",
                modifier = Modifier.fillMaxWidth().widthIn(max = 580.dp)
            ) { note ->
                if (note == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "Four little offline letters, tucked gently behind a brass ribbon.",
                            style = typo.handwrittenAccent.copy(fontSize = 21.sp),
                            color = colors.inkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        notes.forEach { entry ->
                            val accent = when (entry.cardStyle) {
                                "sage" -> colors.sageLeafDeep
                                "slate" -> colors.dustySlateDeep
                                "terracotta" -> colors.terracottaDeep
                                else -> colors.dustyRoseDeep
                            }
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .paperElevationShadow(elevationDp = 4.dp, shape = RoundedCornerShape(16.dp))
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.cardstockPrimary)
                                        .paperFiberGrain(seed = 800 + entry.id.toInt())
                                        .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                                        .stitchedBorder(
                                            color = accent.copy(alpha = 0.28f),
                                            insetDp = 7.dp,
                                            cornerRadiusDp = 11.dp,
                                            strokeWidthDp = 1.dp
                                        )
                                        .testTag("secret_note_${entry.id}")
                                        .clickable {
                                            PaperHaptics.waxCrack(view, settings.hapticsEnabled)
                                            sound.playWaxCrack()
                                            onUnlockNote(entry)
                                            openedNote = entry
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        WaxSealButton(
                                            sealColor = accent,
                                            icon = Icons.Rounded.Favorite,
                                            contentDescription = "Open ${entry.triggerTitle}",
                                            isCracked = entry.isUnlocked,
                                            size = 52.dp,
                                            onClick = {
                                                PaperHaptics.waxCrack(view, settings.hapticsEnabled)
                                                sound.playWaxCrack()
                                                onUnlockNote(entry)
                                                openedNote = entry
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            val matchesSeason = cycleState.isEnabled &&
                                                cycleState.season != CycleSeason.CLASSIC &&
                                                entry.preferredSeason == cycleState.season.name
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RubberInkStamp(
                                                    text = if (entry.isUnlocked) "Opened" else "Unopened",
                                                    inkColor = if (entry.isUnlocked) colors.inkMuted else accent,
                                                    rotationDegrees = 0f
                                                )
                                                if (matchesSeason) {
                                                    Text(
                                                        text = "For today's season",
                                                        style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.5.sp),
                                                        color = colors.antiqueBrass,
                                                        modifier = Modifier.testTag("secret_note_season_whisper_${entry.id}")
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = entry.triggerTitle,
                                                style = typo.bodyWarm.copy(fontSize = 15.5.sp),
                                                color = colors.inkPrimary
                                            )
                                        }
                                    }
                                }
                                WashiTapeStrip(
                                    color = accent.copy(alpha = 0.7f),
                                    rotationDegrees = if (entry.id % 2L == 0L) 5f else -5f,
                                    width = 44.dp,
                                    height = 12.dp,
                                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = (-5).dp)
                                )
                            }
                        }
                    }
                } else {
                    val accent = when (note.cardStyle) {
                        "sage" -> colors.sageLeafDeep
                        "slate" -> colors.dustySlateDeep
                        "terracotta" -> colors.terracottaDeep
                        else -> colors.dustyRoseDeep
                    }
                    val deckledShape = remember { DeckledEdgeShape(seed = 19, roughnessDp = 2.6.dp, segmentDp = 12.dp) }
                    val popUp = remember(note.id) { Animatable(if (reducedMotion) 1f else 0f) }
                    LaunchedEffect(note.id) {
                        if (!reducedMotion) {
                            popUp.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 160f))
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .paperElevationShadow(elevationDp = 8.dp, shape = deckledShape)
                            .clip(deckledShape)
                            .background(colors.cardstockPrimary)
                            .paperFiberGrain(seed = 919)
                            .border(1.2.dp, accent.copy(alpha = 0.52f), deckledShape)
                    ) {
                        Column(
                            modifier = Modifier.padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RubberInkStamp(text = note.triggerTitle, inkColor = accent, rotationDegrees = -1f)
                                IconButton(onClick = { openedNote = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close letter", tint = colors.inkSecondary)
                                }
                            }

                            // Layered origami heart / blooming wildflower popping cleanly upward
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .graphicsLayer {
                                        this.cameraDistance = cameraDistance
                                        if (!reducedMotion) {
                                            scaleX = 0.72f + popUp.value * 0.28f
                                            scaleY = 0.72f + popUp.value * 0.28f
                                            rotationX = (1f - popUp.value) * 58f
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (note.cardStyle == "sage" || note.cardStyle == "terracotta") {
                                    PressedBotanical(
                                        kind = if (note.cardStyle == "sage") BotanicalKind.Eucalyptus else BotanicalKind.Chamomile,
                                        size = 76.dp,
                                        tint = accent
                                    )
                                } else {
                                    // Layered origami paper heart
                                    Canvas(modifier = Modifier.size(78.dp)) {
                                        val w = size.width
                                        val h = size.height
                                        val heart = Path().apply {
                                            moveTo(w * 0.5f, h * 0.86f)
                                            cubicTo(w * 0.12f, h * 0.62f, w * 0.08f, h * 0.22f, w * 0.34f, h * 0.18f)
                                            cubicTo(w * 0.44f, h * 0.16f, w * 0.48f, h * 0.26f, w * 0.5f, h * 0.32f)
                                            cubicTo(w * 0.52f, h * 0.26f, w * 0.56f, h * 0.16f, w * 0.66f, h * 0.18f)
                                            cubicTo(w * 0.92f, h * 0.22f, w * 0.88f, h * 0.62f, w * 0.5f, h * 0.86f)
                                            close()
                                        }
                                        drawPath(heart, color = accent.copy(alpha = 0.25f))
                                        drawPath(heart, color = accent, style = Stroke(width = 1.6.dp.toPx()))
                                        // Center origami crease highlight
                                        drawLine(
                                            color = Color.White.copy(alpha = 0.65f),
                                            start = Offset(w * 0.5f, h * 0.34f),
                                            end = Offset(w * 0.5f, h * 0.84f),
                                            strokeWidth = 1.3.dp.toPx()
                                        )
                                    }
                                }
                            }

                            Text(
                                text = note.body,
                                style = typo.handwrittenAccent.copy(fontSize = 26.sp, lineHeight = 35.sp),
                                color = colors.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Always yours.",
                                style = typo.handwrittenAccent.copy(fontSize = 21.sp),
                                color = accent
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Replay opening card",
                style = typo.stampMono.copy(fontSize = 10.sp, letterSpacing = 1.6.sp),
                color = colors.antiqueBrass,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, colors.antiqueBrass.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .testTag("secret_replay_card_button")
                    .clickable {
                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                        onReplayStartupCard()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            )

            Spacer(Modifier.height(28.dp))
        }
    }
}
