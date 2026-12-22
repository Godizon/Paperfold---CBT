package com.example.ui.cycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.sp
import com.example.data.ActivityCompletionEntity
import com.example.data.CycleLogEntity
import com.example.data.DailyComfortLogEntity
import com.example.data.PaperfoldSettings
import com.example.data.RegulationSessionEntity
import com.example.data.ThoughtCheckEntity
import com.example.data.ThoughtRecordEntity
import com.example.data.cycle.CycleDateUtils
import com.example.data.cycle.CyclePatternAnalyzer
import com.example.data.cycle.CyclePeriodHelper
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.ui.craft.BrassBrad
import com.example.ui.craft.PostageStampShape
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.DoubleSidedFoldBox
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val STRIP_DAYS_COUNT = 35

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleAlmanacSheet(
    settings: PaperfoldSettings,
    cycleState: CycleState,
    cycleLogs: List<CycleLogEntity>,
    dailyComfortLogs: List<DailyComfortLogEntity>,
    onDismiss: () -> Unit,
    onPeriodStartedToday: () -> Unit,
    onPeriodEndedToday: () -> Unit,
    onTogglePeriodDay: (Long) -> Unit,
    onSelectFlowLevel: (Long, String?) -> Unit,
    onToggleComfortTag: (Long, String) -> Unit,
    onSetManualSeasonOverride: (Long, CycleSeason?) -> Unit,
    onOpenGentleRestTicket: () -> Unit,
    thoughtChecks: List<ThoughtCheckEntity> = emptyList(),
    thoughtRecords: List<ThoughtRecordEntity> = emptyList(),
    activityCompletions: List<ActivityCompletionEntity> = emptyList(),
    regulationSessions: List<RegulationSessionEntity> = emptyList()
) {
    val colors = PaperStudio.colors
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val foldProgress = remember { Animatable(if (reducedMotion) 1f else 0.04f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            foldProgress.snapTo(1f)
        } else {
            foldProgress.snapTo(0.04f)
            sound.playPaperFold(volume = 0.36f)
            foldProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = androidx.compose.animation.core.CubicBezierEasing(0.18f, 0.78f, 0.22f, 1f))
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
        )
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.93f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            // Two offset paper leaves remain visible behind the main leaf, like a real folded card.
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 9.dp, start = 5.dp, end = 5.dp),
                shape = RoundedCornerShape(22.dp),
                color = if (colors.isDark) Color(0xFF332A25) else Color(0xFFD8C9B4),
                border = BorderStroke(0.8.dp, colors.antiqueBrass.copy(alpha = 0.38f)),
                shadowElevation = 2.dp
            ) {}
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                shape = RoundedCornerShape(21.dp),
                color = if (colors.isDark) Color(0xFF3A302A) else Color(0xFFE8DDCC),
                border = BorderStroke(0.8.dp, colors.hairline.copy(alpha = 0.7f)),
                shadowElevation = 4.dp
            ) {}
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val progress = foldProgress.value
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        cameraDistance = 28f * density
                        rotationX = if (reducedMotion) 0f else (1f - progress) * -68f
                        scaleY = if (reducedMotion) 1f else 0.12f + progress * 0.88f
                        alpha = if (reducedMotion) 1f else (0.35f + progress * 0.65f)
                    },
                shape = RoundedCornerShape(20.dp),
                color = colors.cardstockPrimary,
                border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.46f)),
                shadowElevation = 12.dp
            ) {
                Box(Modifier.fillMaxSize()) {
                    // A small washi hinge makes the top edge read as a physical fold.
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 5.dp)
                            .size(width = 52.dp, height = 9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.dustyRose.copy(alpha = if (colors.isDark) 0.34f else 0.48f))
                    )
                    CycleAlmanacContent(
                        settings = settings,
                        cycleState = cycleState,
                        cycleLogs = cycleLogs,
                        dailyComfortLogs = dailyComfortLogs,
                        onDismiss = onDismiss,
                        onPeriodStartedToday = onPeriodStartedToday,
                        onPeriodEndedToday = onPeriodEndedToday,
                        onTogglePeriodDay = onTogglePeriodDay,
                        onSelectFlowLevel = onSelectFlowLevel,
                        onToggleComfortTag = onToggleComfortTag,
                        onSetManualSeasonOverride = onSetManualSeasonOverride,
                        onOpenGentleRestTicket = onOpenGentleRestTicket,
                        thoughtChecks = thoughtChecks,
                        thoughtRecords = thoughtRecords,
                        activityCompletions = activityCompletions,
                        regulationSessions = regulationSessions,
                        modifier = Modifier.fillMaxSize().padding(top = 15.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CycleAlmanacContent(
    settings: PaperfoldSettings,
    cycleState: CycleState,
    cycleLogs: List<CycleLogEntity>,
    dailyComfortLogs: List<DailyComfortLogEntity>,
    onDismiss: () -> Unit,
    onPeriodStartedToday: () -> Unit,
    onPeriodEndedToday: () -> Unit,
    onTogglePeriodDay: (Long) -> Unit,
    onSelectFlowLevel: (Long, String?) -> Unit,
    onToggleComfortTag: (Long, String) -> Unit,
    onSetManualSeasonOverride: (Long, CycleSeason?) -> Unit,
    onOpenGentleRestTicket: () -> Unit,
    thoughtChecks: List<ThoughtCheckEntity> = emptyList(),
    thoughtRecords: List<ThoughtRecordEntity> = emptyList(),
    activityCompletions: List<ActivityCompletionEntity> = emptyList(),
    regulationSessions: List<RegulationSessionEntity> = emptyList(),
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current

    val todayEpochDay = remember { CycleDateUtils.todayEpochDay() }
    val stripDays = remember(todayEpochDay) {
        ((todayEpochDay - (STRIP_DAYS_COUNT - 1))..todayEpochDay).toList()
    }
    val loggedDays = remember(cycleLogs, cycleState.avgPeriodLength, todayEpochDay, stripDays) {
        CyclePeriodHelper.loggedPeriodDaysSet(
            cycleLogs = cycleLogs,
            avgPeriodLength = cycleState.avgPeriodLength,
            todayEpochDay = todayEpochDay,
            rangeStart = stripDays.first(),
            rangeEnd = stripDays.last()
        )
    }
    val isTodayPeriodLogged = loggedDays.contains(todayEpochDay) || cycleState.isOnPeriod

    val todayComfortLog = remember(dailyComfortLogs, todayEpochDay) {
        dailyComfortLogs.firstOrNull { it.epochDay == todayEpochDay }
    }
    val activeComfortTags = remember(todayComfortLog) {
        CyclePeriodHelper.parseComfortTags(todayComfortLog?.comfortTagsCsv.orEmpty())
    }
    val activeManualOverride = remember(todayComfortLog) {
        CycleSeason.fromStored(todayComfortLog?.manualSeasonOverride)
    }

    var showSeasonOverrideRow by remember(settings.irregularCycleMode) {
        mutableStateOf(settings.irregularCycleMode || activeManualOverride != null)
    }
    var suggestionDismissed by remember { mutableStateOf(false) }

    val hasGentleSuggestionTrigger = remember(activeComfortTags) {
        activeComfortTags.any { it in CyclePeriodHelper.gentleSuggestionTriggers }
    }

    // Re-show gentle slip if user taps another trigger after previously dismissing
    LaunchedEffect(activeComfortTags) {
        if (activeComfortTags.isEmpty()) {
            suggestionDismissed = false
        }
    }

    val stripState = rememberLazyListState(initialFirstVisibleItemIndex = (stripDays.size - 7).coerceAtLeast(0))
    LaunchedEffect(stripDays.size) {
        stripState.scrollToItem((stripDays.size - 1).coerceAtLeast(0))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .paperFiberGrain(seed = 773)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 26.dp)
            .testTag("cycle_almanac_sheet"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                RubberInkStamp(
                    text = "Botanical Almanac",
                    inkColor = colors.antiqueBrass,
                    rotationDegrees = -1.2f
                )
                Text(
                    text = "Your Quiet Rhythm",
                    style = typo.cardCover.copy(fontSize = 25.sp),
                    color = colors.inkPrimary
                )
            }
            IconButton(
                onClick = {
                    PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                    sound.playPageTurn()
                    onDismiss()
                },
                modifier = Modifier.testTag("almanac_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Botanical Almanac",
                    tint = colors.inkSecondary
                )
            }
        }

        // Three hinged cardstock leaves unfold into a small botanical pop-up spread.
        AlmanacPopUpSpread(
            reducedMotion = reducedMotion,
            modifier = Modifier.fillMaxWidth()
        )

        // Brass & Watercolor Season Wheel
        CycleSeasonWheel(
            cycleState = cycleState,
            irregularMode = settings.irregularCycleMode,
            hapticsEnabled = settings.hapticsEnabled
        )

        // Quick 1-Tap Period Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val startHighlighted = !cycleState.isOnPeriod
            Surface(
                onClick = {
                    PaperHaptics.waxCrack(view, settings.hapticsEnabled)
                    sound.playWaxCrack(volume = 0.38f)
                    onPeriodStartedToday()
                },
                shape = RoundedCornerShape(12.dp),
                color = if (startHighlighted) {
                    colors.waxOxbloodRose.copy(alpha = if (colors.isDark) 0.28f else 0.14f)
                } else {
                    colors.cardstockSecondary.copy(alpha = 0.5f)
                },
                border = BorderStroke(
                    width = if (startHighlighted) 1.3.dp else 0.9.dp,
                    color = if (startHighlighted) colors.waxOxbloodRose.copy(alpha = 0.8f) else colors.hairline
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("almanac_period_started_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colors.waxOxbloodRose)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (cycleState.isOnPeriod) "Rest day logged" else "Period started today",
                        style = typo.bodyUi.copy(
                            fontSize = 12.5.sp,
                            fontWeight = if (startHighlighted) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = colors.inkPrimary,
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = {
                    PaperHaptics.paperSettle(view, settings.hapticsEnabled)
                    sound.playSoftTick(volume = 0.22f)
                    onPeriodEndedToday()
                },
                shape = RoundedCornerShape(12.dp),
                color = if (cycleState.isOnPeriod) {
                    colors.cardstockPrimary
                } else {
                    colors.cardstockSecondary.copy(alpha = 0.35f)
                },
                border = BorderStroke(
                    width = if (cycleState.isOnPeriod) 1.2.dp else 0.9.dp,
                    color = if (cycleState.isOnPeriod) colors.antiqueBrass else colors.hairline
                ),
                modifier = Modifier
                    .weight(0.75f)
                    .minimumInteractiveComponentSize()
                    .testTag("almanac_period_ended_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Period ended",
                        style = typo.bodyUi.copy(
                            fontSize = 12.5.sp,
                            fontWeight = if (cycleState.isOnPeriod) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (cycleState.isOnPeriod) colors.inkPrimary else colors.inkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Scrollable Perforated Date-Stamp Strip (Last 35 days)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RECENT DAYS · TAP TO MARK",
                    style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 1.2.sp),
                    color = colors.inkMuted
                )
                Text(
                    text = "Last 35 days",
                    style = typo.bodyUi.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                    color = colors.inkMuted
                )
            }

            LazyRow(
                state = stripState,
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("almanac_date_strip")
            ) {
                itemsIndexed(stripDays, key = { _, day -> day }) { index, day ->
                    val isPeriod = loggedDays.contains(day)
                    val connectLeft = isPeriod && loggedDays.contains(day - 1L)
                    val connectRight = isPeriod && loggedDays.contains(day + 1L)
                    val isToday = day == todayEpochDay
                    val showMonth = index == 0 || CycleDateUtils.dayOfMonth(day) == 1

                    PerforatedDateStampTile(
                        epochDay = day,
                        isPeriod = isPeriod,
                        isToday = isToday,
                        showMonthLabel = showMonth,
                        connectLeft = connectLeft,
                        connectRight = connectRight,
                        reducedMotion = reducedMotion,
                        onClick = {
                            if (isPeriod) {
                                PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                                sound.playSoftTick(volume = 0.20f)
                            } else {
                                PaperHaptics.waxCrack(view, settings.hapticsEnabled)
                                sound.playWaxCrack(volume = 0.28f)
                            }
                            onTogglePeriodDay(day)
                        },
                        modifier = Modifier.testTag(if (isToday) "almanac_day_today" else "almanac_day_$day")
                    )
                }
            }
        }

        HorizontalDivider(color = colors.hairline.copy(alpha = 0.7f))

        // Collapsible Manual Season Override
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                        showSeasonOverrideRow = !showSeasonOverrideRow
                    }
                    .padding(vertical = 4.dp)
                    .testTag("almanac_override_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Today feels more like…",
                        style = typo.bodyWarm.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                        color = colors.inkPrimary
                    )
                    if (activeManualOverride != null) {
                        RubberInkStamp(
                            text = activeManualOverride.displayName.substringBefore(" "),
                            inkColor = resolveSeasonAccentInk(activeManualOverride, colors),
                            rotationDegrees = -1f
                        )
                    }
                }
                Icon(
                    imageVector = if (showSeasonOverrideRow) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (showSeasonOverrideRow) "Collapse season override" else "Expand season override",
                    tint = colors.inkMuted
                )
            }

            AnimatedVisibility(
                visible = showSeasonOverrideRow,
                enter = expandVertically(tween(if (reducedMotion) 180 else 260)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(160))
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val overrideChoices = listOf(
                        CycleSeason.REST_HEARTH to "Rest",
                        CycleSeason.FRESH_SHEET to "Fresh",
                        CycleSeason.FULL_BLOOM to "Bloom",
                        CycleSeason.SOFT_DUSK to "Dusk"
                    )
                    overrideChoices.forEach { (season, label) ->
                        val selected = activeManualOverride == season
                        val accent = resolveSeasonAccentInk(season, colors)
                        StampChoiceChip(
                            label = label,
                            selected = selected,
                            accent = accent,
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onSetManualSeasonOverride(todayEpochDay, season)
                            },
                            modifier = Modifier.testTag("almanac_override_${season.name}")
                        )
                    }
                    StampChoiceChip(
                        label = "Auto",
                        selected = activeManualOverride == null,
                        accent = colors.antiqueBrass,
                        onClick = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            onSetManualSeasonOverride(todayEpochDay, null)
                        },
                        modifier = Modifier.testTag("almanac_override_AUTO")
                    )
                }
            }
        }

        HorizontalDivider(color = colors.hairline.copy(alpha = 0.7f))

        // Flow Stamps (shown smoothly only on logged period days)
        AnimatedVisibility(
            visible = isTodayPeriodLogged,
            enter = expandVertically(spring(dampingRatio = 0.78f)) + fadeIn(tween(260)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(180))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FLOW TODAY",
                    style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 1.2.sp),
                    color = colors.waxOxbloodRose
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CyclePeriodHelper.flowOptions.forEach { (key, label) ->
                        val selected = todayComfortLog?.flowLevel == key
                        StampChoiceChip(
                            label = label,
                            selected = selected,
                            accent = colors.waxOxbloodRose,
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onSelectFlowLevel(todayEpochDay, key)
                            },
                            modifier = Modifier.testTag("almanac_flow_$key")
                        )
                    }
                }
            }
        }

        // Zero-Typing Multi-Select Comfort RubberInkStamp Chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "PHYSICAL COMFORT CHECK-IN",
                style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 1.2.sp),
                color = colors.inkMuted
            )
            Text(
                text = "Tap any that fit today — zero typing needed.",
                style = typo.bodyUi.copy(fontSize = 12.5.sp),
                color = colors.inkSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                CyclePeriodHelper.comfortOptions.forEachIndexed { idx, tag ->
                    val selected = activeComfortTags.contains(tag)
                    val stampTilt = if (idx % 2 == 0) -1.2f else 1.1f
                    val accent = when (tag) {
                        "Clear-headed", "Energetic" -> colors.sageLeafDeep
                        "Cramps", "Tender" -> if (colors.isDark) Color(0xFFD89AA0) else colors.waxOxbloodRose
                        else -> colors.terracottaDeep
                    }
                    Surface(
                        onClick = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            if (tag in CyclePeriodHelper.gentleSuggestionTriggers && !selected) {
                                suggestionDismissed = false
                            }
                            onToggleComfortTag(todayEpochDay, tag)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) accent.copy(alpha = if (colors.isDark) 0.28f else 0.16f) else Color.Transparent,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else colors.hairline
                        ),
                        modifier = Modifier
                            .graphicsLayer { rotationZ = stampTilt }
                            .minimumInteractiveComponentSize()
                            .testTag("almanac_comfort_$tag")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tag.uppercase(),
                                style = typo.stampMono.copy(
                                    fontSize = 9.8.sp,
                                    letterSpacing = 0.9.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (selected) accent else colors.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Smart Peeking Washi-Taped Kraft Suggestion Slip
        AnimatedVisibility(
            visible = hasGentleSuggestionTrigger && !suggestionDismissed,
            enter = if (reducedMotion) {
                fadeIn(tween(260))
            } else {
                slideInVertically(
                    initialOffsetY = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f)
                ) + fadeIn(tween(220))
            },
            exit = if (reducedMotion) {
                fadeOut(tween(180))
            } else {
                slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(tween(160))
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .testTag("almanac_gentle_suggestion_slip")
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.52f else 0.58f),
                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp)
                        .paperElevationShadow(elevationDp = 3.dp, shape = RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Want a gentler step right now?",
                                style = typo.bodyWarm.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                color = colors.inkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    suggestionDismissed = true
                                },
                                modifier = Modifier.testTag("almanac_suggestion_dismiss")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss suggestion",
                                    tint = colors.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                onOpenGentleRestTicket()
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.cardstockPrimary,
                            border = BorderStroke(0.9.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("almanac_suggestion_open_ticket")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Sit on the balcony / Warm drink",
                                    style = typo.bodyWarm.copy(fontSize = 13.5.sp),
                                    color = colors.inkPrimary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open gentle rest ticket",
                                    tint = colors.antiqueBrass,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                WashiTapeStrip(
                    color = colors.dustyRose,
                    rotationDegrees = -3.5f,
                    width = 56.dp,
                    height = 14.dp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        // Warm Brass-Pinned Gentle Pattern Memory Index Slip
        val patternResult = remember(
            cycleLogs,
            dailyComfortLogs,
            thoughtChecks,
            thoughtRecords,
            activityCompletions,
            regulationSessions,
            todayEpochDay
        ) {
            CyclePatternAnalyzer.analyze(
                cycleLogs = cycleLogs,
                comfortLogs = dailyComfortLogs,
                checks = thoughtChecks,
                records = thoughtRecords,
                completions = activityCompletions,
                sessions = regulationSessions,
                todayEpochDay = todayEpochDay
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .testTag("almanac_pattern_memory_card")
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.cardstockSecondary.copy(alpha = if (colors.isDark) 0.72f else 0.90f),
                border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.48f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 7.dp)
                    .paperElevationShadow(elevationDp = 2.dp, shape = RoundedCornerShape(14.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "GENTLE PATTERN MEMORY",
                        style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.1.sp),
                        color = colors.antiqueBrass
                    )
                    patternResult.observations.forEach { line ->
                        Text(
                            text = if (patternResult.hasEnoughCycles) "• $line" else line,
                            style = typo.bodyWarm.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                fontStyle = if (patternResult.hasEnoughCycles) FontStyle.Normal else FontStyle.Italic
                            ),
                            color = if (patternResult.hasEnoughCycles) colors.inkPrimary else colors.inkSecondary
                        )
                    }
                }
            }
            BrassBrad(
                size = 14.dp,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        Spacer(Modifier.height(2.dp))

        // Discreet offline non-medical footer
        Text(
            text = "A quiet comfort & mood rhythm guide — not a medical or contraception tracker. 100% offline.",
            style = typo.bodyUi.copy(
                fontSize = 11.5.sp,
                fontStyle = FontStyle.Italic,
                lineHeight = 16.sp
            ),
            color = colors.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StampChoiceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = if (colors.isDark) 0.28f else 0.16f) else colors.cardstockSecondary.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.9.dp,
            color = if (selected) accent else colors.hairline
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label.uppercase(),
                style = typo.stampMono.copy(
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                ),
                color = if (selected) accent else colors.inkSecondary,
                maxLines = 1
            )
        }
    }
}

