package com.example.ui.startup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.DeckledEdgeShape
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperColors
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.PaperStudioTheme
import com.example.ui.theme.paperDeskBackdrop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class TourChapterArt {
    DESK_OVERVIEW,
    GATEFOLD_EX1,
    ACCORDION_SCALE_EX2,
    TICKET_POCKET_EX3,
    LOTUS_BREATH_EX4,
    MEMORY_AND_SECRETS,
    DRAWER_PRIVACY
}

private data class TourChapter(
    val stamp: String,
    val title: String,
    val handNote: String,
    val body: String,
    val highlights: List<String>,
    val art: TourChapterArt
)

private val GUIDED_TOUR_CHAPTERS = listOf(
    TourChapter(
        stamp = "Welcome",
        title = "Your quiet keepsake desk",
        handNote = "100% offline, entirely yours",
        body = "Paperfold is a calm space built like handcrafted stationery. Four gentle mood exercises live in sealed envelopes right on this desk — with no accounts, no cloud, and zero internet permission.",
        highlights = listOf(
            "Swipe the fanned envelopes on the Desk anytime",
            "Tap the \"How are you?\" slip if you're unsure where to start"
        ),
        art = TourChapterArt.DESK_OVERVIEW
    ),
    TourChapter(
        stamp = "Card 01 · SOS",
        title = "Take a Breather",
        handNote = "Instant 3D origami lotus card",
        body = "Pull the swaying dusty-rose ribbon from the top right anytime you feel overwhelmed. A five-step lotus card opens immediately with a calm breathing rhythm and copy-ready pause note.",
        highlights = listOf(
            "Follow the blossoming petals: inhale, pause, exhale",
            "Share or park a note safely for later"
        ),
        art = TourChapterArt.LOTUS_BREATH_EX4
    ),
    TourChapter(
        stamp = "Card 02 · Energy",
        title = "Small Gentle Steps",
        handNote = "Kraft pocket & perforated tickets",
        body = "On low-energy days, waiting to feel ready keeps us stuck. Pull one vintage ticket from the kraft pocket, tear off the stub, try a tiny step, and earn a pressed flower sticker.",
        highlights = listOf(
            "Includes built-in ideas plus your own custom tickets",
            "Optional gentle timer & mood check before and after"
        ),
        art = TourChapterArt.TICKET_POCKET_EX3
    ),
    TourChapter(
        stamp = "Card 03 · Calm",
        title = "Pause & Check",
        handNote = "Twin-flap gatefold card",
        body = "When a sudden thought feels heavy or urgent, break the sage wax seal to swing open both flaps. Gently check what actually happened and try on a steadier alternative.",
        highlights = listOf(
            "Jot down the situation & automatic thought",
            "Choose to save quietly or go deeper in Card 04"
        ),
        art = TourChapterArt.GATEFOLD_EX1
    ),
    TourChapter(
        stamp = "Card 04 · Clarity",
        title = "Unfold the Thought",
        handNote = "Stitched accordion & balance scale",
        body = "Untie the cotton twine to unfold six calm panels. Gather evidence for and against a belief, watch the paper balance scale tilt, and notice how your intensity softens.",
        highlights = listOf(
            "Track emotion intensity before & after (1–10)",
            "Flip between guided panels or a compact table view"
        ),
        art = TourChapterArt.ACCORDION_SCALE_EX2
    ),
    TourChapter(
        stamp = "Keepsakes",
        title = "Memory Box & Secret Notes",
        handNote = "Sealed letters & clean shredding",
        body = "Everything you save lives privately in the Memory Box, sorted by manila file dividers alongside your Pressed Flower Garden. You can also shred any card into strips or open sealed Secret Pocket Notes.",
        highlights = listOf(
            "Filter by Checks, Records, Steps, or Breath",
            "Four sealed letters wait privately on your Desk"
        ),
        art = TourChapterArt.MEMORY_AND_SECRETS
    ),
    TourChapter(
        stamp = "Privacy & Craft",
        title = "Make the desk your own",
        handNote = "Daylight, Lamplight & PIN clasp",
        body = "Open the Drawer tab to switch between Daylight Linen and Lamplight Walnut, tune breathing pace, toggle soft sounds or gentle motion, add a 4-digit PIN lock, or export a local backup file.",
        highlights = listOf(
            "Replay this guide anytime from Desk or Drawer",
            "Your entries stay strictly on this device"
        ),
        art = TourChapterArt.DRAWER_PRIVACY
    )
)

