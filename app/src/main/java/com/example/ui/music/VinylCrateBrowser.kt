package com.example.ui.music

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.SeasonalPlaylistRef
import com.example.data.cycle.CycleSeason
import com.example.data.music.AmbientCatalogHelper
import com.example.data.music.CatalogItemType
import com.example.data.music.LocalAudioTrack
import com.example.data.music.MoodQuickStamp
import com.example.data.music.MusicCatalogItem
import com.example.data.music.RecordCrateState
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.paperElevationShadow
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CrateDivider(val label: String, val plateLabel: String) {
    TODAY("Today", "Today's Sound"),
    RECENT("Recent", "Recently Spun"),
    REPEAT("Repeat", "On Repeat"),
    PICKS("Picks", "Picked For You"),
    SAVED("Saved", "Saved Records"),
    MOODS("Moods", "Spin By Mood"),
    LOCAL("Local", "Local Mixtape")
}

private data class CrateStackSlot(
    val scale: Float,
    val offsetYDp: Float,
    val dimAlpha: Float
)

private val CrateStackProfile = listOf(
    CrateStackSlot(1.00f, 0f, 0.00f),
    CrateStackSlot(0.94f, -13f, 0.11f),
    CrateStackSlot(0.88f, -25f, 0.22f),
    CrateStackSlot(0.82f, -36f, 0.33f),
    CrateStackSlot(0.76f, -46f, 0.44f),
    CrateStackSlot(0.70f, -55f, 0.54f)
)

/**
 * Resolves the sleeve stack shown in the wooden bin for a given divider.
 */
internal fun resolveDividerSleeves(
    divider: CrateDivider,
    crateState: RecordCrateState,
    localTracks: List<LocalAudioTrack>,
    seasonalPinned: SeasonalPlaylistRef?,
    season: CycleSeason
): List<MusicCatalogItem> {
    val localCatalog = localTracks.map { tr ->
        MusicCatalogItem(
            id = tr.id.toString(),
            uri = tr.contentUri,
            type = CatalogItemType.TRACK,
            title = tr.title,
            subtitle = tr.artist,
            durationMs = tr.durationMs,
            artistName = tr.artist
        )
    }
    val offlinePool = (localCatalog + AmbientCatalogHelper.offlineAmbientSleeves()).distinctBy { it.uri }

    return when (divider) {
        CrateDivider.TODAY -> {
            if (seasonalPinned != null) {
                val match = crateState.playlistsPreview.firstOrNull { it.uri == seasonalPinned.uri }
                val hero = match ?: MusicCatalogItem(
                    id = "seasonal_${season.name}",
                    uri = seasonalPinned.uri,
                    type = CatalogItemType.PLAYLIST,
                    title = seasonalPinned.title,
                    subtitle = "${season.displayName} · Pinned Sound"
                )
                (listOf(hero) + crateState.recentlySpun.take(4)).distinctBy { it.uri }
            } else {
                emptyList()
            }
        }
        CrateDivider.RECENT -> crateState.recentlySpun.ifEmpty { offlinePool }
        CrateDivider.REPEAT -> crateState.onRepeatTracks
        CrateDivider.PICKS -> (crateState.moreLikeArtistTracks + crateState.pickedForYou).distinctBy { it.uri }
        CrateDivider.SAVED -> (crateState.likedPreview + crateState.playlistsPreview).distinctBy { it.uri }
        CrateDivider.MOODS -> crateState.moodCrateTracks.ifEmpty { offlinePool }
        CrateDivider.LOCAL -> offlinePool
    }
}

/**
 * Physical 3D wooden vinyl record bin with staggered kraft index dividers, 6-deep stacked LP
 * sleeves, vertical 3D flip-through physics, and tap-to-pull-out-the-record peeking vinyl disc.
 */
