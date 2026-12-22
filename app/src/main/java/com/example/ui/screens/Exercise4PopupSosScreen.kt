package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldSettings
import com.example.data.RegulationSessionEntity
import com.example.data.cycle.CycleState
import com.example.ui.cycle.SeasonalAdaptationHelper
import com.example.ui.AppDestination
import com.example.ui.cards.BrassClaspVaultEnvelope
import com.example.ui.cards.FullScreenSilentNoteDialog
import com.example.ui.cards.OrigamiLotus3D
import com.example.ui.cards.SingleDriftingPetalOverlay
import com.example.ui.cards.UsefulSentencePullOutSlip
import com.example.ui.craft.BrassEyelet
import com.example.ui.craft.RubberInkStamp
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

private const val DEFAULT_CALM_PHRASE =
    "I'm feeling unusually overwhelmed right now. I need some time before discussing this."

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Exercise4PopupSosScreen(
    settings: PaperfoldSettings,
    calmPhrases: List<KeepsakeNoteEntity>,
    cycleState: CycleState = CycleState(),
    onBack: () -> Unit,
    onToast: (String) -> Unit,
    onComplete: (RegulationSessionEntity, AppDestination) -> Unit,
    onOpenCrumpleToss: () -> Unit = {},
    onBeginBreatherAmbience: () -> Unit = {},
    onEndBreatherAmbience: () -> Unit = {}
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val context = LocalContext.current
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Lifecycle awareness: pause breathing loops & haptics immediately when app backgrounds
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

    // Fast opening sequence (< 300ms): soft rose silk veil + bi-fold lotus lift
    val veilProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val openProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var isClosing by remember { mutableStateOf(false) }

    LaunchedEffect(reducedMotion) {
        sound.playPaperFold(volume = 0.65f)
        if (!reducedMotion) {
            launch { veilProgress.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
            launch { openProgress.animateTo(1f, PaperMotionSpecs.FlapHingeSpring) }
        }
    }

    var step by remember { mutableIntStateOf(0) } // 0..4
    val stepTitles = listOf("Pause", "Breathe", "Name", "Hold", "Return")

    val orderedPhrases = remember(calmPhrases, cycleState.isEnabled, cycleState.season, cycleState.isLateLutealPms, settings.autoAdaptDeskAndCards) {
        if (cycleState.isEnabled && settings.autoAdaptDeskAndCards) {
            SeasonalAdaptationHelper.sortCalmPhrasesForSeason(
                phrases = calmPhrases,
                season = cycleState.season,
                isLateLutealPms = cycleState.isLateLutealPms
            )
        } else {
            calmPhrases
        }
    }
    val availablePhrases = remember(orderedPhrases) {
        if (orderedPhrases.isEmpty()) listOf(DEFAULT_CALM_PHRASE)
        else orderedPhrases.map { it.body }
    }
    var phraseIndex by remember { mutableIntStateOf(0) }
    val activePhrase = availablePhrases[phraseIndex.coerceIn(0, availablePhrases.lastIndex)]
    var showFullScreenSlip by remember { mutableStateOf(false) }
    var justCopied by remember { mutableStateOf(false) }

    // Optional session-only gentler exhale (never silently overwrites DataStore rhythm)
    val showGentleExhaleSuggestion = SeasonalAdaptationHelper.shouldSuggestGentleExhale(
        cycleState = cycleState,
        autoAdapt = settings.autoAdaptDeskAndCards
    )
    var useGentleExhale by remember { mutableStateOf(false) }
    val activeInhaleSec = if (useGentleExhale && showGentleExhaleSuggestion) 4 else settings.breathInhaleSec
    val activeHoldSec = if (useGentleExhale && showGentleExhaleSuggestion) 2 else settings.breathHoldSec
    val activeExhaleSec = if (useGentleExhale && showGentleExhaleSuggestion) 7 else settings.breathExhaleSec

    // Breathing engine state synced cleanly with configurable cadence
    var breathingActive by remember { mutableStateOf(true) }
    var breathCue by remember { mutableStateOf("In...") }
    var isHoldingBreath by remember { mutableStateOf(false) }
    var breathCycles by remember { mutableIntStateOf(0) }
    val breathLevel = remember { Animatable(0.35f) }
    val rippleProgress = remember { Animatable(0f) }
    val holdPollenProgress = remember { Animatable(0f) }

    // Step 3 Multi-select Emotion & Body Signal tags (0 selections always allowed)
    val selectedEmotions = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val selectedSignals = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val combinedEmotionTag = (selectedEmotions + selectedSignals).takeIf { it.isNotEmpty() }?.joinToString(", ")

    // Step 4 Hold-for-later note
    var parkedNote by remember { mutableStateOf("") }
    var envelopeSealed by remember { mutableStateOf(false) }

    BackHandler {
        if (showFullScreenSlip) showFullScreenSlip = false else onBack()
    }

    // Lifecycle-paused smooth 60/120fps breathing loop strictly while on Step 2
    LaunchedEffect(step, breathingActive, isAppResumed, activeInhaleSec, activeHoldSec, activeExhaleSec, reducedMotion) {
        if (step != 1 || !breathingActive || !isAppResumed || isClosing) {
            isHoldingBreath = false
            return@LaunchedEffect
        }
        val inhaleMs = (activeInhaleSec.coerceAtLeast(2) * 1000)
        val holdMs = (activeHoldSec.coerceAtLeast(0) * 1000)
        val exhaleMs = (activeExhaleSec.coerceAtLeast(2) * 1000)

        while (true) {
            // Inhale
            breathCue = "In..."
            isHoldingBreath = false
            holdPollenProgress.snapTo(0f)
            rippleProgress.snapTo(0f)
            PaperHaptics.breathInhale(context, settings.hapticsEnabled)
            sound.playBreathIn()
            breathLevel.animateTo(1f, tween(durationMillis = inhaleMs, easing = EaseInOutSine))

            // Hold
            if (holdMs > 0) {
                breathCue = "Rest..."
                isHoldingBreath = true
                holdPollenProgress.snapTo(0f)
                if (!reducedMotion) {
                    holdPollenProgress.animateTo(1f, tween(durationMillis = holdMs, easing = FastOutSlowInEasing))
                } else {
                    delay(holdMs.toLong())
                }
            }

            // Exhale + concentric watercolor ripple rings
            breathCue = "Out..."
            isHoldingBreath = false
            PaperHaptics.breathExhale(context, settings.hapticsEnabled)
            sound.playBreathOut()
            val rippleJob = launch {
                if (!reducedMotion) {
                    rippleProgress.snapTo(0f)
                    rippleProgress.animateTo(1f, tween(durationMillis = exhaleMs, easing = FastOutSlowInEasing))
                }
            }
            breathLevel.animateTo(0.14f, tween(durationMillis = exhaleMs, easing = EaseInOutSine))
            rippleJob.join()

            breathCycles++
        }
    }

    // Gentle reset when not actively breathing
    LaunchedEffect(step, breathingActive) {
        if (step != 1 || !breathingActive) {
            breathLevel.animateTo(0.55f, tween(420, easing = EaseInOutSine))
            rippleProgress.snapTo(0f)
            holdPollenProgress.snapTo(0f)
        }
    }

    // Optional soft ambience fade-in strictly during Step 2 (Breathe)
    LaunchedEffect(
        step,
        isAppResumed,
        isClosing,
        settings.musicEnabled,
        settings.autoPlayAmbienceWithBreather
    ) {
        if (step == 1 && isAppResumed && !isClosing && settings.musicEnabled && settings.autoPlayAmbienceWithBreather) {
            onBeginBreatherAmbience()
        } else {
            onEndBreatherAmbience()
        }
    }
    DisposableEffect(Unit) {
        onDispose { onEndBreatherAmbience() }
    }

    fun copyPhrase() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Paperfold calm note", activePhrase))
        PaperHaptics.softTick(view, settings.hapticsEnabled)
        justCopied = true
        onToast("Calm sentence copied — ready to paste")
        scope.launch {
            delay(1600L)
            justCopied = false
        }
    }

    fun closeCalmlyAndSave(outcome: String, destination: AppDestination) {
        if (isClosing) return
        isClosing = true
        PaperHaptics.waxCrack(view, settings.hapticsEnabled)
        val session = buildSession(combinedEmotionTag, breathCycles, activePhrase, parkedNote, outcome)
        if (reducedMotion || outcome != "Calmer") {
            onComplete(session, destination)
        } else {
            scope.launch {
                openProgress.animateTo(0f, tween(durationMillis = 580, easing = FastOutSlowInEasing))
                onComplete(session, destination)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val showBottomSlip = step < 4
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(bottom = if (showBottomSlip) 152.dp else 16.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quiet Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ex4_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Desk", tint = colors.inkPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RubberInkStamp(
                        text = "Card 01 · Calm Lotus",
                        inkColor = colors.dustyRoseDeep,
                        rotationDegrees = 0f
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "Take a Breather",
                        style = typo.displayTitle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                        color = colors.inkPrimary
                    )
                }
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5-Step Brass Eyelet Spine Choreography
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                stepTitles.forEachIndexed { idx, title ->
                    val active = idx == step
                    val done = idx < step
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            active -> colors.dustyRoseDeep
                            done -> colors.dustyRose.copy(alpha = 0.28f)
                            else -> colors.cardstockSecondary.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            width = if (active) 1.2.dp else 0.8.dp,
                            color = if (active) colors.dustyRoseDeep else colors.hairline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                step = idx
                            }
                            .testTag("ex4_step_$idx")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp)
                        ) {
                            BrassEyelet(
                                size = 9.dp,
                                modifier = Modifier.graphicsLayer { alpha = if (active || done) 1f else 0.45f }
                            )
                            Text(
                                text = "${idx + 1}. $title",
                                style = typo.stampMono.copy(
                                    fontSize = 8.2.sp,
                                    letterSpacing = 0.2.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (active) Color(0xFFFAF6F0) else colors.inkPrimary,
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Bi-Fold Dusty Rose & Petal Cream Pop-Up Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        if (!reducedMotion) {
                            rotationX = (1f - openProgress.value) * 26f
                            alpha = (0.35f + openProgress.value * 0.65f).coerceIn(0f, 1f)
                        }
                    }
                    .paperElevationShadow(elevationDp = 8.dp, shape = RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.cardstockPrimary)
                    .paperFiberGrain(seed = 404)
                    .border(1.2.dp, colors.dustyRose.copy(alpha = 0.58f), RoundedCornerShape(22.dp))
                    .stitchedBorder(
                        color = colors.dustyRose.copy(alpha = 0.34f),
                        insetDp = 9.dp,
                        cornerRadiusDp = 15.dp,
                        strokeWidthDp = 1.dp
                    )
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn(tween(210)) togetherWith fadeOut(tween(150)) },
                    label = "ex4_step_content",
                    modifier = Modifier.fillMaxWidth()
                ) { current ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (current) {
                            0 -> {
                                // Step 1 — Stop the Conversation Temporarily
                                RubberInkStamp(text = "Step 1 · Pause", inkColor = colors.dustyRoseDeep, rotationDegrees = 0f)
                                // Minimal embossed rose seal above resting lotus
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colors.dustyRose.copy(alpha = 0.24f))
                                        .border(1.2.dp, colors.dustyRoseDeep.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Pause, contentDescription = null, tint = colors.dustyRoseDeep, modifier = Modifier.size(22.dp))
                                }
                                OrigamiLotus3D(
                                    openProgress = openProgress.value,
                                    breathLevel = 0.65f,
                                    isHolding = false,
                                    rippleProgress = 0f,
                                    holdPollenProgress = 0f,
                                    size = 156.dp
                                )
                                Text(
                                    text = "Stop the conversation temporarily",
                                    style = typo.cardCover,
                                    color = colors.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Pausing isn't giving up. It gives your nervous system a quiet doorway before you speak.",
                                    style = typo.bodyWarm,
                                    color = colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }

                            1 -> {
                                // Step 2 — 3D Origami Lotus Breathing Engine
                                RubberInkStamp(
                                    text = "Step 2 · Breathe ($breathCycles cycles)",
                                    inkColor = colors.dustyRoseDeep,
                                    rotationDegrees = 0f
                                )
                                OrigamiLotus3D(
                                    openProgress = openProgress.value,
                                    breathLevel = breathLevel.value,
                                    isHolding = isHoldingBreath,
                                    rippleProgress = rippleProgress.value,
                                    holdPollenProgress = holdPollenProgress.value,
                                    size = 232.dp
                                )
                                Text(
                                    text = if (breathingActive) breathCue else "Paused",
                                    style = typo.displayTitle.copy(fontSize = 28.sp),
                                    color = colors.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Comfortable rhythm · ${activeInhaleSec}s in / ${activeHoldSec}s rest / ${activeExhaleSec}s out",
                                    style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic),
                                    color = colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                if (showGentleExhaleSuggestion) {
                                    Surface(
                                        onClick = {
                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                            useGentleExhale = !useGentleExhale
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (useGentleExhale) {
                                            colors.dustyRose.copy(alpha = 0.24f)
                                        } else {
                                            colors.cardstockSecondary.copy(alpha = 0.85f)
                                        },
                                        border = BorderStroke(
                                            0.9.dp,
                                            if (useGentleExhale) colors.dustyRoseDeep else colors.dustyRose.copy(alpha = 0.52f)
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("ex4_gentle_exhale_pill")
                                    ) {
                                        Text(
                                            text = if (useGentleExhale) {
                                                "Using softer exhale (4·2·7) · Tap to reset"
                                            } else {
                                                "Softer exhale today (4·2·7)?"
                                            },
                                            style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 0.4.sp),
                                            color = if (useGentleExhale) colors.dustyRoseDeep else colors.inkSecondary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { breathingActive = !breathingActive },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.dustyRose.copy(alpha = 0.7f)),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(
                                            if (breathingActive) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = colors.dustyRoseDeep,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(if (breathingActive) "Pause" else "Resume", color = colors.inkPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = { step = 2 },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, colors.hairline),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Skip ahead", color = colors.inkSecondary)
                                    }
                                }
                            }

                            2 -> {
                                // Step 3 — Identify Emotion Without Judging
                                RubberInkStamp(text = "Step 3 · Name Gently", inkColor = colors.dustyRoseDeep, rotationDegrees = 0f)
                                OrigamiLotus3D(
                                    openProgress = openProgress.value,
                                    breathLevel = 0.45f,
                                    isHolding = false,
                                    rippleProgress = 0f,
                                    holdPollenProgress = 0f,
                                    size = 112.dp
                                )
                                Text(
                                    text = "What feels present right now?",
                                    style = typo.cardCover,
                                    color = colors.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Pick as many as fit—feelings love to mix.",
                                    style = typo.bodyUi.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic),
                                    color = colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                val emotions = listOf(
                                    "Irritated", "Angry", "Overwhelmed",
                                    "Hurt", "Overstimulated", "Drained",
                                    "All tangled", "Not sure yet"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    emotions.forEachIndexed { i, emo ->
                                        val selected = emo in selectedEmotions
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("ex4_emo_$emo")
                                                .clickable {
                                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                    if (selected) selectedEmotions.remove(emo) else selectedEmotions.add(emo)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            RubberInkStamp(
                                                text = emo,
                                                inkColor = if (selected) colors.dustyRoseDeep else colors.inkSecondary,
                                                rotationDegrees = if (i % 2 == 0) -1.5f else 1.5f,
                                                pressed = selected,
                                                modifier = Modifier.background(
                                                    if (selected) colors.dustyRose.copy(alpha = 0.25f) else Color.Transparent,
                                                    RoundedCornerShape(4.dp)
                                                )
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = "Or just how it feels right now:",
                                    style = typo.bodyUi.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                    color = colors.inkMuted,
                                    textAlign = TextAlign.Center
                                )
                                val bodySignals = listOf(
                                    "Tearing up", "Gone quiet", "Heavy / tired",
                                    "Snappy", "Tight / restless"
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    bodySignals.forEachIndexed { i, sig ->
                                        val selected = sig in selectedSignals
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("ex4_sig_$sig")
                                                .clickable {
                                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                    if (selected) selectedSignals.remove(sig) else selectedSignals.add(sig)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            RubberInkStamp(
                                                text = sig,
                                                inkColor = if (selected) colors.terracottaDeep else colors.inkMuted,
                                                rotationDegrees = if (i % 2 == 0) 1.2f else -1.2f,
                                                pressed = selected,
                                                modifier = Modifier.background(
                                                    if (selected) colors.terracotta.copy(alpha = 0.22f) else Color.Transparent,
                                                    RoundedCornerShape(4.dp)
                                                )
                                            )
                                        }
                                    }
                                }

                                val totalPicked = selectedEmotions.size + selectedSignals.size
                                AnimatedVisibility(visible = totalPicked > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.dustyRose.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, colors.dustyRose.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (totalPicked >= 2) {
                                                "“You don't have to untangle everything right now. Notice what's here like weather passing.”"
                                            } else {
                                                "“It makes sense to feel this way right now. Notice it like weather passing.”"
                                            },
                                            style = typo.handwrittenAccent.copy(fontSize = 21.sp, lineHeight = 26.sp),
                                            color = colors.inkPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            }

                            3 -> {
                                // Step 4 — Hold Major Decisions ("Brass-Clasp Vault Envelope")
                                RubberInkStamp(text = "Step 4 · Hold Decisions", inkColor = colors.antiqueBrass, rotationDegrees = 0f)
                                BrassClaspVaultEnvelope(
                                    isSealed = envelopeSealed,
                                    notePreview = parkedNote
                                )
                                Text(
                                    text = "Park any urgent impulse or reply here until calmer eyes can read it.",
                                    style = typo.bodyWarm.copy(fontSize = 14.sp),
                                    color = colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                                OutlinedTextField(
                                    value = parkedNote,
                                    onValueChange = {
                                        parkedNote = it
                                        envelopeSealed = false
                                    },
                                    placeholder = { Text("Optional: jot what you want to hold for later…", color = colors.inkMuted) },
                                    minLines = 2,
                                    enabled = !envelopeSealed,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.antiqueBrass,
                                        unfocusedBorderColor = colors.hairline,
                                        focusedContainerColor = colors.cardstockPrimary,
                                        unfocusedContainerColor = colors.cardstockPrimary,
                                        focusedTextColor = colors.inkPrimary,
                                        unfocusedTextColor = colors.inkPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ex4_parked_input")
                                )
                                if (parkedNote.isNotBlank() && !envelopeSealed) {
                                    OutlinedButton(
                                        onClick = {
                                            PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                            sound.playBrassClasp()
                                            envelopeSealed = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, colors.antiqueBrass),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Seal Until Calmer", color = colors.antiqueBrass, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (envelopeSealed) {
                                    RubberInkStamp(
                                        text = "Sealed safely for calmer eyes",
                                        inkColor = colors.antiqueBrass,
                                        rotationDegrees = -1f
                                    )
                                }
                            }

                            4 -> {
                                // Step 5 — Return When Calmer
                                RubberInkStamp(text = "Step 5 · Return Gently", inkColor = colors.sageLeafDeep, rotationDegrees = 0f)
                                OrigamiLotus3D(
                                    openProgress = openProgress.value,
                                    breathLevel = 0.72f,
                                    isHolding = false,
                                    rippleProgress = 0f,
                                    holdPollenProgress = 0f,
                                    size = 128.dp
                                )
                                Text(
                                    text = "Do you feel steady enough to return?",
                                    style = typo.cardCover,
                                    color = colors.inkPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { closeCalmlyAndSave("Calmer", AppDestination.Home) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.sageLeafDeep,
                                            contentColor = Color(0xFFFAF6F0)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("ex4_finish_calmer")
                                    ) {
                                        Icon(Icons.Outlined.Spa, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("I feel calmer now")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                            onOpenCrumpleToss()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("ex4_to_crumple_button")
                                    ) {
                                        Text("Just crumple & toss a thought", color = colors.inkPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = { closeCalmlyAndSave("MovedToRecord", AppDestination.Exercise1Gatefold) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.dustySlate),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Text("Write it out first", color = colors.inkPrimary)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onToast("Take all the time you need — we'll be right here.")
                                            closeCalmlyAndSave("NeededMoreTime", AppDestination.Home)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.dustyRose),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.dustyRoseDeep)
                                        Spacer(Modifier.width(6.dp))
                                        Text("I need 10 more minutes", color = colors.inkPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quiet Back / Next Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            step--
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back", color = colors.inkPrimary)
                    }
                }
                if (step < 4) {
                    Button(
                        onClick = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            step++
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.dustyRoseDeep,
                            contentColor = Color(0xFFFAF6F0)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ex4_next_button")
                    ) {
                        Text("Next: ${stepTitles[step + 1]}")
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Persistent "Useful Sentence" Pull-Out Slip docked serenely during Steps 1–4
        AnimatedVisibility(
            visible = showBottomSlip,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            UsefulSentencePullOutSlip(
                activePhrase = activePhrase,
                phraseIndex = phraseIndex,
                phraseCount = availablePhrases.size,
                justCopied = justCopied,
                onSwapPhrase = {
                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                    phraseIndex = (phraseIndex + 1) % availablePhrases.size
                },
                onCopy = { copyPhrase() },
                onShowFullScreen = {
                    PaperHaptics.claspClick(view, settings.hapticsEnabled)
                    showFullScreenSlip = true
                }
            )
        }

        // Soft Dusty Rose silk veil gliding swiftly downward on open (240ms)
        if (!reducedMotion && veilProgress.value < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = veilProgress.value * size.height * 0.65f
                        alpha = (1f - veilProgress.value) * 0.85f
                    }
                    .background(
                        Brush.verticalGradient(
                            listOf(colors.dustyRose, colors.dustyRose.copy(alpha = 0.2f), Color.Transparent)
                        )
                    )
            )
        }

        // Single gentle pressed rose petal drifting down on calm close
        SingleDriftingPetalOverlay(visible = isClosing)
    }

    // Full-Screen Silent Communication Mode
    if (showFullScreenSlip) {
        FullScreenSilentNoteDialog(
            phrase = activePhrase,
            onDismiss = { showFullScreenSlip = false }
        )
    }
}

private fun buildSession(
    emotionTag: String?,
    breathCycles: Int,
    phraseUsed: String,
    parkedNote: String,
    outcome: String
) = RegulationSessionEntity(
    createdAt = System.currentTimeMillis(),
    emotionTag = emotionTag,
    breathCyclesCompleted = breathCycles,
    phraseUsed = phraseUsed,
    parkedDecisionNote = parkedNote.trim().ifBlank { null },
    parkedUntilAt = if (parkedNote.isNotBlank()) System.currentTimeMillis() + 24 * 60 * 60 * 1000L else null,
    outcome = outcome
)
