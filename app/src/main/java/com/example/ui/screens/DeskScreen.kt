package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.PaperfoldSettings
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.ui.AppDestination
import com.example.ui.cycle.SeasonalAdaptationHelper
import com.example.ui.cycle.SeasonalRippleOverlay
import com.example.ui.cycle.resolveSeasonalDeskPalette
import com.example.ui.components.TiltState
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PerforatedTicketShape
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.TornSlipShape
import com.example.ui.craft.TwineRibbon
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.WaxSealButton
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.TiltOffset
import com.example.ui.motion.foilShimmer
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue

const val UMMAAS_GREETING_PREFIX = "Ummaas"

fun resolveDeskGreeting(settings: PaperfoldSettings, fallbackGreeting: String): String {
    val cleanName = settings.ummaasUserName.trim()
    return if (settings.ummaasModeEnabled && cleanName.isNotEmpty()) {
        "$UMMAAS_GREETING_PREFIX $cleanName"
    } else {
        fallbackGreeting
    }
}

private enum class EnvelopeArchetype { GATEFOLD, ACCORDION, TICKET_POCKET, LOTUS_BIFOLD }

private data class DeskEnvelopeSpec(
    val number: String,
    val title: String,
    val subtitle: String,
    val stampLabel: String,
    val paceLabel: String,
    val archetype: EnvelopeArchetype,
    val icon: ImageVector,
    val destination: AppDestination,
    val highlightBadge: String? = null
)