/**
 * Interactive 7-chapter animated field guide explaining every card, keepsake feature,
 * and offline privacy control in Paperfold using handcrafted miniature paper animations.
 */
@Composable
fun KeepsakeGuidedTour(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    initialChapter: Int = 0
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    var currentIndex by remember {
        mutableIntStateOf(initialChapter.coerceIn(0, GUIDED_TOUR_CHAPTERS.lastIndex))
    }
    var directionForward by remember { mutableIntStateOf(1) }
    var dragAccumulator by remember { mutableFloatStateOf(0f) }

    val total = GUIDED_TOUR_CHAPTERS.size
    val chapter = GUIDED_TOUR_CHAPTERS[currentIndex]
    val isFirst = currentIndex == 0
    val isLast = currentIndex == total - 1

    fun goTo(next: Int) {
        val clamped = next.coerceIn(0, total - 1)
        if (clamped == currentIndex) return
        directionForward = if (clamped > currentIndex) 1 else -1
        currentIndex = clamped
        PaperHaptics.softTick(view, hapticsEnabled)
        sound.playPaperFold(volume = 0.36f)
    }

    fun finishTour() {
        PaperHaptics.claspClick(view, hapticsEnabled)
        sound.playBrassClasp(volume = 0.42f)
        onFinished()
    }

    BackHandler {
        if (currentIndex > 0) goTo(currentIndex - 1) else finishTour()
    }

    // Shared gentle repeating cycle driving each miniature animated diorama
    val cycle = if (reducedMotion) 0.72f else {
        val inf = rememberInfiniteTransition(label = "guide_diorama_cycle")
        val p by inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(4200, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "guide_phase"
        )
        p
    }

    val breathCycle = if (reducedMotion) 0.75f else {
        val inf = rememberInfiniteTransition(label = "guide_breath_cycle")
        val b by inf.animateFloat(
            initialValue = 0.15f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(3600, easing = EaseInOutSine),
                repeatMode = RepeatMode.Reverse
            ),
            label = "guide_breath"
        )
        b
    }

    val deckledShape = remember { DeckledEdgeShape(seed = 53, roughnessDp = 2.0.dp, segmentDp = 12.dp) }
    val chapterAccent = chapterAccentColor(chapter.art, colors)

    Box(
        modifier = modifier
            .fillMaxSize()
            .paperDeskBackdrop(colors)
            .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha, seed = 313)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("guided_tour_overlay")
    ) {
        // Soft corner botanical framing
        PressedBotanical(
            kind = BotanicalKind.Eucalyptus,
            size = 86.dp,
            tint = colors.sageLeafDeep.copy(alpha = 0.18f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-18).dp, y = 26.dp)
                .rotate(138f)
        )
        PressedBotanical(
            kind = BotanicalKind.Lavender,
            size = 76.dp,
            tint = colors.dustyRoseDeep.copy(alpha = 0.16f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = (-12).dp)
                .rotate(-28f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Field Guide label + Skip button
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RubberInkStamp(
                    text = "Field Guide · ${currentIndex + 1}/$total",
                    inkColor = colors.antiqueBrass,
                    rotationDegrees = -1f
                )
                TextButton(
                    onClick = ::finishTour,
                    modifier = Modifier.testTag("guided_tour_skip_button")
                ) {
                    Text(
                        text = if (isLast) "Done" else "Skip",
                        style = typo.bodyUi.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkSecondary
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Skip guide",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // 7 miniature engraved brass eyelets linked by dashed stitching along top spine
            ChapterEyeletProgress(
                total = total,
                currentIndex = currentIndex,
                accentColor = chapterAccent,
                onSelect = ::goTo,
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp)
            )

            Spacer(Modifier.height(10.dp))

            // Main stitched deckled storybook card (swipe left/right to turn chapters)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .pointerInput(currentIndex) {
                        detectHorizontalDragGestures(
                            onDragStart = { dragAccumulator = 0f },
                            onHorizontalDrag = { _, dragAmount -> dragAccumulator += dragAmount },
                            onDragEnd = {
                                if (dragAccumulator < -70f && !isLast) goTo(currentIndex + 1)
                                else if (dragAccumulator > 70f && !isFirst) goTo(currentIndex - 1)
                                dragAccumulator = 0f
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentIndex,
                    transitionSpec = {
                        val enterSlide = if (directionForward >= 0) {
                            slideInHorizontally(tween(280)) { it / 5 }
                        } else {
                            slideInHorizontally(tween(280)) { -it / 5 }
                        }
                        val exitSlide = if (directionForward >= 0) {
                            slideOutHorizontally(tween(220)) { -it / 6 }
                        } else {
                            slideOutHorizontally(tween(220)) { it / 6 }
                        }
                        (enterSlide + fadeIn(tween(260))) togetherWith (exitSlide + fadeOut(tween(180)))
                    },
                    label = "guide_chapter_page"
                ) { pageIdx ->
                    val page = GUIDED_TOUR_CHAPTERS[pageIdx]
                    val pageAccent = chapterAccentColor(page.art, colors)

                    Surface(
                        shape = deckledShape,
                        color = colors.cardstockPrimary,
                        border = BorderStroke(1.dp, pageAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxSize()
                            .paperElevationShadow(elevationDp = 8.dp, shape = deckledShape)
                            .clip(deckledShape)
                            .paperFiberGrain(isDark = colors.isDark, alpha = colors.grainAlpha, seed = 400 + pageIdx * 17)
                            .stitchedBorder(
                                color = pageAccent.copy(alpha = 0.30f),
                                insetDp = 9.dp,
                                cornerRadiusDp = 12.dp,
                                strokeWidthDp = 1.dp
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            RubberInkStamp(
                                text = page.stamp,
                                inkColor = pageAccent,
                                rotationDegrees = -1.1f
                            )

                            // Live miniature handcrafted animation stage
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                pageAccent.copy(alpha = if (colors.isDark) 0.16f else 0.14f),
                                                colors.cardstockSecondary.copy(alpha = 0.60f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 0.8.dp,
                                        color = colors.antiqueBrass.copy(alpha = 0.36f),
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                TourDioramaStage(
                                    art = page.art,
                                    cycle = cycle,
                                    breathCycle = breathCycle,
                                    cameraDistance = cameraDistance,
                                    colors = colors
                                )
                            }

                            Text(
                                text = page.title,
                                style = typo.displayTitle.copy(fontSize = 28.sp, lineHeight = 33.sp),
                                color = colors.inkPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = page.handNote,
                                style = typo.handwrittenAccent.copy(fontSize = 21.sp),
                                color = pageAccent,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = page.body,
                                style = typo.bodyWarm.copy(fontSize = 14.5.sp, lineHeight = 22.sp),
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(2.dp))

                            // Two calm key-takeaway slips with tiny antique brass dots
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                page.highlights.forEach { tip ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.cardstockSecondary.copy(alpha = 0.55f))
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(pageAccent)
                                        )
                                        Text(
                                            text = tip,
                                            style = typo.bodyUi.copy(fontSize = 13.sp, lineHeight = 18.sp),
                                            color = colors.inkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bottom stationery controls: Back / Next or "Open my desk"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFirst) {
                    OutlinedButton(
                        onClick = { goTo(currentIndex - 1) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.hairline),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("guided_tour_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Previous chapter",
                            tint = colors.inkPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Back", color = colors.inkPrimary)
                    }
                } else {
                    Spacer(Modifier.width(4.dp))
                }

                Button(
                    onClick = { if (isLast) finishTour() else goTo(currentIndex + 1) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLast) colors.waxOxbloodRose else colors.inkPrimary,
                        contentColor = Color(0xFFFAF6F0)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag(if (isLast) "guided_tour_finish_button" else "guided_tour_next_button")
                ) {
                    Text(
                        text = if (isLast) "Open my desk" else "Next page",
                        style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    )
                    if (!isLast) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChapterEyeletProgress(
    total: Int,
    currentIndex: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    Box(modifier = modifier.height(48.dp), contentAlignment = Alignment.Center) {
        // Dashed cotton thread line connecting all eyelets
        Canvas(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(2.dp)) {
            drawLine(
                color = colors.antiqueBrass.copy(alpha = 0.40f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(total) { idx ->
                val isCurrent = idx == currentIndex
                val isVisited = idx <= currentIndex
                val dotSize by animateDpAsState(
                    targetValue = if (isCurrent) 14.dp else 9.dp,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                    label = "guide_eyelet_$idx"
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .semantics { contentDescription = "Chapter ${idx + 1} of $total" }
                        .clickable { onSelect(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(
                                if (isCurrent) accentColor
                                else if (isVisited) colors.antiqueBrass
                                else colors.cardstockPrimary
                            )
                            .border(
                                width = 1.3.dp,
                                color = if (isCurrent) colors.brassHighlight else colors.antiqueBrass.copy(alpha = 0.72f),
                                shape = CircleShape
                            )
                    )
                }
            }
        }
    }
}

private fun chapterAccentColor(art: TourChapterArt, colors: PaperColors): Color = when (art) {
    TourChapterArt.DESK_OVERVIEW -> colors.antiqueBrass
    TourChapterArt.GATEFOLD_EX1 -> colors.sageLeafDeep
    TourChapterArt.ACCORDION_SCALE_EX2 -> colors.dustySlateDeep
    TourChapterArt.TICKET_POCKET_EX3 -> colors.terracottaDeep
    TourChapterArt.LOTUS_BREATH_EX4 -> colors.dustyRoseDeep
    TourChapterArt.MEMORY_AND_SECRETS -> colors.waxOxbloodRose
    TourChapterArt.DRAWER_PRIVACY -> colors.brassShadow
}

@Composable
private fun TourDioramaStage(
    art: TourChapterArt,
    cycle: Float,
    breathCycle: Float,
    cameraDistance: Float,
    colors: PaperColors
) {
    when (art) {
        TourChapterArt.DESK_OVERVIEW -> DeskOverviewDiorama(cycle, colors)
        TourChapterArt.GATEFOLD_EX1 -> GatefoldDiorama(cycle, cameraDistance, colors)
        TourChapterArt.ACCORDION_SCALE_EX2 -> AccordionScaleDiorama(cycle, colors)
        TourChapterArt.TICKET_POCKET_EX3 -> TicketPocketDiorama(cycle, colors)
        TourChapterArt.LOTUS_BREATH_EX4 -> LotusBreathDiorama(breathCycle, colors)
        TourChapterArt.MEMORY_AND_SECRETS -> MemorySecretsDiorama(cycle, colors)
        TourChapterArt.DRAWER_PRIVACY -> DrawerPrivacyDiorama(cycle, colors)
    }
}

/** Chapter 1: Four miniature sealed envelopes fanning gently on the desk. */
@Composable
private fun DeskOverviewDiorama(cycle: Float, colors: PaperColors) {
    val palette = listOf(colors.sageLeaf, colors.dustySlate, colors.terracotta, colors.dustyRose)
    val seals = listOf(colors.waxBotanicalSage, colors.waxSlateInk, colors.waxOchreClay, colors.waxOxbloodRose)
    val baseAngles = listOf(-18f, -6f, 6f, 18f)
    val baseOffsets = listOf((-42).dp, (-14).dp, 14.dp, 42.dp)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        palette.forEachIndexed { i, tint ->
            val fanSpread = 0.72f + cycle * 0.34f
            Box(
                modifier = Modifier
                    .offset(x = baseOffsets[i] * fanSpread, y = (if (i == 1 || i == 2) (-6).dp else 8.dp) - (cycle * 4f).dp)
                    .graphicsLayer { rotationZ = baseAngles[i] * fanSpread }
                    .size(width = 74.dp, height = 98.dp)
                    .paperElevationShadow(3.dp, shape = RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(lerp(colors.cardstockPrimary, tint, 0.36f))
                    .border(1.dp, tint.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    // Envelope V-flap
                    val flap = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width * 0.5f, size.height * 0.42f)
                        lineTo(size.width, 0f)
                    }
                    drawPath(flap, color = colors.shadowUmber.copy(alpha = 0.16f), style = Stroke(1.dp.toPx()))
                    // Wax seal
                    drawCircle(
                        color = seals[i],
                        radius = 8.dp.toPx(),
                        center = Offset(size.width * 0.5f, size.height * 0.44f)
                    )
                    drawCircle(
                        color = colors.brassHighlight.copy(alpha = 0.6f),
                        radius = 3.dp.toPx(),
                        center = Offset(size.width * 0.5f - 2.dp.toPx(), size.height * 0.44f - 2.dp.toPx())
                    )
                }
            }
        }
    }
}

/** Chapter 2: Miniature Sage Leaf Gatefold card swinging both 3D flaps open. */
@Composable
private fun GatefoldDiorama(cycle: Float, cameraDistance: Float, colors: PaperColors) {
    val open = ((cycle - 0.12f) / 0.72f).coerceIn(0f, 1f)
    Box(modifier = Modifier.size(width = 186.dp, height = 118.dp), contentAlignment = Alignment.Center) {
        // Center ivory sheet with calm lines
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(colors.cardstockPrimary)
                .border(1.dp, colors.sageLeafDeep.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
        ) {
            Canvas(Modifier.fillMaxSize().padding(14.dp)) {
                repeat(4) { i ->
                    val y = size.height * (0.24f + i * 0.20f)
                    drawLine(colors.ruledLine, Offset(8.dp.toPx(), y), Offset(size.width - 8.dp.toPx(), y), 1.2.dp.toPx())
                }
                drawCircle(colors.sageLeaf.copy(alpha = 0.55f), radius = 9.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.18f))
            }
        }
        // Left & Right twin 3D hinged flaps
        Row(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        rotationY = -open * 138f
                    }
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .background(colors.sageLeaf)
                    .border(0.8.dp, colors.sageLeafDeep.copy(alpha = 0.45f), RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(1f, 0.5f)
                        rotationY = open * 138f
                    }
                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .background(lerp(colors.sageLeaf, colors.shadowUmber, 0.06f))
                    .border(0.8.dp, colors.sageLeafDeep.copy(alpha = 0.45f), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
            )
        }
        // Center botanical wax seal (fades as flaps separate)
        Box(
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer {
                    alpha = (1f - open * 1.4f).coerceIn(0f, 1f)
                    scaleX = 1f + open * 0.25f
                    scaleY = 1f + open * 0.25f
                }
                .clip(CircleShape)
                .background(colors.waxBotanicalSage)
                .border(1.dp, colors.brassHighlight.copy(alpha = 0.6f), CircleShape)
        )
    }
}

/** Chapter 3: Miniature brass Paper Balance Scale tilting gently over accordion pleats. */
@Composable
private fun AccordionScaleDiorama(cycle: Float, colors: PaperColors) {
    Canvas(modifier = Modifier.size(width = 220.dp, height = 140.dp)) {
        val cx = size.width * 0.5f
        val baseY = size.height * 0.86f
        val pivotY = size.height * 0.34f
        val beamHalf = size.width * 0.34f
        val tiltDeg = (-12f + cycle * 22f)

        // Subtle accordion pleats in the background
        repeat(4) { i ->
            val x0 = size.width * (0.14f + i * 0.18f)
            val tint = if (i % 2 == 0) colors.dustySlate.copy(alpha = 0.22f) else colors.cardstockPrimary.copy(alpha = 0.8f)
            drawRect(tint, topLeft = Offset(x0, size.height * 0.18f), size = Size(size.width * 0.18f, size.height * 0.72f))
        }

        // Brass pedestal & stand
        drawLine(colors.antiqueBrass, Offset(cx, pivotY), Offset(cx, baseY), 3.dp.toPx(), StrokeCap.Round)
        drawRoundRect(
            color = colors.brassShadow,
            topLeft = Offset(cx - 28.dp.toPx(), baseY - 4.dp.toPx()),
            size = Size(56.dp.toPx(), 8.dp.toPx()),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )

        // Tilting balance beam & hanging pans
        val rad = Math.toRadians(tiltDeg.toDouble())
        val dx = cos(rad).toFloat() * beamHalf
        val dy = sin(rad).toFloat() * beamHalf
        val leftEnd = Offset(cx - dx, pivotY - dy)
        val rightEnd = Offset(cx + dx, pivotY + dy)

        drawLine(colors.antiqueBrass, leftEnd, rightEnd, 2.8.dp.toPx(), StrokeCap.Round)
        drawCircle(colors.brassHighlight, radius = 5.dp.toPx(), center = Offset(cx, pivotY))

        drawScalePan(leftEnd, colors.terracotta, colors.dustySlateDeep)
        drawScalePan(rightEnd, colors.sageLeafDeep, colors.antiqueBrass)
    }
}

private fun DrawScope.drawScalePan(anchor: Offset, panColor: Color, cordColor: Color) {
    val drop = 36.dp.toPx()
    val halfW = 18.dp.toPx()
    val panY = anchor.y + drop
    drawLine(cordColor.copy(alpha = 0.75f), anchor, Offset(anchor.x - halfW, panY), 1.2.dp.toPx())
    drawLine(cordColor.copy(alpha = 0.75f), anchor, Offset(anchor.x + halfW, panY), 1.2.dp.toPx())
    drawRoundRect(
        color = panColor,
        topLeft = Offset(anchor.x - halfW, panY),
        size = Size(halfW * 2f, 9.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
}

/** Chapter 4: Kraft pocket envelope with vintage perforated tickets rising gently. */
@Composable
private fun TicketPocketDiorama(cycle: Float, colors: PaperColors) {
    Box(modifier = Modifier.size(width = 190.dp, height = 148.dp), contentAlignment = Alignment.BottomCenter) {
        val tickets = listOf(
            Triple((-28).dp, -12f, colors.sageLeaf),
            Triple(0.dp, 0f, colors.cardstockPrimary),
            Triple(28.dp, 11f, colors.dustyRose)
        )
        tickets.forEachIndexed { idx, (ox, deg, tint) ->
            val lift = if (idx == 1) (-26).dp - (cycle * 18f).dp else (-14).dp - (cycle * 6f).dp
            Box(
                modifier = Modifier
                    .offset(x = ox, y = lift)
                    .graphicsLayer { rotationZ = deg }
                    .size(width = 66.dp, height = 96.dp)
                    .paperElevationShadow(3.dp, shape = RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(lerp(colors.cardstockPrimary, tint, 0.25f))
                    .border(1.dp, colors.terracottaDeep.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val py = size.height * 0.68f
                    drawLine(
                        color = colors.inkMuted.copy(alpha = 0.5f),
                        start = Offset(6.dp.toPx(), py),
                        end = Offset(size.width - 6.dp.toPx(), py),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
                    )
                    drawCircle(
                        color = tint,
                        radius = 7.dp.toPx(),
                        center = Offset(size.width * 0.5f, size.height * 0.30f)
                    )
                }
            }
        }
        // Front kraft pocket lip with thumb notch
        Canvas(modifier = Modifier.fillMaxWidth().height(84.dp)) {
            val w = size.width
            val h = size.height
            val pocket = Path().apply {
                moveTo(0f, 10.dp.toPx())
                lineTo(w * 0.36f, 10.dp.toPx())
                cubicTo(w * 0.42f, 34.dp.toPx(), w * 0.58f, 34.dp.toPx(), w * 0.64f, 10.dp.toPx())
                lineTo(w, 10.dp.toPx())
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(pocket, color = colors.cardstockKraft)
            drawPath(pocket, color = colors.terracottaDeep.copy(alpha = 0.65f), style = Stroke(1.3.dp.toPx()))
            drawLine(
                color = colors.terracottaDeep.copy(alpha = 0.42f),
                start = Offset(8.dp.toPx(), h - 10.dp.toPx()),
                end = Offset(w - 8.dp.toPx(), h - 10.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f), 0f)
            )
        }
    }
}

/** Chapter 5: Blossoming multi-petal 3D origami lotus synced to a calm breath halo. */
@Composable
private fun LotusBreathDiorama(breath: Float, colors: PaperColors) {
    Canvas(modifier = Modifier.size(164.dp)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.54f
        val haloR = size.minDimension * (0.28f + breath * 0.19f)

        drawCircle(
            color = colors.dustyRose.copy(alpha = 0.24f),
            radius = haloR,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = colors.dustyRoseDeep.copy(alpha = 0.38f),
            radius = haloR,
            center = Offset(cx, cy),
            style = Stroke(1.dp.toPx())
        )

        val petals = 7
        val spreadAngle = 14f + breath * 52f
        val petalLen = size.minDimension * (0.30f + breath * 0.10f)
        val petalW = size.minDimension * 0.15f

        for (i in 0 until petals) {
            val frac = (i - (petals - 1) / 2f) / ((petals - 1) / 2f)
            val deg = frac * spreadAngle
            val tint = lerp(colors.dustyRose, colors.cardstockPrimary, 1f - kotlin.math.abs(frac) * 0.72f)
            rotate(degrees = deg, pivot = Offset(cx, cy + petalLen * 0.42f)) {
                val p = Path().apply {
                    moveTo(cx, cy + petalLen * 0.42f)
                    cubicTo(cx - petalW, cy, cx - petalW * 0.5f, cy - petalLen * 0.65f, cx, cy - petalLen * 0.85f)
                    cubicTo(cx + petalW * 0.5f, cy - petalLen * 0.65f, cx + petalW, cy, cx, cy + petalLen * 0.42f)
                    close()
                }
                drawPath(p, color = tint)
                drawPath(p, color = colors.dustyRoseDeep.copy(alpha = 0.42f), style = Stroke(0.9.dp.toPx()))
            }
        }
        drawCircle(color = colors.antiqueBrass, radius = 5.dp.toPx(), center = Offset(cx, cy + petalLen * 0.32f))
    }
}

/** Chapter 6: Memory Box index tray of sealed envelopes with a rising heart keepsake card. */
@Composable
private fun MemorySecretsDiorama(cycle: Float, colors: PaperColors) {
    val swatches = listOf(colors.sageLeaf, colors.dustySlate, colors.terracotta, colors.dustyRose)
    Box(modifier = Modifier.size(width = 210.dp, height = 136.dp), contentAlignment = Alignment.BottomCenter) {
        // Tray back cards peeking upward
        swatches.forEachIndexed { idx, tint ->
            val rise = if (idx == 3) (-22).dp - (cycle * 14f).dp else (-10 - idx * 7).dp
            Box(
                modifier = Modifier
                    .offset(x = ((-18 + idx * 12).dp), y = rise)
                    .size(width = 128.dp, height = 74.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(lerp(colors.cardstockPrimary, tint, 0.32f))
                    .border(1.dp, tint.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
            ) {
                if (idx == 3) {
                    Canvas(Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.34f
                        val r = 7.dp.toPx()
                        val heart = Path().apply {
                            moveTo(cx, cy + r)
                            cubicTo(cx - r * 1.4f, cy + r * 0.1f, cx - r * 1.1f, cy - r, cx, cy - r * 0.25f)
                            cubicTo(cx + r * 1.1f, cy - r, cx + r * 1.4f, cy + r * 0.1f, cx, cy + r)
                            close()
                        }
                        drawPath(heart, color = colors.waxOxbloodRose)
                    }
                }
            }
        }
        // Wooden index box front wall
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(52.dp)
                .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp))
                .background(colors.cardstockKraft)
                .border(1.dp, colors.brassShadow.copy(alpha = 0.6f), RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 4.dp, topEnd = 4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(colors.cardstockPrimary)
                    .border(1.dp, colors.antiqueBrass, RoundedCornerShape(4.dp))
            )
        }
    }
}

/** Chapter 7: Antique brass drawer pull sliding smoothly between Daylight & Lamplight swatches. */
@Composable
private fun DrawerPrivacyDiorama(cycle: Float, colors: PaperColors) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Daylight <-> Lamplight miniature swatches
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer { scaleX = 1.0f + (1f - cycle) * 0.10f; scaleY = scaleX }
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFF2EAE0), Color(0xFFDDD1C2))))
                    .border(1.5.dp, colors.antiqueBrass, CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 30.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.cardstockSecondary)
                    .border(1.dp, colors.antiqueBrass.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = (4 + cycle * 34f).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(colors.brassHighlight, colors.antiqueBrass)))
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer { scaleX = 1.0f + cycle * 0.10f; scaleY = scaleX }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF342923), Color(0xFF181311))))
                    .border(1.5.dp, colors.antiqueBrass, CircleShape)
            )
        }

        // Miniature brass clasp lock bar
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cardstockPrimary)
                .border(1.dp, colors.antiqueBrass.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { i ->
                val filled = cycle > (i * 0.22f)
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(if (filled) colors.antiqueBrass else Color.Transparent)
                        .border(1.dp, colors.antiqueBrass, CircleShape)
                )
            }
        }
    }
}

@Preview(name = "Guided Tour — Daylight", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun KeepsakeGuidedTourDaylightPreview() {
    PaperStudioTheme(darkTheme = false) {
        KeepsakeGuidedTour(onFinished = {}, initialChapter = 1)
    }
}

@Preview(name = "Guided Tour — Lamplight", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun KeepsakeGuidedTourLamplightPreview() {
    PaperStudioTheme(darkTheme = true) {
        KeepsakeGuidedTour(onFinished = {}, initialChapter = 4)
    }
}
