package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.ActivityCompletionEntity
import com.example.data.RegulationSessionEntity
import com.example.data.ThoughtCheckEntity
import com.example.data.ThoughtRecordEntity
import com.example.data.cycle.CycleSeason
import com.example.data.fromJsonArrayString
import com.example.ui.cards.BrassShredderStripEffect
import com.example.ui.cards.TornSlipShredDialog
import com.example.ui.craft.BotanicalKind
import com.example.ui.craft.PressedBotanical
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class MemoryFilter(val label: String) {
    ALL("All"),
    CHECKS("Checks"),
    RECORDS("Records"),
    STEPS("Steps"),
    BREATH("Breath")
}

private sealed interface MemoryItem {
    val sortKey: Long
    val uniqueId: String
    val cycleDay: Int?
    val cycleSeason: String?

    data class Check(val data: ThoughtCheckEntity) : MemoryItem {
        override val sortKey get() = data.createdAt
        override val uniqueId get() = "chk_${data.id}"
        override val cycleDay get() = data.cycleDay
        override val cycleSeason get() = data.cycleSeason
    }

    data class Record(val data: ThoughtRecordEntity) : MemoryItem {
        override val sortKey get() = data.createdAt
        override val uniqueId get() = "rec_${data.id}"
        override val cycleDay get() = data.cycleDay
        override val cycleSeason get() = data.cycleSeason
    }

    data class Step(val data: ActivityCompletionEntity) : MemoryItem {
        override val sortKey get() = data.completedAt
        override val uniqueId get() = "stp_${data.id}"
        override val cycleDay get() = data.cycleDay
        override val cycleSeason get() = data.cycleSeason
    }

    data class Breath(val data: RegulationSessionEntity) : MemoryItem {
        override val sortKey get() = data.createdAt
        override val uniqueId get() = "brt_${data.id}"
        override val cycleDay get() = data.cycleDay
        override val cycleSeason get() = data.cycleSeason
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryBoxScreen(
    checks: List<ThoughtCheckEntity>,
    records: List<ThoughtRecordEntity>,
    completions: List<ActivityCompletionEntity>,
    sessions: List<RegulationSessionEntity>,
    onDeleteCheck: (Long) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onDeleteCompletion: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    cycleModeEnabled: Boolean = false
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    var filter by remember { mutableStateOf(MemoryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var tableViewForRecords by remember { mutableStateOf(false) }
    var openedItem by remember { mutableStateOf<MemoryItem?>(null) }
    var confirmShredItem by remember { mutableStateOf<MemoryItem?>(null) }
    var shreddingItemId by remember { mutableStateOf<String?>(null) }

    val dateFormat = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }

    val avgShift = remember(records) {
        if (records.isEmpty()) null
        else records.map { it.initialIntensity - it.newIntensity }.average()
    }

    val filteredItems = remember(checks, records, completions, sessions, filter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val combined = buildList {
            if (filter == MemoryFilter.ALL || filter == MemoryFilter.CHECKS) addAll(checks.map { MemoryItem.Check(it) })
            if (filter == MemoryFilter.ALL || filter == MemoryFilter.RECORDS) addAll(records.map { MemoryItem.Record(it) })
            if (filter == MemoryFilter.ALL || filter == MemoryFilter.STEPS) addAll(completions.map { MemoryItem.Step(it) })
            if (filter == MemoryFilter.ALL || filter == MemoryFilter.BREATH) addAll(sessions.map { MemoryItem.Breath(it) })
        }
        combined
            .filter { item ->
                if (q.isBlank()) true else when (item) {
                    is MemoryItem.Check -> "${item.data.situation} ${item.data.automaticThought} ${item.data.alternativeThought}".lowercase().contains(q)
                    is MemoryItem.Record -> "${item.data.situation} ${item.data.emotion} ${item.data.automaticThought} ${item.data.balancedThought}".lowercase().contains(q)
                    is MemoryItem.Step -> "${item.data.ticketTitle} ${item.data.specificTaskNote.orEmpty()}".lowercase().contains(q)
                    is MemoryItem.Breath -> "${item.data.emotionTag.orEmpty()} ${item.data.parkedDecisionNote.orEmpty()}".lowercase().contains(q)
                }
            }
            .sortedByDescending { it.sortKey }
    }

    // Shallow warm wooden index tray framing the parchment Memory Box
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.deskBackdrop,
                        colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.24f else 0.35f),
                        colors.deskBackdrop
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RubberInkStamp(
                        text = "Private Index Tray",
                        inkColor = colors.antiqueBrass,
                        rotationDegrees = -1f
                    )
                    Text(
                        text = "Memory Box",
                        style = typo.displayTitle,
                        color = colors.inkPrimary
                    )
                    Text(
                        text = "Dated sealed envelopes kept strictly on your phone.",
                        style = typo.bodyUi.copy(fontSize = 13.5.sp),
                        color = colors.inkSecondary
                    )
                }
            }