/**
 * Home Screen — "The Keepsake Desk"
 * Features time-of-day editorial greeting, swallowtail swaying SOS bookmark ribbon,
 * fanned carousel of 4 distinct handcrafted envelopes with shared launch transition,
 * unfolding triage paper tag, and brass-locked Secret Pocket Notes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeskScreen(
    settings: PaperfoldSettings,
    tilt: TiltState,
    secretUnlockedCount: Int,
    secretTotalCount: Int,
    totalMemoriesCount: Int,
    onOpenCard: (AppDestination) -> Unit,
    onOpenSecretNotes: () -> Unit,
    onOpenGuide: () -> Unit = {},
    hasSeasonSecretNote: Boolean = false,
    cycleState: CycleState = CycleState(),
    onOpenAlmanac: () -> Unit = {},
    onOpenTurntable: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val studioTilt = if (reducedMotion) TiltOffset() else TiltOffset(tilt.x, tilt.y)

    var showTriageFan by remember { mutableStateOf(false) }
    var launchingPage by remember { mutableStateOf<Int?>(null) }
    var sosPulling by remember { mutableStateOf(false) }

    val applySeasonalTint = cycleState.isEnabled && settings.subtleSeasonalTint
    val activeSeasonForTheme = if (applySeasonalTint) cycleState.season else CycleSeason.CLASSIC
    val seasonalPalette = remember(activeSeasonForTheme, colors, cycleState.isLateLutealPms) {
        resolveSeasonalDeskPalette(activeSeasonForTheme, colors, cycleState.isLateLutealPms)
    }
    val animatedWashTint by animateColorAsState(
        targetValue = seasonalPalette.washTint,
        animationSpec = tween(durationMillis = if (reducedMotion) 260 else 650),
        label = "desk_seasonal_wash"
    )
    val spotlightBreather = remember(cycleState, settings.autoAdaptDeskAndCards) {
        SeasonalAdaptationHelper.shouldSpotlightBreather(cycleState, settings.autoAdaptDeskAndCards)
    }
    val highlightSteps = remember(cycleState, settings.autoAdaptDeskAndCards) {
        SeasonalAdaptationHelper.shouldHighlightSteps(cycleState, settings.autoAdaptDeskAndCards)
    }

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet night"
        }
    }
    val isUmmaasActive = settings.ummaasModeEnabled && settings.ummaasUserName.trim().isNotEmpty()
    val displayGreeting = remember(settings.ummaasModeEnabled, settings.ummaasUserName, greeting) {
        resolveDeskGreeting(settings, greeting)
    }
    val dateStamp = remember {
        SimpleDateFormat("EEE · MMM d", Locale.getDefault()).format(Date()).uppercase()
    }
    val subtitleText = if (cycleState.isEnabled && settings.autoAdaptDeskAndCards) {
        resolveSeasonalDeskPalette(cycleState.season, colors, cycleState.isLateLutealPms).subtitleText
    } else {
        "Your quiet desk is always here."
    }
    val quietNoteText = if (spotlightBreather) {
        resolveSeasonalDeskPalette(cycleState.season, colors, cycleState.isLateLutealPms).quietNoteAboveCards
    } else null

    val envelopes = remember(highlightSteps, spotlightBreather) {
        val breather = DeskEnvelopeSpec(
            number = "01",
            title = "Take a Breather",
            subtitle = "One-tap pause, soft breath, and a calm note to share.",
            stampLabel = "SOS",
            paceLabel = "No typing",
            archetype = EnvelopeArchetype.LOTUS_BIFOLD,
            icon = Icons.Outlined.Spa,
            destination = AppDestination.Exercise4PopupSos,
            highlightBadge = if (spotlightBreather) "Gentle pick" else null
        )
        val steps = DeskEnvelopeSpec(
            number = "02",
            title = "Small Gentle Steps",
            subtitle = "Pull one kind ticket for low-energy days.",
            stampLabel = "ENERGY",
            paceLabel = "No typing",
            archetype = EnvelopeArchetype.TICKET_POCKET,
            icon = Icons.Outlined.ConfirmationNumber,
            destination = AppDestination.Exercise3PocketDeck,
            highlightBadge = if (highlightSteps) "Fresh picks ready" else null
        )
        val check = DeskEnvelopeSpec(
            number = "03",
            title = "Pause & Check",
            subtitle = "Slow down a rushing assumption with a steadier look.",
            stampLabel = "CALM",
            paceLabel = "When calmer",
            archetype = EnvelopeArchetype.GATEFOLD,
            icon = Icons.Outlined.Eco,
            destination = AppDestination.Exercise1Gatefold
        )
        val record = DeskEnvelopeSpec(
            number = "04",
            title = "Unfold the Thought",
            subtitle = "Weigh both sides gently inside a stitched booklet.",
            stampLabel = "CLARITY",
            paceLabel = "When calmer",
            archetype = EnvelopeArchetype.ACCORDION,
            icon = Icons.Outlined.AutoStories,
            destination = AppDestination.Exercise2Accordion
        )
        if (highlightSteps) {
            listOf(steps, check, record, breather)
        } else {
            listOf(breather, steps, check, record)
        }
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { envelopes.size })

    androidx.compose.runtime.LaunchedEffect(highlightSteps, spotlightBreather) {
        if (cycleState.isEnabled && settings.autoAdaptDeskAndCards && pagerState.currentPage != 0) {
            pagerState.animateScrollToPage(0)
        }
    }

    // Gentle ambient sway on the pinned SOS swallowtail ribbon (±1.5° every ~5s)
    val ribbonSway = if (reducedMotion) 0f else {
        val inf = rememberInfiniteTransition(label = "sos_ribbon_sway")
        val deg by inf.animateFloat(
            initialValue = -1.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(tween(5000, easing = EaseInOutSine), RepeatMode.Reverse),
            label = "ribbon_deg"
        )
        deg
    }

    val sosPullOffset by animateDpAsState(
        targetValue = if (sosPulling) 18.dp else 0.dp,
        animationSpec = tween(160, easing = PaperMotionSpecs.EnvelopeSlideEase),
        label = "sos_pull"
    )
    val sosVeilAlpha by animateFloatAsState(
        targetValue = if (sosPulling) 0.92f else 0f,
        animationSpec = tween(220),
        label = "sos_veil"
    )

    fun launchEnvelope(page: Int, destination: AppDestination) {
        if (launchingPage != null) return
        PaperHaptics.claspClick(view, settings.hapticsEnabled)
        if (reducedMotion) {
            onOpenCard(destination)
            return
        }
        launchingPage = page
        scope.launch {
            delay(240L)
            onOpenCard(destination)
            launchingPage = null
        }
    }

    fun triggerSosRibbon() {
        if (sosPulling) return
        PaperHaptics.softTick(view, settings.hapticsEnabled)
        sosPulling = true
        scope.launch {
            delay(if (reducedMotion) 80L else 240L)
            onOpenCard(AppDestination.Exercise4PopupSos)
            sosPulling = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(animatedWashTint)
    ) {
        // Gentle radiating watercolor ripple when the active season turns
        SeasonalRippleOverlay(
            season = activeSeasonForTheme,
            tintColor = seasonalPalette.accentSoft,
            enabled = applySeasonalTint
        )

        // Subtle pressed botanical corner art tucked safely into the margin (never overlaps date stamp)
        AnimatedContent(
            targetState = Pair(seasonalPalette.botanical, seasonalPalette.accentInk),
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(220))
                } else {
                    (fadeIn(tween(420)) + scaleIn(initialScale = 0.9f, animationSpec = tween(420))) togetherWith
                        (fadeOut(tween(340)) + scaleOut(targetScale = 1.08f, animationSpec = tween(340)))
                }
            },
            label = "desk_corner_botanical",
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-34).dp, y = (-30).dp)
        ) { (botanical, accent) ->
            PressedBotanical(
                kind = botanical,
                size = 86.dp,
                tint = accent.copy(alpha = 0.14f),
                modifier = Modifier.rotate(142f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Greeting & Date Stamp + Scrollable Swallowtail SOS Silk Ribbon (never overlaps scrolled content)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(start = 22.dp, end = 18.dp, top = 16.dp)
            ) {
                Column(modifier = Modifier.padding(end = 104.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RubberInkStamp(
                            text = dateStamp,
                            inkColor = colors.inkMuted,
                            rotationDegrees = -1.2f
                        )
                        if (cycleState.isEnabled) {
                            val pillText = when {
                                settings.irregularCycleMode && cycleState.isOnPeriod -> "Rest day · Almanac"
                                settings.irregularCycleMode -> "${cycleState.season.displayName.substringBefore(" ")} · Almanac"
                                cycleState.cycleDay != null -> "Day ${cycleState.cycleDay} · ${cycleState.season.displayName}"
                                else -> "Botanical Almanac"
                            }
                            val pillInk = seasonalPalette.accentInk
                            Surface(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    onOpenAlmanac()
                                },
                                shape = RoundedCornerShape(4.dp),
                                color = pillInk.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                                border = BorderStroke(1.dp, pillInk.copy(alpha = 0.58f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("desk_almanac_stamp")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(pillInk)
                                    )
                                    Text(
                                        text = pillText.uppercase(),
                                        style = typo.stampMono.copy(fontSize = 9.5.sp, letterSpacing = 0.9.sp),
                                        color = pillInk,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (totalMemoriesCount > 0) {
                            RubberInkStamp(
                                text = "$totalMemoriesCount saved",
                                inkColor = colors.antiqueBrass,
                                rotationDegrees = 1.5f
                            )
                        }
                        RubberInkStamp(
                            text = "Guide",
                            inkColor = colors.sageLeafDeep,
                            rotationDegrees = 1.1f,
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onOpenGuide()
                            },
                            modifier = Modifier.testTag("desk_guide_button")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    AnimatedContent(
                        targetState = Pair(displayGreeting, isUmmaasActive),
                        transitionSpec = {
                            if (reducedMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(280)) togetherWith fadeOut(tween(200))
                            }
                        },
                        label = "desk_greeting_transition"
                    ) { (text, ummaasOn) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = text,
                                style = typo.displayTitle.copy(fontSize = 36.sp),
                                color = colors.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .testTag("desk_greeting_text")
                            )
                            if (ummaasOn) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = "Ummaas greeting active",
                                    tint = colors.waxOxbloodRose,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .padding(top = 2.dp)
                                        .testTag("desk_greeting_heart")
                                )
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = subtitleText,
                        transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                        label = "desk_subtitle_transition"
                    ) { sub ->
                        Text(
                            text = sub,
                            style = typo.handwrittenAccent.copy(fontSize = 22.sp),
                            color = colors.inkSecondary
                        )
                    }
                }

                // Swallowtail SOS Silk Ribbon anchored inside header so it clears scrolled content cleanly
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = (-22).dp + sosPullOffset)
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            rotationZ = ribbonSway
                        }
                        .testTag("sos_ribbon_button")
                        .minimumInteractiveComponentSize()
                        .semantics { contentDescription = "Need a moment? Pull ribbon to open calming SOS card" }
                        .clickable(role = Role.Button) { triggerSosRibbon() }
                ) {
                    SwallowtailSilkRibbon(
                        label = "Need a moment?",
                        color = colors.dustyRose,
                        deepColor = colors.waxOxbloodRose,
                        tilt = studioTilt
                    )
                }
            }

            AnimatedVisibility(visible = !quietNoteText.isNullOrBlank()) {
                Text(
                    text = quietNoteText.orEmpty(),
                    style = typo.bodyUi.copy(fontSize = 12.5.sp, fontStyle = FontStyle.Italic),
                    color = seasonalPalette.accentInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .testTag("desk_quiet_season_note")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Centerpiece — Fanned Horizontal Carousel of 4 Distinct Handcrafted Envelopes
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 46.dp),
                pageSpacing = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(352.dp)
            ) { page ->
                val spec = envelopes[page]
                val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
                val isLaunchingThis = launchingPage == page
                val isNeighborLaunching = launchingPage != null && launchingPage != page

                val launchScale by animateFloatAsState(
                    targetValue = if (isLaunchingThis) 1.08f else 1f,
                    animationSpec = tween(220, easing = PaperMotionSpecs.EnvelopeSlideEase),
                    label = "env_launch_scale"
                )
                val neighborDrop by animateFloatAsState(
                    targetValue = if (isNeighborLaunching) 1f else 0f,
                    animationSpec = tween(220, easing = PaperMotionSpecs.EnvelopeSlideEase),
                    label = "env_neighbor_drop"
                )

                val baseScale = lerp(0.90f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                val baseAlpha = lerp(0.92f, 1.0f, 1f - pageOffset.coerceIn(0f, 1f))
                val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                val fanAngle = (signedOffset * 6f).coerceIn(-6f, 6f)

                CraftEnvelopeCard(
                    spec = spec,
                    tilt = studioTilt,
                    isCentered = pageOffset < 0.35f,
                    isLaunching = isLaunchingThis,
                    hapticsEnabled = settings.hapticsEnabled,
                    onClick = { launchEnvelope(page, spec.destination) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = baseScale * launchScale
                            scaleY = baseScale * launchScale
                            rotationZ = if (reducedMotion || isLaunchingThis) 0f else fanAngle
                            translationX = if (reducedMotion) 0f else studioTilt.x * -5f * (1f - pageOffset.coerceIn(0f, 1f))
                            translationY = neighborDrop * 40.dp.toPx() +
                                if (reducedMotion) 0f else studioTilt.y * -3f * (1f - pageOffset.coerceIn(0f, 1f))
                            alpha = (baseAlpha * (1f - neighborDrop)).coerceIn(0f, 1f)
                        }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subtle Wax Dot Pager Indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                envelopes.forEachIndexed { idx, spec ->
                    val selected = pagerState.currentPage == idx
                    val dotColor = when (spec.archetype) {
                        EnvelopeArchetype.GATEFOLD -> colors.waxBotanicalSage
                        EnvelopeArchetype.ACCORDION -> colors.waxSlateInk
                        EnvelopeArchetype.TICKET_POCKET -> colors.waxOchreClay
                        EnvelopeArchetype.LOTUS_BIFOLD -> colors.waxOxbloodRose
                    }
                    Box(
                        modifier = Modifier
                            .size(width = if (selected) 24.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(if (selected) dotColor else colors.hairline)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Right Now vs Later quick-access banner + Zero-Typing Crumple & Toss slip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RIGHT NOW · NO TYPING",
                        style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.4.sp),
                        color = colors.dustyRoseDeep
                    )
                    Text(
                        text = "NOTHING SAVED",
                        style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 1.2.sp),
                        color = colors.inkMuted
                    )
                }
                Surface(
                    onClick = {
                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                        onOpenCard(AppDestination.CrumpleAndToss)
                    },
                    shape = TornSlipShape(seed = 29, tearAmplitudeDp = 2.8.dp),
                    color = colors.cardstockPrimary,
                    border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .paperElevationShadow(3.dp, shape = TornSlipShape(seed = 29, tearAmplitudeDp = 2.8.dp))
                        .paperFiberGrain()
                        .testTag("desk_crumple_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Crumple & Toss",
                                style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Quick snap release — no questions, no postmortem.",
                                style = typo.bodyUi.copy(fontSize = 12.5.sp),
                                color = colors.inkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Crumple & Toss",
                            tint = colors.terracottaDeep,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // "Not sure which card?" Triage Kraft Paper Tag pinned with Washi Tape
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.TopCenter) {
                    Surface(
                        onClick = {
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                            showTriageFan = !showTriageFan
                        },
                        shape = TornSlipShape(seed = 19, tearAmplitudeDp = 2.6.dp),
                        color = colors.cardstockKraft,
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier = Modifier
                            .testTag("triage_chip")
                            .padding(top = 6.dp)
                            .graphicsLayer { rotationZ = if (showTriageFan) 0f else -1.5f }
                            .paperElevationShadow(3.dp, shape = TornSlipShape(seed = 19, tearAmplitudeDp = 2.6.dp))
                            .paperFiberGrain()
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Not sure which card?",
                                style = typo.bodyWarm.copy(fontSize = 15.sp),
                                color = colors.inkPrimary
                            )
                            Icon(
                                imageVector = if (showTriageFan) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (showTriageFan) "Fold triage options" else "Unfold triage options",
                                tint = colors.inkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    WashiTapeStrip(
                        color = colors.sageLeaf,
                        rotationDegrees = 4f,
                        width = 48.dp,
                        height = 13.dp
                    )
                }

                // Gentle grouped paper fan: Right Now (No Typing) vs Later (When Calmer)
                AnimatedVisibility(
                    visible = showTriageFan,
                    enter = expandVertically(spring(dampingRatio = 0.78f)) + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "FOR RIGHT NOW (NO TYPING)",
                            style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.4.sp),
                            color = colors.dustyRoseDeep,
                            modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                        )
                        TriagePaperStrip(
                            quote = "“Overwhelmed / irritated right now”",
                            target = "Take a Breather",
                            accent = colors.dustyRose,
                            angle = 1.0f,
                            onClick = { onOpenCard(AppDestination.Exercise4PopupSos) }
                        )
                        TriagePaperStrip(
                            quote = "“Just annoyed — want to snap & drop it”",
                            target = "Crumple & Toss",
                            accent = colors.terracotta,
                            angle = -0.9f,
                            onClick = { onOpenCard(AppDestination.CrumpleAndToss) }
                        )
                        TriagePaperStrip(
                            quote = "“Low energy / withdrawn”",
                            target = "Small Gentle Steps",
                            accent = colors.kraftAccent,
                            angle = 0.6f,
                            onClick = { onOpenCard(AppDestination.Exercise3PocketDeck) }
                        )
                        Text(
                            text = "FOR LATER, WHEN CALMER (WRITING)",
                            style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.4.sp),
                            color = colors.inkMuted,
                            modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                        )
                        TriagePaperStrip(
                            quote = "“My head is spiraling / assuming”",
                            target = "Pause & Check",
                            accent = colors.sageLeaf,
                            angle = -1.1f,
                            onClick = { onOpenCard(AppDestination.Exercise1Gatefold) }
                        )
                        TriagePaperStrip(
                            quote = "“I want to write it all out”",
                            target = "Unfold the Thought",
                            accent = colors.dustySlate,
                            angle = 0.8f,
                            onClick = { onOpenCard(AppDestination.Exercise2Accordion) }
                        )
                    }
                }
            }

            // Optional PMS Context Note when enabled in Settings
            AnimatedVisibility(visible = settings.showPmsContext) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardstockSecondary,
                    border = BorderStroke(1.dp, colors.terracotta.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp)
                ) {
                    Text(
                        text = "Gentle reminder: on lower-energy or PMS days, reduced motivation is common. One tiny step is enough.",
                        style = typo.bodyUi.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                        color = colors.inkSecondary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Secret Pocket Notes (Heartfelt Gifting Layer)
            val showSecretSeasonGlow = cycleState.isEnabled && hasSeasonSecretNote
            val secretShimmerX = if (showSecretSeasonGlow && !reducedMotion) {
                val secretShimmerTransition = rememberInfiniteTransition(label = "secret_note_shimmer")
                val x by secretShimmerTransition.animateFloat(
                    initialValue = -0.55f,
                    targetValue = 0.55f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 4200, easing = EaseInOutSine),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "secret_note_shimmer_x"
                )
                x
            } else {
                0.15f
            }
            val secretBorderAlpha = if (showSecretSeasonGlow) 0.92f else 0.65f
            val secretBorderColor = if (showSecretSeasonGlow) colors.brassHighlight else colors.antiqueBrass

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp)
            ) {
                Surface(
                    onClick = {
                        PaperHaptics.claspClick(view, settings.hapticsEnabled)
                        onOpenSecretNotes()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.7f else 0.85f),
                    border = BorderStroke(
                        if (showSecretSeasonGlow) 1.25.dp else 1.dp,
                        secretBorderColor.copy(alpha = secretBorderAlpha)
                    ),
                    modifier = Modifier
                        .testTag("secret_pocket_notes_card")
                        .fillMaxWidth()
                        .paperElevationShadow(3.dp, shape = RoundedCornerShape(16.dp))
                        .paperFiberGrain()
                        .foilShimmer(
                            tiltX = if (reducedMotion) 0.15f else secretShimmerX,
                            tiltY = studioTilt.y,
                            highlightColor = colors.brassHighlight,
                            enabled = showSecretSeasonGlow && !reducedMotion
                        )
                        .stitchedBorder(insetDp = 6.dp, cornerRadiusDp = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.antiqueBrass.copy(alpha = if (showSecretSeasonGlow) 0.34f else 0.25f))
                                .border(1.dp, secretBorderColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = colors.waxOxbloodRose, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Secret Pocket Notes", style = typo.bodyWarm.copy(fontSize = 15.5.sp), color = colors.inkPrimary)
                            Text(
                                text = "$secretUnlockedCount of $secretTotalCount letters opened",
                                style = typo.stampMono.copy(fontSize = 10.sp),
                                color = colors.inkSecondary
                            )
                            if (showSecretSeasonGlow) {
                                Text(
                                    text = "A warm note for today",
                                    style = typo.bodyUi.copy(
                                        fontSize = 11.sp,
                                        fontStyle = FontStyle.Italic,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = if (colors.isDark) colors.brassHighlight else colors.waxOxbloodRose,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .testTag("desk_secret_season_whisper")
                                )
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Secret Pocket Notes",
                            tint = colors.brassShadow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                WashiTapeStrip(
                    color = colors.dustyRose,
                    rotationDegrees = -6f,
                    width = 46.dp,
                    height = 12.dp,
                    floralDots = true,
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = (-18).dp, y = (-5).dp)
                )
            }

            if (settings.musicEnabled) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    onClick = {
                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                        onOpenTurntable()
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardstockPrimary.copy(alpha = if (colors.isDark) 0.78f else 0.92f),
                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 24.dp)
                        .paperElevationShadow(2.dp, shape = RoundedCornerShape(16.dp))
                        .paperFiberGrain(seed = 711)
                        .stitchedBorder(insetDp = 5.dp, cornerRadiusDp = 12.dp)
                        .testTag("desk_turntable_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.antiqueBrass.copy(alpha = 0.22f))
                                .border(1.dp, colors.antiqueBrass.copy(alpha = 0.75f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Album,
                                contentDescription = null,
                                tint = colors.inkPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Turntable",
                                style = typo.bodyWarm.copy(fontSize = 15.5.sp),
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Music & cozy rain",
                                style = typo.stampMono.copy(fontSize = 10.sp),
                                color = colors.inkSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Turntable",
                            tint = colors.brassShadow,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Calming Dusty Rose veil stretch when pulling the SOS ribbon
        if (sosVeilAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.dustyRose.copy(alpha = sosVeilAlpha))
            )
        }
    }
}

@Composable
private fun SwallowtailSilkRibbon(
    label: String,
    color: Color,
    deepColor: Color,
    tilt: TiltOffset
) {
    Box(
        modifier = Modifier
            .width(86.dp)
            .height(106.dp)
            .foilShimmer(tilt.x, tilt.y, highlightColor = Color(0xFFFFF0F0))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val notch = 16.dp.toPx()
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(w * 0.5f, h - notch)
                lineTo(0f, h)
                close()
            }
            // Subtle warm umber shadow underneath ribbon
            drawPath(
                path = Path().apply {
                    moveTo(3f, 0f)
                    lineTo(w + 3f, 0f)
                    lineTo(w + 3f, h + 4f)
                    lineTo(w * 0.5f + 3f, h - notch + 4f)
                    lineTo(3f, h + 4f)
                    close()
                },
                color = Color(0xFF3E2D20).copy(alpha = 0.22f)
            )
            drawPath(
                path = path,
                brush = Brush.verticalGradient(listOf(deepColor.copy(alpha = 0.88f), color))
            )
            // Subtle stitched gold edge lines
            drawLine(Color.White.copy(alpha = 0.35f), Offset(6.dp.toPx(), 0f), Offset(6.dp.toPx(), h - 5.dp.toPx()), 1.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.35f), Offset(w - 6.dp.toPx(), 0f), Offset(w - 6.dp.toPx(), h - 5.dp.toPx()), 1.dp.toPx())
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, bottom = 22.dp, start = 8.dp, end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Outlined.Spa, contentDescription = null, tint = Color(0xFFFAF6F0), modifier = Modifier.size(16.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = PaperStudio.typography.bodyUi.copy(fontSize = 11.sp, lineHeight = 13.sp),
                color = Color(0xFFFAF6F0),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CraftEnvelopeCard(
    spec: DeskEnvelopeSpec,
    tilt: TiltOffset,
    isCentered: Boolean,
    isLaunching: Boolean,
    hapticsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    val (surfaceColor, accentColor, sealColor) = when (spec.archetype) {
        EnvelopeArchetype.GATEFOLD -> Triple(colors.cardstockPrimary, colors.sageLeaf, colors.waxBotanicalSage)
        EnvelopeArchetype.ACCORDION -> Triple(colors.cardstockPrimary, colors.dustySlate, colors.waxSlateInk)
        EnvelopeArchetype.TICKET_POCKET -> Triple(colors.cardstockKraft, colors.terracotta, colors.waxOchreClay)
        EnvelopeArchetype.LOTUS_BIFOLD -> Triple(colors.cardstockPrimary, colors.dustyRose, colors.waxOxbloodRose)
    }

    Box(modifier = modifier) {
        // Playful peeking tickets ONLY on Exercise 3 (Ticket Pocket)
        if (spec.archetype == EnvelopeArchetype.TICKET_POCKET) {
            val peekingAngles = listOf(-8f, 1f, 9f)
            val peekingOffsets = listOf((-42).dp, 0.dp, 42.dp)
            val peekingLabels = listOf("Walk", "Music", "Task")
            peekingLabels.forEachIndexed { idx, txt ->
                Surface(
                    shape = PerforatedTicketShape(notchRadiusDp = 5.dp, scallopCountVertical = 4, scallopDepthDp = 2.dp),
                    color = if (idx == 1) colors.cardstockPrimary else colors.cardstockSecondary,
                    border = BorderStroke(0.8.dp, colors.hairline),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = peekingOffsets[idx], y = (-12 + (idx % 2) * -6).dp)
                        .rotate(peekingAngles[idx])
                        .size(width = 74.dp, height = 54.dp)
                        .paperElevationShadow(2.dp, shape = PerforatedTicketShape(5.dp, 4, 2.dp))
                ) {
                    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.padding(top = 8.dp)) {
                        Text(txt.uppercase(), style = typo.stampMono.copy(fontSize = 8.sp), color = colors.inkSecondary)
                    }
                }
            }
        }

        // Main handcrafted envelope body
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = surfaceColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (spec.archetype == EnvelopeArchetype.TICKET_POCKET) 14.dp else 0.dp)
                .paperElevationShadow(
                    elevationDp = if (isLaunching) 12.dp else if (isCentered) 8.dp else 4.dp,
                    rotationDegrees = if (isLaunching) 18f else 0f,
                    shape = RoundedCornerShape(20.dp)
                )
                .paperFiberGrain()
                .stitchedBorder(insetDp = 9.dp, cornerRadiusDp = 14.dp)
                .testTag("envelope_card_${spec.number}")
                .clickable(onClick = onClick)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Bespoke silhouette art per card archetype
                when (spec.archetype) {
                    EnvelopeArchetype.GATEFOLD -> {
                        // Twin vertical Sage Leaf flaps closed down the middle
                        Row(Modifier.fillMaxWidth().height(172.dp)) {
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(accentColor.copy(alpha = 0.28f))
                            )
                            Box(
                                Modifier
                                    .width(1.2.dp)
                                    .fillMaxSize()
                                    .background(accentColor.copy(alpha = 0.6f))
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(accentColor.copy(alpha = 0.22f))
                            )
                        }
                    }

                    EnvelopeArchetype.ACCORDION -> {
                        // Subtle concertina stripe band + curved cotton twine bow
                        Column(Modifier.fillMaxWidth().padding(top = 56.dp)) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .background(accentColor.copy(alpha = 0.16f))
                            )
                        }
                        Box(Modifier.align(Alignment.TopCenter).padding(top = 112.dp)) {
                            TwineRibbon(isUntied = isLaunching, twineColor = colors.antiqueBrass.copy(alpha = 0.9f))
                        }
                    }

                    EnvelopeArchetype.TICKET_POCKET -> {
                        // Die-cut kraft pocket thumb notch
                        Canvas(Modifier.fillMaxWidth().height(34.dp)) {
                            val notch = Path().apply {
                                moveTo(size.width / 2f - 30.dp.toPx(), 0f)
                                quadraticTo(size.width / 2f, 26.dp.toPx(), size.width / 2f + 30.dp.toPx(), 0f)
                            }
                            drawPath(notch, color = colors.deskBackdrop)
                            drawPath(notch, color = colors.inkMuted.copy(alpha = 0.35f), style = Stroke(1.2.dp.toPx()))
                        }
                    }

                    EnvelopeArchetype.LOTUS_BIFOLD -> {
                        // Delicate pleated origami lotus petal peeking along center seam
                        Canvas(Modifier.fillMaxWidth().height(175.dp)) {
                            val cx = size.width / 2f
                            val cy = 128.dp.toPx()
                            drawRect(
                                brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.25f), Color.Transparent)),
                                size = Size(size.width, 165.dp.toPx())
                            )
                            val petalAngles = listOf(-46f, -22f, 0f, 22f, 46f)
                            petalAngles.forEachIndexed { idx, deg ->
                                val h = if (idx == 2) 56.dp.toPx() else if (idx == 1 || idx == 3) 48.dp.toPx() else 38.dp.toPx()
                                val rad = Math.toRadians((deg - 90f).toDouble())
                                val tipX = cx + kotlin.math.cos(rad).toFloat() * h
                                val tipY = cy + kotlin.math.sin(rad).toFloat() * h
                                val petal = Path().apply {
                                    moveTo(cx, cy)
                                    quadraticTo(cx + deg * 0.45f - 14.dp.toPx(), cy - h * 0.5f, tipX, tipY)
                                    quadraticTo(cx + deg * 0.45f + 14.dp.toPx(), cy - h * 0.5f, cx, cy)
                                    close()
                                }
                                drawPath(petal, color = accentColor.copy(alpha = 0.34f + (if (idx == 2) 0.16f else 0f)))
                                drawPath(petal, color = sealColor.copy(alpha = 0.32f), style = Stroke(1.dp.toPx()))
                            }
                            drawLine(accentColor.copy(alpha = 0.55f), Offset(cx, 0f), Offset(cx, cy), 1.dp.toPx())
                        }
                    }
                }

                // Top postage stamps
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RubberInkStamp(
                        text = "NO. ${spec.number} · ${spec.stampLabel}",
                        inkColor = sealColor,
                        rotationDegrees = -2f
                    )
                    val isImmediate = spec.paceLabel.equals("No typing", ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isImmediate) sealColor.copy(alpha = 0.14f) else colors.cardstockSecondary.copy(alpha = 0.85f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isImmediate) sealColor.copy(alpha = 0.45f) else colors.hairline
                        )
                    ) {
                        Text(
                            text = spec.paceLabel.uppercase(),
                            style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.7.sp),
                            color = if (isImmediate) sealColor else colors.inkSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Wax seal centerpiece (except Accordion which showcases the twine bow)
                if (spec.archetype != EnvelopeArchetype.ACCORDION) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 92.dp)
                    ) {
                        WaxSealButton(
                            sealColor = sealColor,
                            icon = spec.icon,
                            contentDescription = "Open ${spec.title}",
                            size = 64.dp,
                            isCracked = isLaunching,
                            tilt = tilt,
                            hapticsEnabled = hapticsEnabled,
                            onClick = onClick
                        )
                    }
                }

                // Bottom warm copy
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (spec.highlightBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accentColor.copy(alpha = 0.22f),
                            border = BorderStroke(0.8.dp, sealColor.copy(alpha = 0.48f)),
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .testTag("envelope_badge_${spec.number}")
                        ) {
                            Text(
                                text = spec.highlightBadge.uppercase(),
                                style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.8.sp),
                                color = sealColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = spec.title,
                        style = typo.cardCover.copy(fontSize = 26.sp),
                        color = colors.inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = spec.subtitle,
                        style = typo.bodyUi.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Top decorative corner washi tape
        if (spec.archetype != EnvelopeArchetype.TICKET_POCKET) {
            WashiTapeStrip(
                color = accentColor,
                rotationDegrees = if (spec.number.toInt() % 2 == 0) 5f else -5f,
                width = 48.dp,
                height = 13.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-5).dp)
            )
        }
    }
}

@Composable
private fun TriagePaperStrip(
    quote: String,
    target: String,
    accent: Color,
    angle: Float,
    onClick: () -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = colors.cardstockPrimary,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { rotationZ = angle }
            .paperElevationShadow(2.dp, shape = RoundedCornerShape(10.dp))
            .paperFiberGrain()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(quote, style = typo.handwrittenAccent.copy(fontSize = 20.sp), color = colors.inkPrimary)
                Text(target, style = typo.stampMono.copy(fontSize = 9.5.sp), color = colors.inkSecondary)
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
    }
}