/**
 * Postage-stamp perforated date tile with organic watercolor ink-bleed bloom animation
 * and hand-drawn connecting rose ribbon across consecutive period days.
 */
@Composable
private fun PerforatedDateStampTile(
    epochDay: Long,
    isPeriod: Boolean,
    isToday: Boolean,
    showMonthLabel: Boolean,
    connectLeft: Boolean,
    connectRight: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val stampShape = remember { PostageStampShape(toothSizeDp = 7.dp, toothDepthDp = 2.dp) }
    val dayNumber = remember(epochDay) { CycleDateUtils.dayOfMonth(epochDay) }
    val weekday = remember(epochDay) { CycleDateUtils.shortWeekday(epochDay) }
    val monthLabel = remember(epochDay) { CycleDateUtils.shortMonth(epochDay) }
    val roseInk = if (colors.isDark) Color(0xFFBC6A71) else colors.waxOxbloodRose

    // Watercolor ink-bleed scale bloom (0f -> 1.08f -> 1.0f) or calm fade in Gentle Motion
    val inkScale = remember { Animatable(if (isPeriod) 1f else 0f) }
    val inkAlpha by animateFloatAsState(
        targetValue = if (isPeriod) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 260 else 240),
        label = "period_ink_alpha"
    )

    LaunchedEffect(isPeriod, reducedMotion) {
        if (reducedMotion) {
            inkScale.snapTo(if (isPeriod) 1f else 0f)
        } else if (isPeriod) {
            inkScale.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 360
                    0f at 0
                    1.08f at 210
                    1.0f at 360
                }
            )
        } else {
            inkScale.animateTo(0f, tween(180))
        }
    }

    val blotPath = remember(epochDay) {
        val seed = ((epochDay % 997L).toInt()).toFloat() * 0.17f
        Path().apply {
            val steps = 28
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2.0 * PI
                val wobble = 0.86f + 0.11f * sin(theta * 3.0 + seed).toFloat() + 0.06f * cos(theta * 5.0 - seed).toFloat()
                val px = cos(theta).toFloat() * wobble
                val py = sin(theta).toFloat() * wobble
                if (i == 0) moveTo(px, py) else lineTo(px, py)
            }
            close()
        }
    }

    Box(
        modifier = modifier
            .width(50.dp)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        // Delicate connecting rose ink ribbon across consecutive period days
        if (connectLeft || connectRight) {
            Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                val cy = size.height / 2f
                val startX = if (connectLeft) 0f else size.width / 2f
                val endX = if (connectRight) size.width else size.width / 2f
                drawLine(
                    color = roseInk.copy(alpha = (if (colors.isDark) 0.42f else 0.30f) * inkAlpha),
                    start = Offset(startX, cy),
                    end = Offset(endX, cy),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (showMonthLabel) monthLabel else " ",
                style = typo.stampMono.copy(fontSize = 8.sp, letterSpacing = 0.6.sp),
                color = colors.antiqueBrass,
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 52.dp)
                    .clip(stampShape)
                    .background(
                        if (isToday) colors.cardstockSecondary else colors.cardstockPrimary.copy(alpha = 0.92f)
                    )
                    .border(
                        width = if (isToday) 1.4.dp else 0.8.dp,
                        color = when {
                            isPeriod -> roseInk.copy(alpha = 0.72f)
                            isToday -> colors.antiqueBrass
                            else -> colors.hairline
                        },
                        shape = stampShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Organic watercolor oxblood-rose blot behind the date number (zero per-frame alloc)
                if (inkAlpha > 0.01f && inkScale.value > 0.01f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val s = size.minDimension * 0.42f * inkScale.value
                        val cx = size.width / 2f
                        val cy = size.height * 0.56f
                        translate(left = cx, top = cy) {
                            scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
                                drawPath(
                                    path = blotPath,
                                    color = roseInk.copy(alpha = (if (colors.isDark) 0.48f else 0.30f) * inkAlpha)
                                )
                            }
                        }
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = weekday,
                        style = typo.stampMono.copy(fontSize = 8.5.sp),
                        color = if (isPeriod) roseInk else colors.inkMuted
                    )
                    Text(
                        text = "$dayNumber",
                        style = typo.bodyWarm.copy(
                            fontSize = 15.sp,
                            fontWeight = if (isPeriod || isToday) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (isPeriod) colors.inkPrimary else colors.inkSecondary
                    )
                    if (isToday) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .clip(CircleShape)
                                .background(colors.antiqueBrass)
                        )
                    } else {
                        Spacer(Modifier.height(4.5.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AlmanacPopUpSpread(
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    var hasOpened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { hasOpened = true }

    val leftAngle by animateFloatAsState(
        targetValue = if (hasOpened || reducedMotion) -8f else -82f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 155f),
        label = "almanac_left_leaf_open"
    )
    val rightAngle by animateFloatAsState(
        targetValue = if (hasOpened || reducedMotion) 8f else 82f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 155f),
        label = "almanac_right_leaf_open"
    )
    val centreAngle by animateFloatAsState(
        targetValue = if (hasOpened || reducedMotion) 0f else 76f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 135f),
        label = "almanac_centre_pop_up"
    )

    Box(
        modifier = modifier
            .height(116.dp)
            .testTag("almanac_popup_spread"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Folded concertina base and the three visible hinge seams.
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .height(13.dp)
                .align(Alignment.BottomCenter),
            shape = RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp),
            color = if (colors.isDark) Color(0xFF3A302A) else Color(0xFFD8C7AA),
            border = BorderStroke(0.8.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
            shadowElevation = 3.dp
        ) {}
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp)
                .height(100.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            DoubleSidedFoldBox(
                rotationY = leftAngle,
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp)
                    .align(Alignment.Bottom),
                front = {
                    AlmanacPopUpLeaf(
                        eyebrow = "NOTICE",
                        title = "Small signals",
                        detail = "Rest, energy, comfort",
                        colors = colors,
                        typo = typo,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                back = {
                    AlmanacPopUpLeaf(
                        eyebrow = "OBSERVE",
                        title = "Your notes",
                        detail = "A day at a time",
                        colors = colors,
                        typo = typo,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
            DoubleSidedFoldBox(
                rotationX = centreAngle,
                modifier = Modifier
                    .weight(1.12f)
                    .height(100.dp)
                    .align(Alignment.Bottom),
                front = {
                    AlmanacPopUpLeaf(
                        eyebrow = "BOTANICAL ALMANAC",
                        title = "Your quiet rhythm",
                        detail = "A gentle guide, never a rule",
                        colors = colors,
                        typo = typo,
                        centre = true,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                back = {
                    AlmanacPopUpLeaf(
                        eyebrow = "GENTLE PATTERNS",
                        title = "Notice, don't predict",
                        detail = "Your experience is individual",
                        colors = colors,
                        typo = typo,
                        centre = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
            DoubleSidedFoldBox(
                rotationY = rightAngle,
                modifier = Modifier
                    .weight(1f)
                    .height(78.dp)
                    .align(Alignment.Bottom),
                front = {
                    AlmanacPopUpLeaf(
                        eyebrow = "REMEMBER",
                        title = "Patterns, not rules",
                        detail = "Only what you log",
                        colors = colors,
                        typo = typo,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                back = {
                    AlmanacPopUpLeaf(
                        eyebrow = "KEEP",
                        title = "Your own pace",
                        detail = "Private on this phone",
                        colors = colors,
                        typo = typo,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        }
        // Brass brads make the hinges legible as physical joints, not floating cards.
        BrassBrad(
            size = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = (-2).dp, y = 4.dp)
        )
    }
}

@Composable
private fun AlmanacPopUpLeaf(
    eyebrow: String,
    title: String,
    detail: String,
    colors: com.example.ui.theme.PaperColors,
    typo: com.example.ui.theme.PaperTypographyTokens,
    centre: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(
            topStart = if (centre) 12.dp else 8.dp,
            topEnd = if (centre) 12.dp else 8.dp,
            bottomStart = 3.dp,
            bottomEnd = 3.dp
        ),
        color = if (centre) colors.cardstockPrimary else colors.cardstockSecondary,
        border = BorderStroke(
            if (centre) 1.dp else 0.75.dp,
            colors.antiqueBrass.copy(alpha = if (centre) 0.62f else 0.42f)
        ),
        shadowElevation = if (centre) 5.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .paperFiberGrain(seed = eyebrow.hashCode())
                .padding(horizontal = if (centre) 7.dp else 5.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = eyebrow,
                style = typo.stampMono.copy(fontSize = if (centre) 7.sp else 6.sp, letterSpacing = 0.6.sp),
                color = colors.antiqueBrass,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = title,
                style = typo.cardCover.copy(fontSize = if (centre) 12.sp else 10.sp),
                color = colors.inkPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = detail,
                style = typo.bodyUi.copy(fontSize = if (centre) 8.sp else 7.sp),
                color = colors.inkSecondary,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