            // Gentle Keepsake Summary Card pinned with two angled washi tape strips
            item {
                Box(modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp).padding(top = 6.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .paperElevationShadow(elevationDp = 4.dp, shape = RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.cardstockPrimary)
                            .paperFiberGrain(seed = 204)
                            .border(1.dp, colors.hairline, RoundedCornerShape(18.dp))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.fillMaxWidth().height(98.dp)) {
                                Image(
                                    painter = painterResource(id = R.drawable.pressed_flowers_mat_1797772401408),
                                    contentDescription = "Pressed flower keepsake mat",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(if (colors.isDark) 0.22f else 0.72f)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = colors.cardstockPrimary.copy(alpha = 0.92f),
                                        border = BorderStroke(1.dp, colors.hairline)
                                    ) {
                                        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                            Text(
                                                "GENTLE DAYS",
                                                style = typo.stampMono.copy(fontSize = 8.5.sp),
                                                color = colors.inkMuted
                                            )
                                            Text(
                                                text = "${completions.size} pressed ${if (completions.size == 1) "flower" else "flowers"}",
                                                style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                                                color = colors.inkPrimary
                                            )
                                        }
                                    }
                                    if (avgShift != null) {
                                        val sign = if (avgShift >= 0) "-" else "+"
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.cardstockPrimary.copy(alpha = 0.92f),
                                            border = BorderStroke(1.dp, colors.hairline)
                                        ) {
                                            Column(
                                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                horizontalAlignment = Alignment.End
                                            ) {
                                                Text(
                                                    "AVG SHIFT",
                                                    style = typo.stampMono.copy(fontSize = 8.5.sp),
                                                    color = colors.inkMuted
                                                )
                                                Text(
                                                    text = "$sign${"%.1f".format(abs(avgShift))} pts",
                                                    style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                                                    color = colors.sageLeafDeep
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Pressed Flower Garden
                            if (completions.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    completions.take(18).forEach { c ->
                                        val kind = when (c.flowerStickerKey) {
                                            "lavender" -> BotanicalKind.Lavender
                                            "rose" -> BotanicalKind.WildRosePetal
                                            "eucalyptus" -> BotanicalKind.Eucalyptus
                                            else -> BotanicalKind.Chamomile
                                        }
                                        val tint = when (c.flowerStickerKey) {
                                            "lavender" -> colors.dustySlateDeep
                                            "rose" -> colors.dustyRoseDeep
                                            "eucalyptus" -> colors.sageLeafDeep
                                            else -> colors.antiqueBrass
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(colors.cardstockSecondary)
                                                .border(0.8.dp, colors.antiqueBrass.copy(alpha = 0.45f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            PressedBotanical(kind = kind, size = 20.dp, tint = tint)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Two angled washi tape strips pinning the summary card
                    WashiTapeStrip(
                        color = colors.sageLeaf,
                        rotationDegrees = -6f,
                        width = 48.dp,
                        height = 12.dp,
                        modifier = Modifier.align(Alignment.TopStart).offset(x = 20.dp, y = (-5).dp)
                    )
                    WashiTapeStrip(
                        color = colors.dustyRose,
                        rotationDegrees = 5f,
                        width = 48.dp,
                        height = 12.dp,
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = (-20).dp, y = (-5).dp)
                    )
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search your saved envelopes…", color = colors.inkMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.inkMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.cardstockPrimary,
                        unfocusedContainerColor = colors.cardstockPrimary,
                        focusedBorderColor = colors.antiqueBrass,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.inkPrimary,
                        unfocusedTextColor = colors.inkPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .testTag("memory_search_input")
                )
            }

            // Stitched Manila File Divider Filter Tabs (active tab pops gently up)
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 2.dp),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp)
                ) {
                    items(MemoryFilter.entries) { f ->
                        val active = filter == f
                        val liftY by animateDpAsState(
                            targetValue = if (active) (-4).dp else 0.dp,
                            animationSpec = spring(dampingRatio = 0.65f, stiffness = 300f),
                            label = "tab_lift_${f.name}"
                        )
                        Surface(
                            shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
                            color = if (active) colors.cardstockPrimary else colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.55f else 0.72f),
                            border = BorderStroke(
                                width = if (active) 1.2.dp else 0.8.dp,
                                color = if (active) colors.antiqueBrass else colors.hairline
                            ),
                            modifier = Modifier
                                .offset(y = liftY)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .clickable {
                                    PaperHaptics.softTick(view, hapticsEnabled)
                                    filter = f
                                }
                                .testTag("memory_filter_${f.name}")
                                .stitchedBorder(
                                    color = if (active) colors.antiqueBrass.copy(alpha = 0.45f) else Color.Transparent,
                                    insetDp = 3.dp,
                                    cornerRadiusDp = 6.dp,
                                    strokeWidthDp = 0.9.dp
                                )
                        ) {
                            Text(
                                text = f.label.uppercase(),
                                style = typo.stampMono.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (active) colors.inkPrimary else colors.inkSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            }

            // Optional Envelope / Table toggle when viewing Thought Records
            if (filter == MemoryFilter.RECORDS && records.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.cardstockSecondary,
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    PaperHaptics.softTick(view, hapticsEnabled)
                                    tableViewForRecords = !tableViewForRecords
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (tableViewForRecords) Icons.Outlined.ViewAgenda else Icons.Outlined.TableChart,
                                    contentDescription = null,
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (tableViewForRecords) "Envelope view" else "Table view",
                                    style = typo.bodyUi.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                                    color = colors.inkPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Empty State
            if (filteredItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .paperElevationShadow(elevationDp = 4.dp, shape = RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.cardstockPrimary)
                            .paperFiberGrain(seed = 502)
                            .border(1.dp, colors.hairline, RoundedCornerShape(18.dp))
                            .padding(22.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.keepsake_memory_box_1797772379692),
                                contentDescription = "Empty keepsake box illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(168.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Text(
                                text = if (searchQuery.isBlank()) "Your tray is quietly waiting" else "No envelopes match that note",
                                style = typo.cardCover,
                                color = colors.inkPrimary
                            )
                            Text(
                                text = "Whenever you finish a card on your desk, it will be wax-sealed and tucked gently right here.",
                                style = typo.bodyWarm.copy(fontSize = 14.sp),
                                color = colors.inkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else if (filter == MemoryFilter.RECORDS && tableViewForRecords) {
                item {
                    ThoughtRecordsTable(records = records)
                }
            } else {
                itemsIndexed(filteredItems, key = { _, it -> it.uniqueId }) { idx, item ->
                    val meta = rememberEnvelopeMeta(item)
                    if (shreddingItemId == item.uniqueId) {
                        BrassShredderStripEffect(
                            envelopeAccent = meta.accent,
                            title = meta.title,
                            hapticsEnabled = hapticsEnabled,
                            onShredComplete = {
                                when (item) {
                                    is MemoryItem.Check -> onDeleteCheck(item.data.id)
                                    is MemoryItem.Record -> onDeleteRecord(item.data.id)
                                    is MemoryItem.Step -> onDeleteCompletion(item.data.id)
                                    is MemoryItem.Breath -> onDeleteSession(item.data.id)
                                }
                                shreddingItemId = null
                            },
                            modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp)
                        )
                    } else {
                        // Calm spring stagger on filter switch
                        val enterAlpha = remember(filter) { Animatable(if (reducedMotion) 1f else 0f) }
                        val enterX = remember(filter) { Animatable(if (reducedMotion) 0f else 18f) }
                        LaunchedEffect(filter, item.uniqueId, reducedMotion) {
                            if (!reducedMotion) {
                                delay((idx.coerceAtMost(8)) * 32L)
                                enterAlpha.animateTo(1f, tween(200))
                                enterX.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = 240f))
                            }
                        }

                        SwipeableSealedEnvelopeRow(
                            item = item,
                            meta = meta,
                            formattedDate = dateFormat.format(Date(item.sortKey)),
                            hapticsEnabled = hapticsEnabled,
                            showSeasonDot = cycleModeEnabled,
                            onOpen = {
                                PaperHaptics.claspClick(view, hapticsEnabled)
                                openedItem = item
                            },
                            onRequestShred = {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                confirmShredItem = item
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 620.dp)
                                .graphicsLayer {
                                    alpha = enterAlpha.value
                                    translationX = enterX.value.dp.toPx()
                                }
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(22.dp)) }
        }
    }

    // Crisp 320ms Re-Open Envelope Fold Replay Dialog
    openedItem?.let { item ->
        val meta = rememberEnvelopeMeta(item)
        val openAnim = remember(item.uniqueId) { Animatable(if (reducedMotion) 1f else 0f) }
        LaunchedEffect(item.uniqueId) {
            if (!reducedMotion) {
                openAnim.animateTo(1f, tween(320))
            }
        }
        Dialog(onDismissRequest = { openedItem = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        this.cameraDistance = cameraDistance
                        transformOrigin = TransformOrigin(0.5f, 0.25f)
                        if (!reducedMotion) {
                            rotationX = (1f - openAnim.value) * 32f
                            scaleX = 0.90f + openAnim.value * 0.10f
                            scaleY = 0.90f + openAnim.value * 0.10f
                            alpha = (0.35f + openAnim.value * 0.65f).coerceIn(0f, 1f)
                        }
                    }
                    .paperElevationShadow(elevationDp = 12.dp, shape = RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.cardstockPrimary)
                    .paperFiberGrain(seed = 610)
                    .border(1.2.dp, meta.accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .stitchedBorder(
                        color = meta.accent.copy(alpha = 0.28f),
                        insetDp = 8.dp,
                        cornerRadiusDp = 14.dp,
                        strokeWidthDp = 1.dp
                    )
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RubberInkStamp(
                            text = dateFormat.format(Date(item.sortKey)),
                            inkColor = colors.inkSecondary,
                            rotationDegrees = 0f
                        )
                        IconButton(onClick = { openedItem = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.inkPrimary)
                        }
                    }

                    if (cycleModeEnabled) {
                        SeasonMarkerPill(
                            cycleDay = item.cycleDay,
                            cycleSeasonRaw = item.cycleSeason
                        )
                    }

                    when (item) {
                        is MemoryItem.Check -> {
                            Text("Pause & Check", style = typo.cardCover, color = colors.inkPrimary)
                            DetailField("What happened", item.data.situation)
                            DetailField("Automatic thought", item.data.automaticThought)
                            DetailField("Assuming without evidence?", "${item.data.assumingWithoutEvidence} ${item.data.assumptionNote?.let { "— $it" }.orEmpty()}")
                            DetailField("Necessarily true?", "${item.data.necessarilyTrue} ${item.data.necessarilyTrueNote?.let { "— $it" }.orEmpty()}")
                            DetailField("Realistic alternative", item.data.alternativeThought)
                        }
                        is MemoryItem.Record -> {
                            Text("Thought Record", style = typo.cardCover, color = colors.inkPrimary)
                            DetailField("Situation", item.data.situation)
                            DetailField("Emotion & Shift", "${item.data.emotion}: ${item.data.initialIntensity}/10 → ${item.data.newIntensity}/10")
                            DetailField("Automatic thought", item.data.automaticThought)
                            val evFor = item.data.evidenceForJson.fromJsonArrayString()
                            val evAgainst = item.data.evidenceAgainstJson.fromJsonArrayString()
                            if (evFor.isNotEmpty()) DetailField("Evidence for", evFor.joinToString("\n• ", prefix = "• "))
                            if (evAgainst.isNotEmpty()) DetailField("Evidence against", evAgainst.joinToString("\n• ", prefix = "• "))
                            DetailField("Balanced thought", item.data.balancedThought)
                        }
                        is MemoryItem.Step -> {
                            Text("Small Gentle Step", style = typo.cardCover, color = colors.inkPrimary)
                            DetailField("Ticket", item.data.ticketTitle)
                            item.data.specificTaskNote?.let { DetailField("Small task", it) }
                            item.data.moodBefore?.let { DetailField("Before", it) }
                            item.data.moodAfter?.let { DetailField("After", it) }
                        }
                        is MemoryItem.Breath -> {
                            Text("Take a Breather", style = typo.cardCover, color = colors.inkPrimary)
                            item.data.emotionTag?.let { DetailField("Named feeling", it) }
                            DetailField("Breath cycles", "${item.data.breathCyclesCompleted}")
                            item.data.parkedDecisionNote?.let { DetailField("Parked for later", it) }
                            DetailField("Outcome", item.data.outcome)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = {
                            val toShred = item
                            openedItem = null
                            confirmShredItem = toShred
                        }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = colors.dustyRoseDeep, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Shred note", color = colors.dustyRoseDeep)
                        }
                    }
                }
            }
        }
    }

    // Pinned Torn-Slip Confirmation Dialog
    confirmShredItem?.let { item ->
        TornSlipShredDialog(
            onConfirmShred = {
                confirmShredItem = null
                shreddingItemId = item.uniqueId
            },
            onDismiss = { confirmShredItem = null }
        )
    }
}

@Composable
private fun SwipeableSealedEnvelopeRow(
    item: MemoryItem,
    meta: EnvelopeMeta,
    formattedDate: String,
    hapticsEnabled: Boolean,
    showSeasonDot: Boolean,
    onOpen: () -> Unit,
    onRequestShred: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    var dragX by remember { mutableFloatStateOf(0f) }

    Box(modifier = modifier.clip(RoundedCornerShape(14.dp))) {
        // Revealed discreet sepia ink shred action underneath on swipe left
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(colors.dustyRose.copy(alpha = 0.22f))
                .padding(end = 16.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            IconButton(
                onClick = {
                    dragX = 0f
                    onRequestShred()
                }
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Shred note",
                    tint = colors.dustyRoseDeep
                )
            }
        }

        // Front sealed mini envelope card
        Box(
            modifier = Modifier
                .offset { IntOffset(dragX.roundToInt(), 0) }
                .pointerInput(item.uniqueId) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragX < -120f) {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                onRequestShred()
                            }
                            dragX = 0f
                        },
                        onDragCancel = { dragX = 0f },
                        onHorizontalDrag = { change, amount ->
                            val next = (dragX + amount).coerceIn(-180f, 0f)
                            if (next < 0f || dragX < 0f) {
                                change.consume()
                                dragX = next
                            }
                        }
                    )
                }
                .fillMaxWidth()
                .paperElevationShadow(elevationDp = 3.dp, shape = RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(colors.cardstockPrimary)
                .paperFiberGrain(seed = 300 + (item.uniqueId.hashCode() and 0xFF))
                .border(1.dp, meta.accent.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                .clickable(onClick = onOpen)
                .testTag("memory_item_${item.uniqueId}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Miniature matching wax seal badge
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(meta.accent.copy(alpha = 0.9f), meta.accent)
                            )
                        )
                        .border(1.2.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(meta.icon, contentDescription = null, tint = Color(0xFFFAF6F0), modifier = Modifier.size(19.dp))
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RubberInkStamp(
                            text = meta.stamp,
                            inkColor = meta.accent,
                            rotationDegrees = -1.2f
                        )
                        Text(
                            text = formattedDate,
                            style = typo.stampMono.copy(fontSize = 8.5.sp, letterSpacing = 0.5.sp),
                            color = colors.inkMuted,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = meta.title,
                        style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp),
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (meta.preview.isNotBlank()) {
                        Text(
                            text = meta.preview,
                            style = typo.bodyUi.copy(fontSize = 12.5.sp),
                            color = colors.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showSeasonDot) {
                        SeasonMarkerPill(
                            cycleDay = item.cycleDay,
                            cycleSeasonRaw = item.cycleSeason,
                            modifier = Modifier
                                .padding(top = 3.dp)
                                .testTag("memory_season_dot_${item.uniqueId}")
                        )
                    }
                }

                IconButton(onClick = onRequestShred) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Shred card",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonMarkerPill(
    cycleDay: Int?,
    cycleSeasonRaw: String?,
    modifier: Modifier = Modifier
) {
    val season = CycleSeason.fromStored(cycleSeasonRaw)?.takeIf { it != CycleSeason.CLASSIC }
    if (cycleDay == null && season == null) return
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val shortSeason = when (season) {
        CycleSeason.REST_HEARTH -> "REST"
        CycleSeason.FRESH_SHEET -> "FRESH"
        CycleSeason.FULL_BLOOM -> "BLOOM"
        CycleSeason.SOFT_DUSK -> "DUSK"
        else -> null
    }
    val dotColor = when (season) {
        CycleSeason.REST_HEARTH -> if (colors.isDark) Color(0xFFD89AA0) else colors.waxOxbloodRose
        CycleSeason.FRESH_SHEET -> colors.sageLeafDeep
        CycleSeason.FULL_BLOOM -> colors.antiqueBrass
        CycleSeason.SOFT_DUSK -> if (colors.isDark) Color(0xFFD3B8DE) else colors.dustyRoseDeep
        else -> colors.antiqueBrass
    }
    val label = buildList {
        if (cycleDay != null && cycleDay > 0) add("D$cycleDay")
        if (shortSeason != null) add(shortSeason)
    }.joinToString(" · ")
    if (label.isEmpty()) return

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor.copy(alpha = 0.85f))
        )
        Text(
            text = label,
            style = typo.stampMono.copy(fontSize = 8.2.sp, letterSpacing = 0.6.sp),
            color = colors.inkMuted,
            maxLines = 1
        )
    }
}

