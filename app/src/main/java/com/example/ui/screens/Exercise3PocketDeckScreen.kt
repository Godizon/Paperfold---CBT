package com.example.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.ActivityCompletionEntity
import com.example.data.ActivityTicketEntity
import com.example.data.PaperfoldSettings
import com.example.data.SeasonalPlaylistRef
import com.example.data.computeRemainingTimerSeconds
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.ui.cycle.SeasonalAdaptationHelper
import com.example.ui.cards.BrassPocketWatchDial
import com.example.ui.cards.CustomBlankTicket
import com.example.ui.cards.DieCutKraftPocket
import com.example.ui.cards.PaperVinylRecord
import com.example.ui.cards.PerforatedStubTearOff
import com.example.ui.cards.PressedFlowerKeepsakeMat
import com.example.ui.cards.TicketGlyphCanvas
import com.example.ui.cards.VintageActivityTicket
import com.example.ui.craft.PerforatedTicketShape
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Exercise3PocketDeckScreen(
    settings: PaperfoldSettings,
    tickets: List<ActivityTicketEntity>,
    cycleState: CycleState = CycleState(),
    onBack: () -> Unit,
    onAddCustomTicket: (title: String, minutes: Int?, colorToken: String, seasonTagsCsv: String) -> Unit,
    onSaveCompletion: (ActivityCompletionEntity) -> Unit,
    onSaveActiveTimer: (ticketId: Long, totalSec: Int, remainingSec: Int, endElapsedMs: Long, endEpochMs: Long) -> Unit = { _, _, _, _, _ -> },
    onClearActiveTimer: () -> Unit = {},
    preselectRestTicket: Boolean = false,
    onConsumePreselectRestTicket: () -> Unit = {},
    musicEnabled: Boolean = true,
    seasonalPinnedPlaylist: SeasonalPlaylistRef? = null,
    onOpenTurntable: (autoPlayUri: String?) -> Unit = {}
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val cameraDistance = rememberCameraDistancePx()

    var selectedTicket by remember { mutableStateOf<ActivityTicketEntity?>(null) }
    var launchedViaShuffle by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var moodBefore by remember { mutableStateOf<String?>(null) }
    var moodAfter by remember { mutableStateOf<String?>(null) }
    var smallTaskNote by remember { mutableStateOf("") }
    var stubTorn by remember { mutableStateOf(false) }
    var earnedFlower by remember { mutableStateOf("daisy") }
    var savedDone by remember { mutableStateOf(false) }

    // Riffle shuffle state for "Pick one for me"
    var isRiffling by remember { mutableStateOf(false) }
    var riffleIndex by remember { mutableIntStateOf(-1) }

    // Seasonal ticket filter + Pocket Riffle transition state
    val hasSeasonFilter = cycleState.isEnabled && cycleState.season != CycleSeason.CLASSIC
    var filterBySeason by remember(cycleState.isEnabled, settings.autoAdaptDeskAndCards) {
        mutableStateOf(cycleState.isEnabled && settings.autoAdaptDeskAndCards)
    }
    val seasonTickets = remember(tickets, cycleState.isEnabled, cycleState.season, cycleState.isLateLutealPms) {
        if (cycleState.isEnabled) {
            SeasonalAdaptationHelper.filterTicketsForSeason(
                tickets = tickets,
                season = cycleState.season,
                isLateLutealPms = cycleState.isLateLutealPms
            )
        } else {
            tickets
        }
    }
    val targetDisplayedTickets = if (hasSeasonFilter && filterBySeason) seasonTickets else tickets
    var displayedTickets by remember { mutableStateOf(targetDisplayedTickets) }
    var shownFilterBySeason by remember { mutableStateOf(filterBySeason) }
    var riffleDip by remember { mutableStateOf(false) }
    var riffleGeneration by remember { mutableIntStateOf(0) }

    LaunchedEffect(filterBySeason, targetDisplayedTickets, reducedMotion) {
        if (shownFilterBySeason != filterBySeason) {
            shownFilterBySeason = filterBySeason
            if (!reducedMotion) {
                PaperHaptics.softTick(view, settings.hapticsEnabled)
                riffleDip = true
                delay(120L)
                displayedTickets = targetDisplayedTickets
                riffleGeneration++
                riffleDip = false
            } else {
                displayedTickets = targetDisplayedTickets
                riffleGeneration++
            }
        } else {
            displayedTickets = targetDisplayedTickets
        }
    }

    // Staggered fan-out entry flag
    var fanEntered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            delay(80L)
            fanEntered = true
        }
    }

    // Deadline-backed timer state (immune to screen lock, Doze, backgrounding, and process death)
    var timerRunning by remember { mutableStateOf(false) }
    var totalSeconds by remember { mutableIntStateOf(15 * 60) }
    var remainingSeconds by remember { mutableIntStateOf(15 * 60) }
    var timerEndElapsedMs by remember { mutableLongStateOf(0L) }
    var timerEndEpochMs by remember { mutableLongStateOf(0L) }
    var restoredPersistedTimer by remember { mutableStateOf(false) }

    fun syncTimerFromClock() {
        if (!timerRunning) return
        val next = computeRemainingTimerSeconds(
            endElapsedMs = timerEndElapsedMs,
            endEpochMs = timerEndEpochMs,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            nowEpochMs = System.currentTimeMillis()
        )
        remainingSeconds = next
        if (next == 0) {
            timerRunning = false
            timerEndElapsedMs = 0L
            timerEndEpochMs = 0L
            onClearActiveTimer()
            PaperHaptics.waxCrack(view, settings.hapticsEnabled)
            sound.playSoftTick()
        }
    }

    fun toggleTimer(ticket: ActivityTicketEntity) {
        PaperHaptics.softTick(view, settings.hapticsEnabled)
        if (timerRunning) {
            // Pause: snapshot exact remaining seconds from real clock first
            val currentRemaining = computeRemainingTimerSeconds(
                endElapsedMs = timerEndElapsedMs,
                endEpochMs = timerEndEpochMs,
                nowElapsedMs = SystemClock.elapsedRealtime(),
                nowEpochMs = System.currentTimeMillis()
            )
            timerRunning = false
            timerEndElapsedMs = 0L
            timerEndEpochMs = 0L
            remainingSeconds = currentRemaining
            if (currentRemaining > 0) {
                onSaveActiveTimer(ticket.id, totalSeconds, currentRemaining, 0L, 0L)
            } else {
                onClearActiveTimer()
            }
        } else {
            val baseRemaining = if (remainingSeconds > 0) remainingSeconds else totalSeconds
            val nowElapsed = SystemClock.elapsedRealtime()
            val nowEpoch = System.currentTimeMillis()
            val endElapsed = nowElapsed + baseRemaining * 1000L
            val endEpoch = nowEpoch + baseRemaining * 1000L
            remainingSeconds = baseRemaining
            timerEndElapsedMs = endElapsed
            timerEndEpochMs = endEpoch
            timerRunning = true
            onSaveActiveTimer(ticket.id, totalSeconds, baseRemaining, endElapsed, endEpoch)
        }
    }

    fun resetTimer() {
        timerRunning = false
        timerEndElapsedMs = 0L
        timerEndEpochMs = 0L
        remainingSeconds = totalSeconds
        onClearActiveTimer()
    }

    // Preselect a cozy rest ticket when opened from the Botanical Almanac gentle suggestion slip
    LaunchedEffect(preselectRestTicket, tickets) {
        if (!preselectRestTicket) return@LaunchedEffect
        val keywords = listOf("balcony", "warm", "tea", "chai", "drink", "rest", "blanket", "music")
        val match = keywords.firstNotNullOfOrNull { kw ->
            tickets.firstOrNull { it.title.contains(kw, ignoreCase = true) }
        }
        selectedTicket = match ?: ActivityTicketEntity(
            id = -999L,
            title = "Sit on the balcony · Warm drink",
            iconKey = "tea",
            suggestedMinutes = 10,
            isCustom = false,
            isBuiltIn = false,
            colorToken = "rose",
            seasonTagsCsv = "REST_HEARTH,SOFT_DUSK"
        )
        totalSeconds = ((selectedTicket?.suggestedMinutes ?: 10) * 60).coerceAtLeast(60)
        remainingSeconds = totalSeconds
        onConsumePreselectRestTicket()
    }

    // Re-open the ticket owning a persisted active/paused timer on fresh entry
    LaunchedEffect(settings.settingsLoaded, settings.activeTimerTicketId, tickets) {
        if (restoredPersistedTimer || !settings.settingsLoaded || tickets.isEmpty()) return@LaunchedEffect
        restoredPersistedTimer = true
        if (settings.hasActiveTimer && selectedTicket == null) {
            val match = tickets.firstOrNull { it.id == settings.activeTimerTicketId }
            if (match != null) {
                selectedTicket = match
            } else {
                onClearActiveTimer()
            }
        }
    }

    BackHandler {
        if (selectedTicket != null && !stubTorn) {
            selectedTicket = null
        } else {
            onBack()
        }
    }

    LaunchedEffect(selectedTicket) {
        val active = selectedTicket
        stubTorn = false
        savedDone = false
        moodAfter = null
        smallTaskNote = ""
        earnedFlower = listOf("daisy", "lavender", "rose", "eucalyptus").random()

        if (active == null) return@LaunchedEffect

        val defaultSecs = (active.suggestedMinutes ?: 15) * 60
        if (settings.activeTimerTicketId == active.id && settings.activeTimerTotalSec > 0) {
            totalSeconds = settings.activeTimerTotalSec
            if (settings.isActiveTimerRunning) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val nowEpoch = System.currentTimeMillis()
                val rem = computeRemainingTimerSeconds(
                    endElapsedMs = settings.activeTimerEndElapsedMs,
                    endEpochMs = settings.activeTimerEndEpochMs,
                    nowElapsedMs = nowElapsed,
                    nowEpochMs = nowEpoch
                )
                remainingSeconds = rem
                if (rem > 0) {
                    timerEndElapsedMs = settings.activeTimerEndElapsedMs
                    timerEndEpochMs = settings.activeTimerEndEpochMs
                    timerRunning = true
                } else {
                    timerRunning = false
                    timerEndElapsedMs = 0L
                    timerEndEpochMs = 0L
                    onClearActiveTimer()
                }
            } else {
                timerRunning = false
                timerEndElapsedMs = 0L
                timerEndEpochMs = 0L
                remainingSeconds = settings.activeTimerRemainingSec.coerceIn(0, settings.activeTimerTotalSec)
            }
        } else {
            timerRunning = false
            timerEndElapsedMs = 0L
            timerEndEpochMs = 0L
            totalSeconds = defaultSecs
            remainingSeconds = defaultSecs
        }
    }

    // Immediate clock resync whenever the user unlocks the phone or resumes the app
    DisposableEffect(lifecycleOwner, timerRunning, timerEndElapsedMs, timerEndEpochMs) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                syncTimerFromClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Zero-drift deadline tick loop aligned to whole-second boundaries
    LaunchedEffect(timerRunning, timerEndElapsedMs, timerEndEpochMs) {
        if (!timerRunning) return@LaunchedEffect
        while (timerRunning) {
            syncTimerFromClock()
            if (!timerRunning) break
            val nowElapsed = SystemClock.elapsedRealtime()
            val nowEpoch = System.currentTimeMillis()
            val remainingMs = when {
                timerEndElapsedMs > 0L && timerEndEpochMs > 0L -> {
                    val monoDelta = timerEndElapsedMs - nowElapsed
                    val wallDelta = timerEndEpochMs - nowEpoch
                    if (kotlin.math.abs(monoDelta - wallDelta) <= 5_000L) monoDelta else wallDelta
                }
                timerEndElapsedMs > 0L -> timerEndElapsedMs - nowElapsed
                else -> timerEndEpochMs - nowEpoch
            }
            val sleepMs = (remainingMs % 1000L).let { if (it <= 0L) 1000L else it }.coerceIn(50L, 1000L)
            delay(sleepMs)
        }
    }

    fun openTicket(ticket: ActivityTicketEntity, viaShuffle: Boolean) {
        launchedViaShuffle = viaShuffle
        selectedTicket = ticket
    }

    fun triggerPickOneForMe() {
        val pool = displayedTickets.ifEmpty { tickets }
        if (pool.isEmpty() || isRiffling) return
        val fanList = pool.take(5)
        if (reducedMotion) {
            PaperHaptics.claspClick(view, settings.hapticsEnabled)
            openTicket(pool[Random.nextInt(pool.size)], viaShuffle = false)
            return
        }
        isRiffling = true
        scope.launch {
            // Playful ~650ms physical riffle inside the pocket
            val steps = 8
            repeat(steps) { step ->
                riffleIndex = step % fanList.size.coerceAtLeast(1)
                PaperHaptics.softTick(view, settings.hapticsEnabled)
                delay(78L)
            }
            riffleIndex = -1
            isRiffling = false
            PaperHaptics.claspClick(view, settings.hapticsEnabled)
            openTicket(pool[Random.nextInt(pool.size)], viaShuffle = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = {
                    if (selectedTicket != null) selectedTicket = null else onBack()
                },
                modifier = Modifier.testTag("ex3_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.inkPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RubberInkStamp(
                    text = "Card 02 · Ticket Pocket",
                    inkColor = colors.terracottaDeep,
                    rotationDegrees = 0f
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Small Gentle Steps",
                    style = typo.displayTitle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                    color = colors.inkPrimary
                )
            }
            IconButton(
                onClick = { showCustomDialog = true },
                modifier = Modifier.testTag("ex3_add_ticket_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Write custom ticket", tint = colors.terracottaDeep)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Gentle Context Slip (+ optional Settings PMS framing toggle)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.cardstockSecondary.copy(alpha = if (colors.isDark) 0.72f else 0.9f),
            border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .paperElevationShadow(elevationDp = 2.dp, shape = RoundedCornerShape(14.dp))
        ) {
            val contextCopy = when {
                cycleState.isEnabled && settings.autoAdaptDeskAndCards -> when {
                    cycleState.season == CycleSeason.REST_HEARTH ->
                        "Rest days deserve zero rush. Pick something warm and gentle, or just breathe."
                    cycleState.season == CycleSeason.SOFT_DUSK || cycleState.isLateLutealPms ->
                        "During softer dusk days, reduced motivation and pulling back are common. Let's pick one gentle step."
                    cycleState.season == CycleSeason.FRESH_SHEET || cycleState.season == CycleSeason.FULL_BLOOM ->
                        "Clearer energy today — pick a light creative step or something social at your own pace."
                    else -> "On low-energy days, waiting to feel ready can keep us stuck. One tiny step is enough."
                }
                settings.showPmsContext ->
                    "During PMS, reduced motivation and pulling back are common. Let's pick one gentle step to break the cycle."
                else ->
                    "On low-energy days, waiting to feel ready can keep us stuck. One tiny step is enough."
            }
            Text(
                text = contextCopy,
                style = typo.bodyWarm.copy(fontStyle = FontStyle.Italic, fontSize = 14.sp, lineHeight = 20.sp),
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(
            targetState = selectedTicket,
            transitionSpec = {
                val enter = if (reducedMotion) {
                    fadeIn(tween(180))
                } else {
                    slideInVertically(tween(420, easing = PaperMotionSpecs.EnvelopeSlideEase)) { it / 3 } +
                        fadeIn(tween(260))
                }
                val exit = if (reducedMotion) {
                    fadeOut(tween(150))
                } else {
                    slideOutVertically(tween(280, easing = PaperMotionSpecs.EnvelopeSlideEase)) { it / 5 } +
                        fadeOut(tween(200))
                }
                enter togetherWith exit
            },
            label = "ticket_focus_transition",
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) { active ->
            if (active == null) {
                // POCKET VIEW — Stitched Die-Cut Kraft Pocket stuffed with Fanned Peeking Tickets
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Optional 1-tap mood before stamps
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Before you start (optional)",
                            style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 1.sp),
                            color = colors.inkSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf("Low", "Meh", "Okay").forEach { mood ->
                                val selected = moodBefore == mood
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ex3_mood_before_$mood")
                                        .clickable {
                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                            moodBefore = if (selected) null else mood
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    RubberInkStamp(
                                        text = mood,
                                        inkColor = if (selected) colors.terracottaDeep else colors.inkMuted,
                                        rotationDegrees = when (mood) {
                                            "Low" -> -2f
                                            "Meh" -> 1.5f
                                            else -> -1f
                                        },
                                        pressed = selected,
                                        modifier = Modifier.background(
                                            if (selected) colors.terracotta.copy(alpha = 0.22f) else Color.Transparent,
                                            RoundedCornerShape(4.dp)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (hasSeasonFilter) {
                        val seasonLabel = SeasonalAdaptationHelper.seasonFilterLabel(
                            cycleState.season,
                            cycleState.isLateLutealPms
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.cardstockSecondary.copy(alpha = 0.88f),
                            border = BorderStroke(0.9.dp, colors.antiqueBrass.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    onClick = { filterBySeason = true },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (filterBySeason) colors.cardstockPrimary else Color.Transparent,
                                    border = if (filterBySeason) BorderStroke(0.8.dp, colors.terracotta.copy(alpha = 0.5f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("ex3_filter_season")
                                ) {
                                    Text(
                                        text = "$seasonLabel (${seasonTickets.size})",
                                        style = typo.stampMono.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (filterBySeason) FontWeight.Bold else FontWeight.Normal,
                                            letterSpacing = 0.4.sp
                                        ),
                                        color = if (filterBySeason) colors.terracottaDeep else colors.inkSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                                Surface(
                                    onClick = { filterBySeason = false },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (!filterBySeason) colors.cardstockPrimary else Color.Transparent,
                                    border = if (!filterBySeason) BorderStroke(0.8.dp, colors.terracotta.copy(alpha = 0.5f)) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("ex3_filter_all")
                                ) {
                                    Text(
                                        text = "All (${tickets.size})",
                                        style = typo.stampMono.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (!filterBySeason) FontWeight.Bold else FontWeight.Normal,
                                            letterSpacing = 0.4.sp
                                        ),
                                        color = if (!filterBySeason) colors.terracottaDeep else colors.inkSecondary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    val fannedTickets = displayedTickets.take(5)
                    val extraTickets = if (displayedTickets.size > 5) displayedTickets.drop(5) else emptyList()
                    val fanAngles = listOf(-8f, -3f, 0f, 4f, 8f)
                    val fanYOffsets = listOf(18f, 6f, 0f, 6f, 18f)

                    DieCutKraftPocket(
                        fanContent = {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                val count = fannedTickets.size.coerceAtLeast(1)
                                val cardWidth = (maxWidth * 0.295f).coerceIn(92.dp, 126.dp)
                                val stepSpan = ((maxWidth - cardWidth) / (count - 1).coerceAtLeast(1))
                                    .coerceAtLeast(0.dp)

                                fannedTickets.forEachIndexed { idx, ticket ->
                                    val baseAngle = fanAngles.getOrElse(idx) { 0f }
                                    val baseY = fanYOffsets.getOrElse(idx) { 8f }
                                    val isRiffleHop = isRiffling && riffleIndex == idx

                                    val entryLift by animateFloatAsState(
                                        targetValue = if (fanEntered && !riffleDip) 0f else if (riffleDip) 36f else 48f,
                                        animationSpec = if (riffleDip) {
                                            tween(durationMillis = 120)
                                        } else {
                                            spring(dampingRatio = 0.68f, stiffness = 165f)
                                        },
                                        label = "ticket_entry_$idx"
                                    )
                                    val riffleY by animateFloatAsState(
                                        targetValue = if (isRiffleHop) -28f else 0f,
                                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                                        label = "ticket_riffle_y_$idx"
                                    )
                                    val riffleRot by animateFloatAsState(
                                        targetValue = if (isRiffleHop) (if (idx % 2 == 0) -6f else 6f) else 0f,
                                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                                        label = "ticket_riffle_rot_$idx"
                                    )

                                    var staggeredReady by remember(riffleGeneration) { mutableStateOf(reducedMotion) }
                                    LaunchedEffect(fanEntered, riffleGeneration, reducedMotion) {
                                        if (fanEntered && !reducedMotion) {
                                            delay(idx * 45L)
                                            staggeredReady = true
                                        }
                                    }
                                    val bobY by animateFloatAsState(
                                        targetValue = if (staggeredReady) baseY else baseY + 34f,
                                        animationSpec = spring(dampingRatio = 0.64f, stiffness = 170f),
                                        label = "ticket_bob_$idx"
                                    )

                                    val xOffset = if (count == 1) 0.dp else {
                                        (stepSpan * idx) - (maxWidth - cardWidth) / 2f
                                    }

                                    VintageActivityTicket(
                                        ticket = ticket,
                                        accent = studioTokenColor(ticket.colorToken),
                                        onClick = {
                                            if (!isRiffling) {
                                                PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                                openTicket(ticket, viaShuffle = false)
                                            }
                                        },
                                        modifier = Modifier
                                            .width(cardWidth)
                                            .height(148.dp)
                                            .offset(x = xOffset)
                                            .zIndex(if (isRiffleHop) 10f else (count - kotlin.math.abs(idx - count / 2)).toFloat())
                                            .graphicsLayer {
                                                translationY = (bobY + entryLift + riffleY).dp.toPx()
                                                rotationZ = if (reducedMotion) 0f else baseAngle + riffleRot
                                            }
                                    )
                                }
                            }
                        },
                        pocketContent = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Tap any ticket above, or let me draw one for you.",
                                    style = typo.handwrittenAccent.copy(fontSize = 21.sp, lineHeight = 25.sp),
                                    color = if (colors.isDark) colors.inkPrimary else Color(0xFF362C24),
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Button(
                                        onClick = { triggerPickOneForMe() },
                                        enabled = tickets.isNotEmpty() && !isRiffling,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.terracottaDeep,
                                            contentColor = Color(0xFFFAF6F0)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("ex3_surprise_button")
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isRiffling) "Shuffling…" else "Pick one for me",
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showCustomDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            (if (colors.isDark) colors.cardstockPrimary else Color(0xFF362C24)).copy(alpha = 0.45f)
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Add,
                                            contentDescription = null,
                                            tint = if (colors.isDark) colors.inkPrimary else Color(0xFF362C24),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Custom",
                                            color = if (colors.isDark) colors.inkPrimary else Color(0xFF362C24)
                                        )
                                    }
                                }
                            }
                        }
                    )

                    // Extra custom tickets + blank "+ Write your own" ivory ticket strip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(extraTickets, key = { it.id }) { ticket ->
                            VintageActivityTicket(
                                ticket = ticket,
                                accent = studioTokenColor(ticket.colorToken),
                                onClick = {
                                    PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                    openTicket(ticket, viaShuffle = false)
                                },
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(150.dp)
                            )
                        }
                        item(key = "custom_blank_ticket") {
                            CustomBlankTicket(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    showCustomDialog = true
                                },
                                modifier = Modifier
                                    .width(126.dp)
                                    .height(150.dp)
                            )
                        }
                    }
                }
            } else {
                // FOCUS TICKET VIEW — Pulled-out admission ticket with 180° shuffle flip, dial/vinyl, mini-slip & tear stub
                val ticketAccent = studioTokenColor(active.colorToken)
                val ticketShape = remember { PerforatedTicketShape(notchRadiusDp = 11.dp, scallopCountVertical = 8, scallopDepthDp = 2.8.dp) }
                val cardBg = remember(colors.cardstockPrimary, ticketAccent, colors.isDark) {
                    lerp(colors.cardstockPrimary, ticketAccent, if (colors.isDark) 0.12f else 0.08f)
                }

                // 180° Y-flip settle when drawn via "Pick one for me"
                val flipDeg = remember(active.id, launchedViaShuffle) {
                    Animatable(if (launchedViaShuffle && !reducedMotion) 180f else 0f)
                }
                LaunchedEffect(active.id, launchedViaShuffle) {
                    if (launchedViaShuffle && !reducedMotion) {
                        flipDeg.animateTo(
                            targetValue = 0f,
                            animationSpec = PaperMotionSpecs.FlapHingeSpring
                        )
                    }
                }

                // Softly dimmed kraft pocket edge resting behind the pulled-out ticket
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(26.dp)
                            .align(Alignment.TopCenter)
                            .offset(y = (-8).dp)
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                            .background(colors.cardstockKraft.copy(alpha = 0.42f))
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                this.cameraDistance = cameraDistance
                                rotationY = flipDeg.value
                            }
                            .paperElevationShadow(elevationDp = 9.dp, shape = ticketShape)
                            .clip(ticketShape)
                            .background(cardBg)
                            .paperFiberGrain(seed = 515 + active.id.toInt())
                    ) {
                        // Double engraved ink border
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val outer = 8.dp.toPx()
                            val inner = 13.dp.toPx()
                            drawRoundRect(
                                color = ticketAccent.copy(alpha = 0.50f),
                                topLeft = Offset(outer, outer),
                                size = Size(size.width - outer * 2f, size.height - outer * 2f),
                                cornerRadius = CornerRadius(6.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            drawRoundRect(
                                color = colors.inkMuted.copy(alpha = 0.28f),
                                topLeft = Offset(inner, inner),
                                size = Size(size.width - inner * 2f, size.height - inner * 2f),
                                cornerRadius = CornerRadius(4.dp.toPx()),
                                style = Stroke(width = 0.8.dp.toPx())
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Header stamp & close button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RubberInkStamp(
                                    text = "Admit one · gentle step",
                                    inkColor = ticketAccent,
                                    rotationDegrees = -1.2f
                                )
                                IconButton(
                                    onClick = { selectedTicket = null },
                                    modifier = Modifier.testTag("ex3_close_focus_ticket")
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Return ticket to pocket",
                                        tint = colors.inkSecondary
                                    )
                                }
                            }

                            // Signature craft artwork per activity type
                            when (active.iconKey) {
                                "music" -> PaperVinylRecord(accent = ticketAccent, size = 104.dp)
                                "walk" -> BrassPocketWatchDial(
                                    remainingSeconds = remainingSeconds,
                                    totalSeconds = totalSeconds,
                                    isRunning = timerRunning,
                                    accent = ticketAccent,
                                    onToggle = { toggleTimer(active) },
                                    onReset = { resetTimer() }
                                )
                                else -> Box(
                                    modifier = Modifier
                                        .size(76.dp)
                                        .clip(CircleShape)
                                        .background(ticketAccent.copy(alpha = 0.16f))
                                        .border(1.3.dp, ticketAccent.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    TicketGlyphCanvas(
                                        iconKey = active.iconKey,
                                        tint = colors.inkPrimary,
                                        accent = ticketAccent,
                                        size = 48.dp
                                    )
                                }
                            }

                            Text(
                                text = active.title,
                                style = typo.displayTitle.copy(fontSize = 26.sp, lineHeight = 32.sp),
                                color = colors.inkPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Whenever you're ready, no rush.",
                                style = typo.handwrittenAccent.copy(fontSize = 21.sp),
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center
                            )

                            val isMusicTicket = active.iconKey == "music" ||
                                active.title.contains("enjoyable music", ignoreCase = true)
                            if (musicEnabled && isMusicTicket) {
                                val seasonPlaylistUri = if (cycleState.isEnabled) seasonalPinnedPlaylist?.uri else null
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                            onOpenTurntable(seasonPlaylistUri)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, colors.antiqueBrass),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("ex3_open_turntable_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Album,
                                            contentDescription = null,
                                            tint = colors.inkPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Open Turntable →",
                                            style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.inkPrimary
                                        )
                                    }
                                    if (cycleState.isEnabled && seasonalPinnedPlaylist != null) {
                                        Text(
                                            text = "Ready to spin: ${seasonalPinnedPlaylist.title}",
                                            style = typo.bodyUi.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                                            color = colors.inkSecondary
                                        )
                                    }
                                }
                            }

                            // Pinned mini-slip tucked underneath for "Complete one small achievable task"
                            if (active.iconKey == "task") {
                                Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.cardstockPrimary,
                                        border = BorderStroke(1.dp, colors.hairline),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .paperElevationShadow(elevationDp = 2.dp, shape = RoundedCornerShape(10.dp))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "TINY STEP SLIP",
                                                style = typo.stampMono.copy(fontSize = 8.5.sp),
                                                color = colors.inkMuted
                                            )
                                            OutlinedTextField(
                                                value = smallTaskNote,
                                                onValueChange = { smallTaskNote = it },
                                                placeholder = {
                                                    Text(
                                                        "e.g., drink water, fold 3 shirts…",
                                                        color = colors.inkMuted
                                                    )
                                                },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = ticketAccent,
                                                    unfocusedBorderColor = colors.hairline,
                                                    focusedContainerColor = colors.cardstockPrimary,
                                                    unfocusedContainerColor = colors.cardstockPrimary,
                                                    focusedTextColor = colors.inkPrimary,
                                                    unfocusedTextColor = colors.inkPrimary
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("ex3_small_task_input")
                                            )
                                        }
                                    }
                                    WashiTapeStrip(
                                        color = colors.terracotta,
                                        rotationDegrees = -3f,
                                        width = 52.dp,
                                        height = 13.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .offset(y = (-6).dp)
                                    )
                                }
                            }

                            // Optional brass pocket-watch dial for custom tickets with suggestedMinutes
                            if (active.suggestedMinutes != null && active.iconKey != "walk") {
                                BrassPocketWatchDial(
                                    remainingSeconds = remainingSeconds,
                                    totalSeconds = totalSeconds,
                                    isRunning = timerRunning,
                                    accent = ticketAccent,
                                    onToggle = { toggleTimer(active) },
                                    onReset = { resetTimer() }
                                )
                            }

                            // Signature Interaction: Perforated Tear-Off Stub
                            PerforatedStubTearOff(
                                isTorn = stubTorn,
                                accent = ticketAccent,
                                hapticsEnabled = settings.hapticsEnabled,
                                onTorn = {
                                    stubTorn = true
                                    if (settings.activeTimerTicketId == active.id || timerRunning) {
                                        timerRunning = false
                                        timerEndElapsedMs = 0L
                                        timerEndEpochMs = 0L
                                        onClearActiveTimer()
                                    }
                                },
                                testTag = "ex3_tear_stub"
                            )

                            // Gentle Payoff: Pressed Flower Keepsake Mat + Optional Mood After Stamps
                            AnimatedVisibility(visible = stubTorn) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    PressedFlowerKeepsakeMat(flowerKey = earnedFlower)

                                    Text(
                                        text = "How did that feel? (optional)",
                                        style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 1.sp),
                                        color = colors.inkSecondary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf("Lighter", "Same", "Glad I tried").forEach { feeling ->
                                            val selected = moodAfter == feeling
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("ex3_mood_after_$feeling")
                                                    .clickable {
                                                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                        moodAfter = if (selected) null else feeling
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                RubberInkStamp(
                                                    text = feeling,
                                                    inkColor = if (selected) colors.waxBotanicalSage else colors.inkMuted,
                                                    rotationDegrees = if (feeling == "Same") 1.5f else -1.5f,
                                                    pressed = selected,
                                                    modifier = Modifier.background(
                                                        if (selected) colors.sageLeaf.copy(alpha = 0.25f) else Color.Transparent,
                                                        RoundedCornerShape(4.dp)
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            if (!savedDone) {
                                                savedDone = true
                                                PaperHaptics.waxCrack(view, settings.hapticsEnabled)
                                                onSaveCompletion(
                                                    ActivityCompletionEntity(
                                                        ticketId = active.id,
                                                        ticketTitle = active.title,
                                                        completedAt = System.currentTimeMillis(),
                                                        specificTaskNote = smallTaskNote.trim().ifBlank { null },
                                                        moodBefore = moodBefore,
                                                        moodAfter = moodAfter,
                                                        flowerStickerKey = earnedFlower
                                                    )
                                                )
                                                selectedTicket = null
                                            }
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.sageLeafDeep,
                                            contentColor = Color(0xFFFAF6F0)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("ex3_save_completion")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Place Flower in Memory Box")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
    }

    // Tactile Ticket-Maker Form Bottom Sheet
    if (showCustomDialog) {
        var title by remember { mutableStateOf("") }
        var minutesText by remember { mutableStateOf("") }
        var selectedTags by remember { mutableStateOf(setOf("ANY")) }
        ModalBottomSheet(
            onDismissRequest = { showCustomDialog = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = colors.cardstockPrimary,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RubberInkStamp(
                    text = "Blank Ticket",
                    inkColor = colors.terracottaDeep,
                    rotationDegrees = -1f
                )
                Text(
                    text = "Write a Custom Ticket",
                    style = typo.cardCover,
                    color = colors.inkPrimary
                )
                Text(
                    text = "Add something comforting you love — like making masala chai, sitting on the balcony, or watering plants.",
                    style = typo.bodyUi.copy(fontSize = 13.5.sp),
                    color = colors.inkSecondary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Activity") },
                    placeholder = { Text("e.g., Make masala chai", color = colors.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.terracottaDeep,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ex3_custom_title_input")
                )
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { s -> minutesText = s.filter { it.isDigit() }.take(3) },
                    label = { Text("Optional gentle timer (minutes)") },
                    placeholder = { Text("e.g., 10", color = colors.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.terracottaDeep,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Best for (optional)",
                        style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                        color = colors.inkSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SeasonalAdaptationHelper.ticketSeasonTags.forEach { (tag, label) ->
                            val picked = tag in selectedTags
                            Surface(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    selectedTags = if (picked) {
                                        (selectedTags - tag).ifEmpty { setOf("ANY") }
                                    } else {
                                        if (tag == "ANY") setOf("ANY") else (selectedTags - "ANY") + tag
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (picked) colors.terracotta.copy(alpha = 0.22f) else colors.cardstockSecondary,
                                border = BorderStroke(
                                    0.9.dp,
                                    if (picked) colors.terracottaDeep else colors.hairline
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ex3_custom_tag_$tag")
                            ) {
                                Text(
                                    text = label,
                                    style = typo.bodyUi.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (picked) colors.terracottaDeep else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showCustomDialog = false },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Cancel", color = colors.inkSecondary) }
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                onAddCustomTicket(
                                    title.trim(),
                                    minutesText.toIntOrNull()?.takeIf { it > 0 },
                                    "terracotta",
                                    SeasonalAdaptationHelper.formatTags(selectedTags)
                                )
                                showCustomDialog = false
                            }
                        },
                        enabled = title.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.terracottaDeep,
                            contentColor = Color(0xFFFAF6F0)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ex3_custom_save_button")
                    ) { Text("Tuck in Pocket") }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun studioTokenColor(token: String): Color {
    val c = PaperStudio.colors
    return when (token) {
        "sage" -> c.sageLeafDeep
        "slate" -> c.dustySlateDeep
        "rose" -> c.dustyRoseDeep
        "brass" -> c.antiqueBrass
        else -> c.terracottaDeep
    }
}
