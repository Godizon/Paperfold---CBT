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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.positionChange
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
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
    var showCrateIndex by remember(activeDivider) { mutableStateOf(false) }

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
            val sleeveSize = minOf(availW * 0.76f, availH * 0.60f).coerceIn(128.dp, 258.dp)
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
                    .padding(bottom = (availH * 0.08f).coerceAtMost(42.dp))
                    .pointerInput(sleeves.size, frontIndex, isPulledOut, flipThresholdPx, reducedMotion) {
                        if (sleeves.isEmpty()) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                            var totalY = 0f
                            var dragging = false
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                val delta = change.positionChange()
                                if (!dragging && abs(totalY + delta.y) > viewConfiguration.touchSlop * 0.35f) dragging = true
                                if (dragging) {
                                    totalY += delta.y
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val nextY = (dragOffsetY.value + delta.y).coerceIn(-flipThresholdPx * 1.4f, flipThresholdPx * 1.4f)
                                    // Apply each pointer delta synchronously in the gesture coroutine.
                                    // Launching one coroutine per move queues stale offsets and makes
                                    // the rear stack appear to react before the front sleeve.
                                    dragOffsetY.snapTo(nextY)
                                    change.consume()
                                }
                            } while (event.changes.any { it.pressed })
                            if (dragging) {
                                val velocity = tracker.calculateVelocity().y
                                val currentDrag = dragOffsetY.value
                                scope.launch {
                                    when {
                                        isPulledOut && currentDrag < -flipThresholdPx * 0.45f -> {
                                            dragOffsetY.snapTo(0f)
                                            frontItem?.let {
                                                PaperHaptics.claspClick(view, hapticsEnabled)
                                                isPulledOut = false
                                                onSpinItem(it)
                                            }
                                        }
                                        isPulledOut && currentDrag > flipThresholdPx * 0.45f -> {
                                            dragOffsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            isPulledOut = false
                                        }
                                        !isPulledOut && (currentDrag > with(density) { 90.dp.toPx() } || velocity > 700f || currentDrag > flipThresholdPx) -> {
                                            if (!reducedMotion) dragOffsetY.animateTo(flipThresholdPx * 1.12f, tween(105))
                                            dragOffsetY.snapTo(0f)
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            frontIndex = (frontIndex + 1) % sleeves.size
                                        }
                                        !isPulledOut && currentDrag < -flipThresholdPx && frontIndex > 0 -> {
                                            dragOffsetY.snapTo(0f)
                                            PaperHaptics.softTick(view, hapticsEnabled)
                                            frontIndex--
                                        }
                                        !isPulledOut && currentDrag < -flipThresholdPx -> {
                                            dragOffsetY.snapTo(0f)
                                            PaperHaptics.claspClick(view, hapticsEnabled)
                                            isPulledOut = true
                                        }
                                        else -> dragOffsetY.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 420f))
                                    }
                                }
                            } else {
                                scope.launch { dragOffsetY.snapTo(0f) }
                            }
                        }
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

                        // Rear sleeves stay seated while the front sleeve is being dragged.
                        // Only the front record follows the finger; the stack must not "sink"
                        // underneath it before the selected jacket begins moving.
                        val animatedSlotScale = slotSpec.scale
                        val animatedSlotOffsetYDp = slotSpec.offsetYDp
                        val slotDim = if (slot == 0) 0f else slotSpec.dimAlpha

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
                                        if (!isPulledOut) {
                                            // Keep the active sleeve physically under the finger.
                                            // A restrained tilt adds paper flex without hiding it
                                            // or exposing/moving the rear records first.
                                            translationY = dragOffsetY.value
                                            translationX = if (reducedMotion) 0f else dragOffsetY.value * 0.025f
                                            rotationX = if (reducedMotion) 0f else (dragDownFrac * 16f).coerceIn(0f, 16f)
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
                    counterLabel = if (sleeves.isEmpty()) "0 records" else "${frontIndex + 1} / ${sleeves.size} · List",
                    onOpenIndex = { showCrateIndex = true },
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

    if (showCrateIndex && sleeves.isNotEmpty()) {
        CrateIndexSheet(
            title = activeDivider.plateLabel,
            items = sleeves,
            selectedIndex = frontIndex,
            onDismiss = { showCrateIndex = false },
            // Keep the index open: the selected spine itself rises out of the rack.
            // Playback is deliberately a second tap on that same spine.
            onSelect = { index -> frontIndex = index },
            onPlay = { item -> showCrateIndex = false; isPulledOut = false; onSpinItem(item) }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrateIndexSheet(
    title: String,
    items: List<MusicCatalogItem>,
    selectedIndex: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onPlay: (MusicCatalogItem) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    var juttingIndex by remember(items) { mutableIntStateOf(selectedIndex) }
    val spineStock = listOf(
        Color(0xFFD8C1A2), Color(0xFFC9B5A0), Color(0xFFB9BFAE),
        Color(0xFFD7B5A9), Color(0xFFC7B9C9), Color(0xFFB9C6C0),
        Color(0xFFE0CBAE), Color(0xFFBCA58E)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.cardstockPrimary,
        contentColor = colors.inkPrimary
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 24.dp)
        ) {
            Text(title, style = typo.bodyWarm.copy(fontSize = 25.sp), color = colors.inkPrimary)
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${items.size} records · spine archive",
                    style = typo.stampMono.copy(fontSize = 10.sp, letterSpacing = 1.sp),
                    color = colors.inkSecondary
                )
                Text(
                    "SELECT A SPINE",
                    style = typo.stampMono.copy(fontSize = 8.sp, letterSpacing = 1.1.sp),
                    color = colors.inkMuted
                )
            }

            // A shallow wooden channel makes the records read as a physical collection,
            // while each row is styled as the narrow exposed edge of a jacket.
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (colors.isDark) Color(0xFF30251E) else Color(0xFFB99A77))
                    .border(1.dp, colors.antiqueBrass.copy(alpha = 0.48f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 7.dp, vertical = 9.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    itemsIndexed(items, key = { _, item -> item.uri }) { index, item ->
                        val selected = index == juttingIndex
                        val jut = animateFloatAsState(
                            targetValue = if (selected) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                            label = "crate_spine_jut_$index"
                        ).value
                        val stock = spineStock[index % spineStock.size]
                        val spineColor = if (colors.isDark) stock.copy(alpha = 0.78f) else stock
                        Row(
                            Modifier.fillMaxWidth()
                                .height(68.dp)
                                .zIndex(if (selected) 3f else 1f)
                                .graphicsLayer {
                                    translationX = 13.dp.toPx() * jut
                                    translationY = -7.dp.toPx() * jut
                                    scaleX = 1f + 0.018f * jut
                                    scaleY = 1f + 0.12f * jut
                                    shadowElevation = 7.dp.toPx() * jut
                                    cameraDistance = 18f * density
                                }
                                .paperElevationShadow(
                                    elevationDp = 1.dp + 4.dp * jut,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (selected) {
                                        if (colors.isDark) Color(0xFF80505A) else Color(0xFFE5C8C0)
                                    } else spineColor
                                )
                                .border(
                                    width = if (selected) 1.2.dp else 0.55.dp,
                                    color = if (selected) colors.waxOxbloodRose.copy(alpha = 0.78f)
                                    else Color(0xFF6C513A).copy(alpha = if (colors.isDark) 0.42f else 0.28f),
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .clickable {
                                    if (juttingIndex == index) {
                                        onPlay(item)
                                    } else {
                                        juttingIndex = index
                                        onSelect(index)
                                    }
                                }
                                .padding(start = 8.dp, end = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            // Pressed paper end-cap and tiny catalogue stamp.
                            Box(
                                Modifier.width(4.dp).height(48.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(if (selected) colors.waxOxbloodRose else Color(0xFF80664B).copy(alpha = 0.58f))
                            )
                            Column(
                                Modifier.width(23.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    "%02d".format(index + 1),
                                    style = typo.stampMono.copy(fontSize = 9.sp),
                                    color = Color(0xFF4B392A).copy(alpha = 0.82f)
                                )
                                Box(Modifier.width(17.dp).height(1.dp).background(Color(0xFF4B392A).copy(alpha = 0.35f)))
                            }
                            if (!item.artworkUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = item.artworkUrl,
                                    contentDescription = "${item.albumName.ifBlank { item.title }} cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.width(34.dp).height(48.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .border(0.6.dp, Color(0xFF6C513A).copy(alpha = 0.38f), RoundedCornerShape(3.dp))
                                )
                            } else {
                                Box(
                                    Modifier.width(34.dp).height(48.dp).clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF9C8062).copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("LP", style = typo.stampMono.copy(fontSize = 8.sp), color = Color(0xFF4B392A))
                                }
                            }
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    item.albumName.ifBlank { "Single / EP" }.uppercase(),
                                    style = typo.stampMono.copy(fontSize = 7.5.sp, letterSpacing = 0.65.sp),
                                    color = Color(0xFF514031).copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.title,
                                    style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
                                    color = Color(0xFF30251E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.artistName.ifBlank { item.subtitle },
                                    style = typo.bodyUi.copy(fontSize = 10.sp, fontStyle = FontStyle.Italic),
                                    color = Color(0xFF514031).copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                if (selected) "●" else "·",
                                style = typo.stampMono.copy(fontSize = 12.sp),
                                color = if (selected) colors.waxOxbloodRose else Color(0xFF765C43).copy(alpha = 0.55f)
                            )
                            Box(
                                Modifier.size(34.dp).clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF5B4034).copy(alpha = 0.10f))
                                    .clickable { onPlay(item) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "▶",
                                    color = if (selected) colors.waxOxbloodRose else Color(0xFF65483A),
                                    style = typo.stampMono.copy(fontSize = 11.sp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier.fillMaxWidth().height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF6D4E35).copy(alpha = 0.38f))
                )
            }
            Text(
                "Tap a spine to pull it forward · tap it again to play · ▶ plays now",
                Modifier.fillMaxWidth().padding(top = 10.dp),
                style = typo.bodyUi.copy(fontSize = 10.5.sp, fontStyle = FontStyle.Italic),
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