@Composable
fun VinylCrateBrowser(
    crateState: RecordCrateState,
    localTracks: List<LocalAudioTrack>,
    isSpotifyConfigured: Boolean,
    isSpotifyAuthorized: Boolean,
    cycleModeEnabled: Boolean,
    activeSeason: CycleSeason,
    seasonalPinned: SeasonalPlaylistRef?,
    activeDivider: CrateDivider,
    onSelectDivider: (CrateDivider) -> Unit,
    onSelectMoodStamp: (MoodQuickStamp) -> Unit,
    onActiveItemChanged: (MusicCatalogItem?) -> Unit,
    onSpinItem: (MusicCatalogItem) -> Unit,
    onConnectSpotify: () -> Unit,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistancePx = rememberCameraDistancePx()
    val scope = rememberCoroutineScope()

    val dividers = remember(cycleModeEnabled, activeSeason, seasonalPinned) {
        buildList {
            if (cycleModeEnabled && activeSeason != CycleSeason.CLASSIC && seasonalPinned != null) {
                add(CrateDivider.TODAY)
            }
            add(CrateDivider.RECENT)
            add(CrateDivider.REPEAT)
            add(CrateDivider.PICKS)
            add(CrateDivider.SAVED)
            add(CrateDivider.MOODS)
            add(CrateDivider.LOCAL)
        }
    }

    // Fallback gracefully if Today disappears when Cycle Mode turns OFF
    LaunchedEffect(dividers, activeDivider) {
        if (activeDivider !in dividers) {
            onSelectDivider(CrateDivider.RECENT)
        }
    }

    val sleeves = remember(activeDivider, crateState, localTracks, seasonalPinned, activeSeason) {
        resolveDividerSleeves(
            divider = activeDivider,
            crateState = crateState,
            localTracks = localTracks,
            seasonalPinned = seasonalPinned,
            season = activeSeason
        )
    }

    var frontIndex by remember(activeDivider) { mutableIntStateOf(0) }
    var isPulledOut by remember(activeDivider) { mutableStateOf(false) }

    // Clamp index cleanly if underlying sleeve list shrinks or reloads
    LaunchedEffect(sleeves.size) {
        if (sleeves.isEmpty()) {
            frontIndex = 0
            isPulledOut = false
        } else if (frontIndex >= sleeves.size) {
            frontIndex = 0
            isPulledOut = false
        }
    }

    val frontItem = sleeves.getOrNull(frontIndex)
    LaunchedEffect(frontItem) {
        onActiveItemChanged(frontItem)
    }

    // Vertical drag flip state (+ = dragging down to flip front sleeve forward; - = flicking up)
    val dragOffsetY = remember { Animatable(0f) }
    val pullProgress by animateFloatAsState(
        targetValue = if (isPulledOut && frontItem != null) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 160)
        } else {
            tween(durationMillis = 290, easing = PaperMotionSpecs.EnvelopeSlideEase)
        },
        label = "sleeve_pull_progress"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isPulledOut) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                isPulledOut = false
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .testTag("vinyl_crate_browser"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Staggered Kraft Cardboard Divider Tabs along the top index bar of the crate
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom
        ) {
            dividers.forEachIndexed { idx, div ->
                val selected = div == activeDivider
                val staggerRot = if (idx % 2 == 0) -0.8f else 0.8f
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .graphicsLayer {
                            translationY = if (selected) -2.dp.toPx() else 2.dp.toPx()
                            rotationZ = if (selected) 0f else staggerRot
                        }
                        .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                        .background(
                            if (selected) colors.cardstockPrimary else colors.cardstockKraft
                        )
                        .border(
                            width = if (selected) 1.25.dp else 0.85.dp,
                            color = if (selected) colors.antiqueBrass else colors.hairline,
                            shape = RoundedCornerShape(topStart = 9.dp, topEnd = 9.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        )
                        .clickable {
                            if (div != activeDivider) {
                                isPulledOut = false
                                onSelectDivider(div)
                                scope.launch {
                                    PaperHaptics.softTick(view, hapticsEnabled)
                                    if (!reducedMotion) {
                                        delay(55L)
                                        PaperHaptics.softTick(view, hapticsEnabled)
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 11.dp)
                        .testTag("crate_divider_${div.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = div.label.uppercase(),
                        style = typo.stampMono.copy(
                            fontSize = 8.5.sp,
                            letterSpacing = 0.7.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = if (selected) colors.waxOxbloodRose else colors.inkSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        // Optional subtle Mood selector chips ONLY when Moods divider is open
        AnimatedVisibility(visible = activeDivider == CrateDivider.MOODS) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .testTag("crate_mood_stamps_row")
            ) {
                items(PaperfoldMoodQuickStamps, key = { it.id }) { stamp ->
                    val selected = crateState.selectedMoodStampId == stamp.id
                    Surface(
                        onClick = {
                            PaperHaptics.claspClick(view, hapticsEnabled)
                            isPulledOut = false
                            frontIndex = 0
                            onSelectMoodStamp(stamp)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) colors.antiqueBrass.copy(alpha = 0.25f) else colors.cardstockPrimary.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.antiqueBrass else colors.hairline
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("mood_stamp_${stamp.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stamp.label,
                                style = typo.stampMono.copy(
                                    fontSize = 9.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = colors.inkPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Physical Wooden Bin + Stacked Sleeves + Staggered Cardboard Dividers
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .widthIn(max = 420.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            val availW = maxWidth
            val availH = maxHeight
            // Leave headroom above crate for stacked back sleeves + pull-out travel (~42% of sleeve)
            val sleeveSize = minOf(availW * 0.72f, availH * 0.56f).coerceIn(136.dp, 248.dp)
            val sleeveSizePx = with(density) { sleeveSize.toPx() }
            val flipThresholdPx = (sleeveSizePx * 0.28f).coerceAtLeast(60f)

            val crateWidth = (sleeveSize + 44.dp).coerceAtMost(availW)
            val crateHeight = (sleeveSize * 0.66f + 36.dp).coerceAtLeast(126.dp)
            val frontLipHeight = crateHeight * 0.44f
            val sleeveSeatBottomPadding = frontLipHeight * 0.42f

            // Interactive flip & tap-outside-sleeve stage
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(sleeves.size, frontIndex, isPulledOut, flipThresholdPx) {
                        if (sleeves.isEmpty()) return@pointerInput
                        detectVerticalDragGestures(
                            onDragEnd = {
                                val currentDrag = dragOffsetY.value
                                scope.launch {
                                    when {
                                        isPulledOut && currentDrag < -flipThresholdPx * 0.45f -> {
                                            // Swiping pulled sleeve upward spins directly into Full Turntable
                                            dragOffsetY.snapTo(0f)
                                            frontItem?.let {
                                                PaperHaptics.claspClick(view, hapticsEnabled)
                                                isPulledOut = false
                                                onSpinItem(it)
                                            }
                                        }
                                        isPulledOut && currentDrag > flipThresholdPx * 0.45f -> {
                                            // Swiping pulled sleeve downward tucks it gently back into bin
                                            dragOffsetY.animateTo(0f, PaperMotionSpecs.GentleSnapSpring)
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            isPulledOut = false
                                        }
                                        !isPulledOut && currentDrag > flipThresholdPx -> {
                                            // Flip front sleeve forward -> next sleeve springs forward
                                            dragOffsetY.animateTo(
                                                flipThresholdPx * 1.15f,
                                                tween(durationMillis = if (reducedMotion) 90 else 140)
                                            )
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            frontIndex = (frontIndex + 1) % sleeves.size
                                            dragOffsetY.snapTo(0f)
                                        }
                                        !isPulledOut && currentDrag < -flipThresholdPx && frontIndex > 0 -> {
                                            // Flick up/backward -> bring previous sleeve cleanly back upright
                                            dragOffsetY.snapTo(0f)
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            frontIndex = (frontIndex - 1).coerceAtLeast(0)
                                        }
                                        !isPulledOut && currentDrag < -flipThresholdPx && frontIndex == 0 -> {
                                            // At front sleeve, gentle upward drag pulls record out to peek!
                                            dragOffsetY.snapTo(0f)
                                            PaperHaptics.claspClick(view, hapticsEnabled)
                                            isPulledOut = true
                                        }
                                        else -> {
                                            dragOffsetY.animateTo(0f, PaperMotionSpecs.GentleSnapSpring)
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { dragOffsetY.animateTo(0f, PaperMotionSpecs.GentleSnapSpring) }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                val next = (dragOffsetY.value + dragAmount)
                                    .coerceIn(-flipThresholdPx * 1.4f, flipThresholdPx * 1.4f)
                                scope.launch { dragOffsetY.snapTo(next) }
                            }
                        )
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                // 1. Back Wooden Crate Wall & Dark Inner Well
                WoodenCrateBackWell(
                    isDark = colors.isDark,
                    modifier = Modifier
                        .width(crateWidth)
                        .height(crateHeight)
                        .align(Alignment.BottomCenter)
                        .zIndex(2f)
                )

                // 3. Stacked LP Sleeves Seated in Well (up to 6 visible) OR Empty Connect Card
                if (sleeves.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(sleeveSize)
                            .align(Alignment.BottomCenter)
                            .padding(bottom = sleeveSeatBottomPadding)
                            .zIndex(5f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.cardstockPrimary)
                            .border(1.dp, colors.antiqueBrass.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            crateState.isLoading || crateState.isLoadingMoodCrate -> {
                                CircularProgressIndicator(
                                    color = colors.antiqueBrass,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            !isSpotifyAuthorized && isSpotifyConfigured -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PressedBotanical(
                                        kind = BotanicalKind.Eucalyptus,
                                        tint = colors.sageLeafDeep,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = "Connect Spotify to fill ${activeDivider.label}",
                                        style = typo.bodyWarm.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic),
                                        color = colors.inkSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            PaperHaptics.claspClick(view, hapticsEnabled)
                                            onConnectSpotify()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.antiqueBrass,
                                            contentColor = Color(0xFF1F1915)
                                        ),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("Connect Spotify", style = typo.stampMono.copy(fontSize = 9.5.sp))
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = "No records in ${activeDivider.label} yet.",
                                    style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
                                    color = colors.inkSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    val visibleCount = minOf(CrateStackProfile.size, sleeves.size)
                    val dragDownFrac = (dragOffsetY.value / flipThresholdPx).coerceIn(0f, 1.15f)
                    val forwardInterp = dragDownFrac.coerceIn(0f, 1f)

                    // Render back-to-front so slot 0 sits closest to viewer
                    for (slot in (visibleCount - 1) downTo 0) {
                        val itemIndex = (frontIndex + slot) % sleeves.size
                        val item = sleeves[itemIndex]
                        val slotSpec = CrateStackProfile[slot]
                        val nextSpec = CrateStackProfile[(slot - 1).coerceAtLeast(0)]

                        val animatedSlotScale = if (slot == 0) {
                            1.0f
                        } else {
                            slotSpec.scale + (nextSpec.scale - slotSpec.scale) * forwardInterp
                        }
                        val animatedSlotOffsetYDp = if (slot == 0) {
                            0f
                        } else {
                            slotSpec.offsetYDp + (nextSpec.offsetYDp - slotSpec.offsetYDp) * forwardInterp
                        }
                        val slotDim = if (slot == 0) 0f else slotSpec.dimAlpha * (1f - forwardInterp * 0.45f)

                        if (slot > 0) {
                            // Background stacked sleeves seated behind front wooden lip
                            LpJacketSleeveCard(
                                item = item,
                                dimAlpha = slotDim,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset {
                                        IntOffset(
                                            x = 0,
                                            y = -(sleeveSeatBottomPadding.roundToPx()) + animatedSlotOffsetYDp.dp.roundToPx()
                                        )
                                    }
                                    .size(sleeveSize)
                                    .zIndex(3f + (visibleCount - slot) * 0.4f)
                                    .graphicsLayer {
                                        scaleX = animatedSlotScale
                                        scaleY = animatedSlotScale
                                    }
                            )
                        } else {
                            // Front interactive sleeve + peeking vinyl disc
                            val seatZ = if (pullProgress > 0.35f) 12f else 8f
                            val pullShiftY = -sleeveSizePx * 0.44f * pullProgress
                            val discPeekX = sleeveSizePx * 0.43f * pullProgress
                            val flipTiltX = if (!isPulledOut && !reducedMotion) (dragDownFrac * 84f).coerceIn(0f, 88f) else 0f
                            val flipAlpha = if (!isPulledOut) {
                                if (reducedMotion) 1f - dragDownFrac.coerceIn(0f, 0.9f)
                                else if (flipTiltX > 58f) (1f - ((flipTiltX - 58f) / 30f)).coerceIn(0f, 1f) else 1f
                            } else 1f

                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset {
                                        IntOffset(
                                            x = if (isPulledOut) -(sleeveSizePx * 0.14f * pullProgress).roundToInt() else 0,
                                            y = -(sleeveSeatBottomPadding.roundToPx()) + pullShiftY.roundToInt()
                                        )
                                    }
                                    .size(sleeveSize)
                                    .zIndex(seatZ)
                                    .graphicsLayer {
                                        cameraDistance = cameraDistancePx
                                        transformOrigin = TransformOrigin(0.5f, 1f)
                                        rotationX = flipTiltX
                                        if (reducedMotion && !isPulledOut) {
                                            translationX = dragOffsetY.value * 0.45f
                                        }
                                        alpha = flipAlpha
                                    }
                            ) {
                                // Peeking matte-black vinyl record sliding out the right edge
                                if (pullProgress > 0.02f) {
                                    PeekingVinylDisc(
                                        artworkUrl = item.artworkUrl,
                                        labelTint = colors.dustyRose,
                                        modifier = Modifier
                                            .size(sleeveSize * 0.90f)
                                            .align(Alignment.Center)
                                            .graphicsLayer {
                                                translationX = discPeekX
                                                rotationZ = 22f * pullProgress
                                                alpha = (pullProgress * 1.4f).coerceIn(0f, 1f)
                                            }
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClickLabel = "Spin ${item.title} on turntable"
                                            ) {
                                                PaperHaptics.claspClick(view, hapticsEnabled)
                                                isPulledOut = false
                                                onSpinItem(item)
                                            }
                                            .testTag("crate_pulled_disc")
                                    )
                                }

                                LpJacketSleeveCard(
                                    item = item,
                                    dimAlpha = 0f,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .paperElevationShadow(
                                            elevationDp = (4f + 10f * pullProgress).dp,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .semantics {
                                            contentDescription = "${item.title} record sleeve"
                                        }
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClickLabel = if (isPulledOut) "Spin on turntable" else "Pull record sleeve out"
                                        ) {
                                            if (!isPulledOut) {
                                                PaperHaptics.claspClick(view, hapticsEnabled)
                                                isPulledOut = true
                                            } else {
                                                PaperHaptics.claspClick(view, hapticsEnabled)
                                                isPulledOut = false
                                                onSpinItem(item)
                                            }
                                        }
                                        .testTag("crate_front_sleeve")
                                )
                            }
                        }
                    }
                }

                // 4. Front Wooden Lip Overlay (drawn OVER lower ~22% of seated sleeves)
                WoodenCrateFrontLip(
                    plateLabel = activeDivider.plateLabel,
                    isDark = colors.isDark,
                    modifier = Modifier
                        .width(crateWidth)
                        .height(frontLipHeight)
                        .align(Alignment.BottomCenter)
                        .zIndex(10f)
                )
            }
        }
    }
}