private data class EnvelopeMeta(
    val stamp: String,
    val title: String,
    val preview: String,
    val accent: Color,
    val icon: ImageVector
)

@Composable
private fun rememberEnvelopeMeta(item: MemoryItem): EnvelopeMeta {
    val c = PaperStudio.colors
    return when (item) {
        is MemoryItem.Check -> EnvelopeMeta(
            "CHECK",
            item.data.situation.ifBlank { "Thought Check" },
            item.data.alternativeThought.ifBlank { item.data.automaticThought },
            c.sageLeafDeep,
            Icons.Outlined.Eco
        )
        is MemoryItem.Record -> EnvelopeMeta(
            "${item.data.initialIntensity}→${item.data.newIntensity}",
            "${item.data.emotion} · ${item.data.situation}",
            item.data.balancedThought.ifBlank { item.data.automaticThought },
            c.dustySlateDeep,
            Icons.Outlined.AutoStories
        )
        is MemoryItem.Step -> EnvelopeMeta(
            "STEP",
            item.data.ticketTitle,
            item.data.specificTaskNote ?: item.data.moodAfter ?: "Pressed flower earned",
            c.terracottaDeep,
            Icons.Outlined.ConfirmationNumber
        )
        is MemoryItem.Breath -> EnvelopeMeta(
            "BREATH",
            item.data.emotionTag ?: "Calming pause",
            item.data.parkedDecisionNote ?: "${item.data.breathCyclesCompleted} gentle breath cycles",
            c.dustyRoseDeep,
            Icons.Outlined.Spa
        )
    }
}

