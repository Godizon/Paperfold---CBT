package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.PaperfoldSettings
import com.example.ui.AppDestination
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

private enum class EnvelopeArchetype { GATEFOLD, ACCORDION, TICKET_POCKET, LOTUS_BIFOLD }

private data class DeskEnvelopeSpec(
    val number: String,
    val title: String,
    val subtitle: String,
    val stampLabel: String,
    val archetype: EnvelopeArchetype,
    val icon: ImageVector,
    val destination: AppDestination
)

/**
 * Home Screen — "The Keepsake Desk"
 * Features time-of-day editorial greeting, swallowtail swaying SOS bookmark ribbon,
 * fanned carousel of 4 distinct handcrafted envelopes with shared launch transition,
 * unfolding triage paper tag, and brass-locked Secret Pocket Notes.
 */
@Composable
fun DeskScreen(
    settings: PaperfoldSettings,
    tilt: TiltState,
    secretUnlockedCount: Int,
    secretTotalCount: Int,
    totalMemoriesCount: Int,
    onOpenCard: (AppDestination) -> Unit,
    onOpenSecretNotes: () -> Unit,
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

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Quiet night"
        }
    }
    val dateStamp = remember {
        SimpleDateFormat("EEE · MMM d", Locale.getDefault()).format(Date()).uppercase()
    }

    val envelopes = remember {
        listOf(
            DeskEnvelopeSpec(
                number = "01",
                title = "Pause & Check",
                subtitle = "Slow down a rushing assumption with a steadier look.",
                stampLabel = "CALM",
                archetype = EnvelopeArchetype.GATEFOLD,
                icon = Icons.Outlined.Eco,
                destination = AppDestination.Exercise1Gatefold
            ),
            DeskEnvelopeSpec(
                number = "02",
                title = "Unfold the Thought",
                subtitle = "Weigh both sides gently inside a stitched booklet.",
                stampLabel = "CLARITY",
                archetype = EnvelopeArchetype.ACCORDION,
                icon = Icons.Outlined.AutoStories,
                destination = AppDestination.Exercise2Accordion
            ),
            DeskEnvelopeSpec(
                number = "03",
                title = "Small Gentle Steps",
                subtitle = "Pull one kind ticket for low-energy days.",
                stampLabel = "ENERGY",
                archetype = EnvelopeArchetype.TICKET_POCKET,
                icon = Icons.Outlined.ConfirmationNumber,
                destination = AppDestination.Exercise3PocketDeck
            ),
            DeskEnvelopeSpec(
                number = "04",
                title = "Take a Breather",
                subtitle = "One-tap pause, soft breath, and a calm note to share.",
                stampLabel = "SOS",
                archetype = EnvelopeArchetype.LOTUS_BIFOLD,
                icon = Icons.Outlined.Spa,
                destination = AppDestination.Exercise4PopupSos
            )
        )
    }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { envelopes.size })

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

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle pressed botanical corner art tucked softly onto the linen desk
        PressedBotanical(
            kind = BotanicalKind.FernFrond,
            size = 96.dp,
            tint = colors.sageLeafDeep.copy(alpha = 0.25f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-18).dp, y = (-12).dp)
                .rotate(142f)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Greeting & Date Stamp + Room for Pinned Swallowtail Ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(start = 22.dp, end = 22.dp, top = 16.dp)
            ) {
                Column(modifier = Modifier.padding(end = 112.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RubberInkStamp(
                            text = dateStamp,
                            inkColor = colors.inkMuted,
                            rotationDegrees = -1.2f
                        )
                        if (totalMemoriesCount > 0) {
                            RubberInkStamp(
                                text = "$totalMemoriesCount saved",
                                inkColor = colors.antiqueBrass,
                                rotationDegrees = 1.5f
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = greeting,
                        style = typo.displayTitle.copy(fontSize = 36.sp),
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "Your quiet desk is always here.",
                        style = typo.handwrittenAccent.copy(fontSize = 22.sp),
                        color = colors.inkSecondary
                    )
                }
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

            Spacer(modifier = Modifier.height(20.dp))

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

                // Gentle 4-strip mini paper fan unfolding directly beneath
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
                        TriagePaperStrip(
                            quote = "“My head is spiraling / assuming”",
                            target = "Pause & Check",
                            accent = colors.sageLeaf,
                            angle = -1.2f,
                            onClick = { onOpenCard(AppDestination.Exercise1Gatefold) }
                        )
                        TriagePaperStrip(
                            quote = "“I want to write it all out”",
                            target = "Unfold the Thought",
                            accent = colors.dustySlate,
                            angle = 0.8f,
                            onClick = { onOpenCard(AppDestination.Exercise2Accordion) }
                        )
                        TriagePaperStrip(
                            quote = "“Low energy / withdrawn”",
                            target = "Small Gentle Steps",
                            accent = colors.terracotta,
                            angle = -0.7f,
                            onClick = { onOpenCard(AppDestination.Exercise3PocketDeck) }
                        )
                        TriagePaperStrip(
                            quote = "“Overwhelmed / irritated right now”",
                            target = "Take a Breather",
                            accent = colors.dustyRose,
                            angle = 1.1f,
                            onClick = { onOpenCard(AppDestination.Exercise4PopupSos) }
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
                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .testTag("secret_pocket_notes_card")
                        .fillMaxWidth()
                        .paperElevationShadow(3.dp, shape = RoundedCornerShape(16.dp))
                        .paperFiberGrain()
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
                                .background(colors.antiqueBrass.copy(alpha = 0.25f))
                                .border(1.dp, colors.antiqueBrass, CircleShape),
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
        }

        // Always-Reachable Pinned Swallowtail SOS Silk Ribbon (Top-Right Edge)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 18.dp)
                .offset(y = (-6).dp + sosPullOffset)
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