@Composable
private fun ThoughtRecordsTable(records: List<ThoughtRecordEntity>) {
    val colors = PaperStudio.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 620.dp)
            .paperElevationShadow(elevationDp = 3.dp, shape = RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardstockPrimary)
            .border(1.dp, colors.dustySlate.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(12.dp)) {
            Row(modifier = Modifier.padding(bottom = 8.dp)) {
                TableCell("Situation", 120.dp, bold = true)
                TableCell("Emotion", 90.dp, bold = true)
                TableCell("Auto Thought", 140.dp, bold = true)
                TableCell("Balanced Thought", 150.dp, bold = true)
                TableCell("Shift", 68.dp, bold = true)
            }
            HorizontalDivider(color = colors.hairline)
            records.forEach { rec ->
                Row(modifier = Modifier.padding(vertical = 8.dp)) {
                    TableCell(rec.situation, 120.dp)
                    TableCell(rec.emotion, 90.dp)
                    TableCell(rec.automaticThought, 140.dp)
                    TableCell(rec.balancedThought, 150.dp)
                    TableCell("${rec.initialIntensity}→${rec.newIntensity}", 68.dp)
                }
                HorizontalDivider(color = colors.hairline.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun TableCell(text: String, width: Dp, bold: Boolean = false) {
    Text(
        text = text.ifBlank { "—" },
        style = PaperStudio.typography.bodyUi.copy(
            fontSize = 12.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        ),
        color = PaperStudio.colors.inkPrimary,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(end = 8.dp)
    )
}

@Composable
private fun DetailField(label: String, value: String) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label.uppercase(),
            style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.sp),
            color = colors.inkMuted
        )
        Text(
            value.ifBlank { "—" },
            style = typo.bodyWarm.copy(fontSize = 14.5.sp),
            color = colors.inkPrimary
        )
    }
}
