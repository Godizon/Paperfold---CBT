package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperfoldSettings
import com.example.data.ThoughtRecordEntity
import com.example.data.toJsonArrayString
import com.example.ui.ThoughtRecordSeed
import com.example.ui.cards.AccordionBookletCover
import com.example.ui.cards.AccordionCloseWrapOverlay
import com.example.ui.cards.AccordionEyeletProgress
import com.example.ui.cards.IntensityShiftComparisonRibbon
import com.example.ui.cards.PaperBalanceScale
import com.example.ui.cards.WatercolorIntensityWash
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.SilkRibbonSlider
import com.example.ui.craft.TornSlipShape
import com.example.ui.craft.WashiTapeStrip
import com.example.ui.craft.foldCreaseOverlay
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.rememberCameraDistancePx
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Exercise2AccordionScreen(
    settings: PaperfoldSettings,
    seed: ThoughtRecordSeed?,
    onBack: () -> Unit,
    onSave: (ThoughtRecordEntity) -> Unit,
    onTakeBreather: () -> Unit = {},
    onCrumpleToss: () -> Unit = {}
) {
    BackHandler { onBack() }

    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val cameraDistance = rememberCameraDistancePx()

    var isUntying by remember { mutableStateOf(false) }
    var isOpened by remember { mutableStateOf(seed != null && (seed.situation.isNotBlank() || seed.automaticThought.isNotBlank())) }
    var isClosing by remember { mutableStateOf(false) }
    var classicTablePreview by remember { mutableStateOf(false) }

    val panelLabels = listOf("Sit.", "Emo.", "Auto", "Evid.", "Bal.", "Shift")
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 6 })
    val visitedPanels = remember { mutableStateListOf(0) }

    // Preserved Exercise 2 fields & state
    var situation by remember { mutableStateOf(seed?.situation ?: "") }
    var showHint by remember { mutableStateOf(false) }

    val emotionList = remember {
        mutableStateListOf("Anger", "Sadness", "Anxious", "Hurt", "Overwhelmed", "Frustrated", "All tangled", "Not sure yet")
    }
    val selectedEmotions = remember { mutableStateListOf<String>() }
    val selectedSignals = remember { mutableStateListOf<String>() }
    val bodySignalsList = remember {
        listOf("Tearing up", "Gone quiet", "Heavy / tired", "Snappy", "Tight / restless")
    }
    val combinedEmotionLabel: String = (selectedEmotions + selectedSignals)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(", ")
        ?: "Quiet moment"
    var showCustomEmotion by remember { mutableStateOf(false) }
    var customEmotionText by remember { mutableStateOf("") }
    var initialIntensity by remember { mutableIntStateOf(7) }

    var automaticThought by remember { mutableStateOf(seed?.automaticThought ?: "") }

    val evidenceFor = remember { mutableStateListOf<String>() }
    var evidenceForDraft by remember { mutableStateOf("") }
    val evidenceAgainst = remember { mutableStateListOf<String>() }
    var evidenceAgainstDraft by remember { mutableStateOf("") }

    var balancedThought by remember { mutableStateOf("") }
    var newIntensity by remember { mutableIntStateOf(4) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.dustySlateDeep,
        unfocusedBorderColor = colors.hairline,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedContainerColor = colors.cardstockPrimary.copy(alpha = 0.9f),
        unfocusedContainerColor = colors.cardstockPrimary.copy(alpha = 0.78f),
        cursorColor = colors.dustySlateDeep
    )

    fun startUntieAndOpen() {
        if (isUntying || isOpened) return
        isUntying = true
        scope.launch {
            delay(if (reducedMotion) 120L else 520L)
            isOpened = true
        }
    }

    fun jumpToPanel(idx: Int) {
        if (idx !in visitedPanels) visitedPanels.add(idx)
        scope.launch { pagerState.animateScrollToPage(idx) }
    }

    fun triggerFoldAndSave() {
        if (isClosing) return
        PaperHaptics.waxCrack(view, settings.hapticsEnabled)
        isClosing = true
        scope.launch {
            delay(if (reducedMotion) 200L else 480L)
            onSave(
                ThoughtRecordEntity(
                    createdAt = System.currentTimeMillis(),
                    situation = situation.trim().ifBlank { "Reflected moment" },
                    emotion = combinedEmotionLabel,
                    initialIntensity = initialIntensity,
                    automaticThought = automaticThought.trim(),
                    evidenceForJson = evidenceFor.toList().toJsonArrayString(),
                    evidenceAgainstJson = evidenceAgainst.toList().toJsonArrayString(),
                    balancedThought = balancedThought.trim(),
                    newIntensity = newIntensity
                )
            )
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
        // Top Header + Table View Toggle Icon
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("ex2_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Desk", tint = colors.inkPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RubberInkStamp(text = "Card 04 · Accordion", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                Spacer(Modifier.height(2.dp))
                Text("Unfold the Thought", style = typo.cardCover, color = colors.inkPrimary)
            }
            IconButton(
                onClick = { classicTablePreview = !classicTablePreview },
                modifier = Modifier.testTag("ex2_table_toggle")
            ) {
                Icon(
                    imageVector = if (classicTablePreview) Icons.Outlined.ViewCarousel else Icons.Outlined.TableChart,
                    contentDescription = if (classicTablePreview) "Switch to accordion" else "Preview classic lined table",
                    tint = colors.dustySlateDeep
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        when {
            isClosing -> {
                AccordionCloseWrapOverlay(modifier = Modifier.widthIn(max = 560.dp))
            }

            !isOpened -> {
                AccordionBookletCover(
                    isUntying = isUntying,
                    onUntieRequested = { startUntieAndOpen() },
                    hapticsEnabled = settings.hapticsEnabled,
                    modifier = Modifier.widthIn(max = 500.dp)
                )
            }

            classicTablePreview -> {
                // Classic lined Thought Record table layout preview
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardstockPrimary,
                    border = BorderStroke(1.dp, colors.dustySlate),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .paperElevationShadow(4.dp, shape = RoundedCornerShape(16.dp))
                        .paperFiberGrain()
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RubberInkStamp("Classic Thought Record", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                        ClassicRow("Situation", situation)
                        ClassicRow("Emotion", "$combinedEmotionLabel ($initialIntensity/10)")
                        ClassicRow("Automatic Thought", automaticThought)
                        ClassicRow("Evidence For", evidenceFor.joinToString("; "))
                        ClassicRow("Evidence Against", evidenceAgainst.joinToString("; "))
                        ClassicRow("Balanced Thought", balancedThought)
                        ClassicRow("New Intensity", "$newIntensity/10")
                    }
                }
            }

            else -> {
                // 6-Eyelet Brass Progress Thread
                AccordionEyeletProgress(
                    currentPanel = pagerState.currentPage,
                    visitedPanels = visitedPanels.toSet(),
                    labels = panelLabels,
                    onSelectPanel = { jumpToPanel(it) },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).padding(horizontal = 4.dp)
                )

                Spacer(Modifier.height(12.dp))

                // Horizontal Concertina Pager with shared vertical spine rotationY = ±fraction * 36°
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                ) { page ->
                    val signedOffset = (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction
                    val absOffset = signedOffset.absoluteValue.coerceIn(0f, 1f)
                    val spineRotY = if (reducedMotion) 0f else (signedOffset * -36f).coerceIn(-36f, 36f)
                    val settleProgress = (1f - absOffset).coerceIn(0f, 1f)

                    if (page == pagerState.currentPage && page !in visitedPanels) {
                        visitedPanels.add(page)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .graphicsLayer {
                                this.cameraDistance = cameraDistance
                                transformOrigin = if (signedOffset >= 0f) TransformOrigin(0f, 0.5f) else TransformOrigin(1f, 0.5f)
                                rotationY = spineRotY
                            }
                            .paperElevationShadow(elevationDp = 6.dp, rotationDegrees = spineRotY, shape = RoundedCornerShape(18.dp))
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.cardstockPrimary)
                            .paperFiberGrain()
                            .stitchedBorder(insetDp = 8.dp, cornerRadiusDp = 12.dp)
                            .foldCreaseOverlay(progress = settleProgress, isVertical = true, isValley = page % 2 == 0)
                            .border(1.dp, colors.dustySlate.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    ) {
                        // Dynamic Watercolor Wash behind Panel 2 (Initial) and Panel 6 (New)
                        if (page == 1) {
                            WatercolorIntensityWash(intensity = initialIntensity, modifier = Modifier.matchParentSize())
                        } else if (page == 5) {
                            WatercolorIntensityWash(intensity = newIntensity, modifier = Modifier.matchParentSize())
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            when (page) {
                                0 -> {
                                    // Panel 1 — Situation
                                    RubberInkStamp("Panel 1 · Situation", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                                    Text("What happened?", style = typo.cardCover, color = colors.inkPrimary)
                                    OutlinedTextField(
                                        value = situation,
                                        onValueChange = { situation = it },
                                        placeholder = { Text("Describe the moment briefly…", color = colors.inkMuted) },
                                        minLines = 4,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("ex2_situation_input")
                                    )
                                    // Collapsible washi-taped example slip
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Surface(
                                            onClick = { showHint = !showHint },
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.cardstockSecondary,
                                            border = BorderStroke(0.8.dp, colors.hairline)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = colors.antiqueBrass, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = if (showHint) "Example: “Partner disagreed with me.”" else "Tap to peek at an example",
                                                    style = typo.bodyUi.copy(fontSize = 13.sp, fontStyle = if (showHint) FontStyle.Italic else FontStyle.Normal),
                                                    color = colors.inkSecondary
                                                )
                                            }
                                        }
                                        WashiTapeStrip(
                                            color = colors.dustySlate,
                                            rotationDegrees = -4f,
                                            width = 36.dp,
                                            height = 10.dp,
                                            modifier = Modifier.align(Alignment.TopEnd).offset(x = (-10).dp, y = (-4).dp)
                                        )
                                    }
                                }

                                1 -> {
                                    // Panel 2 — Multi-Select Emotions, Body Signals & Initial Intensity Silk Ribbon Slider
                                    RubberInkStamp("Panel 2 · Emotion", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                                    Text("What feels present right now?", style = typo.cardCover, color = colors.inkPrimary)
                                    Text(
                                        "Pick as many as fit—feelings love to mix.",
                                        style = typo.bodyUi.copy(fontSize = 13.sp, fontStyle = FontStyle.Italic),
                                        color = colors.inkSecondary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        emotionList.forEach { emo ->
                                            val selected = emo in selectedEmotions
                                            RubberInkStamp(
                                                text = emo,
                                                inkColor = if (selected) colors.waxSlateInk else colors.inkMuted,
                                                pressed = selected,
                                                onClick = {
                                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                    if (selected) selectedEmotions.remove(emo) else selectedEmotions.add(emo)
                                                },
                                                modifier = Modifier
                                                    .background(if (selected) colors.dustySlate.copy(alpha = 0.25f) else Color.Transparent, RoundedCornerShape(4.dp))
                                                    .testTag("ex2_emotion_$emo")
                                            )
                                        }
                                        RubberInkStamp(
                                            text = "+ Custom",
                                            inkColor = colors.antiqueBrass,
                                            onClick = { showCustomEmotion = !showCustomEmotion }
                                        )
                                    }
                                    Text(
                                        "Or just how it feels right now:",
                                        style = typo.bodyUi.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                                        color = colors.inkMuted
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        bodySignalsList.forEach { sig ->
                                            val selected = sig in selectedSignals
                                            RubberInkStamp(
                                                text = sig,
                                                inkColor = if (selected) colors.terracottaDeep else colors.inkMuted,
                                                pressed = selected,
                                                onClick = {
                                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                    if (selected) selectedSignals.remove(sig) else selectedSignals.add(sig)
                                                },
                                                modifier = Modifier
                                                    .background(if (selected) colors.terracotta.copy(alpha = 0.22f) else Color.Transparent, RoundedCornerShape(4.dp))
                                                    .testTag("ex2_signal_$sig")
                                            )
                                        }
                                    }
                                    val totalPicked = selectedEmotions.size + selectedSignals.size
                                    AnimatedVisibility(visible = totalPicked >= 2) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = colors.dustySlate.copy(alpha = 0.14f),
                                            border = BorderStroke(1.dp, colors.dustySlate.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "“You don't have to untangle everything right now. Notice what's here like weather passing.”",
                                                style = typo.handwrittenAccent.copy(fontSize = 19.sp, lineHeight = 24.sp),
                                                color = colors.inkPrimary,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    }
                                    AnimatedVisibility(visible = showCustomEmotion) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedTextField(
                                                value = customEmotionText,
                                                onValueChange = { customEmotionText = it },
                                                placeholder = { Text("Name a feeling…", color = colors.inkMuted) },
                                                singleLine = true,
                                                colors = fieldColors,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    val clean = customEmotionText.trim()
                                                    if (clean.isNotBlank()) {
                                                        if (!emotionList.contains(clean)) emotionList.add(clean)
                                                        if (clean !in selectedEmotions) selectedEmotions.add(clean)
                                                        customEmotionText = ""
                                                        showCustomEmotion = false
                                                    }
                                                }
                                            ) { Text("Add") }
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (totalPicked == 0) "Overall intensity" else "Intensity right now",
                                            style = typo.bodyWarm,
                                            color = colors.inkPrimary
                                        )
                                        RubberInkStamp("$initialIntensity / 10", inkColor = colors.waxSlateInk, rotationDegrees = 0f)
                                    }
                                    SilkRibbonSlider(
                                        value = initialIntensity,
                                        onValueChange = { initialIntensity = it },
                                        ribbonColor = colors.dustySlate,
                                        hapticsEnabled = settings.hapticsEnabled
                                    )
                                }

                                2 -> {
                                    // Panel 3 — Automatic Thought (TornSlipShape held by two angled WashiTapeStrips)
                                    RubberInkStamp("Panel 3 · Automatic Thought", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                                    Text("What thought popped up right away?", style = typo.cardCover, color = colors.inkPrimary)
                                    Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                        Surface(
                                            shape = TornSlipShape(seed = 42, tearAmplitudeDp = 4.dp),
                                            color = colors.cardstockSecondary,
                                            border = BorderStroke(1.dp, colors.hairline),
                                            modifier = Modifier.fillMaxWidth().paperFiberGrain()
                                        ) {
                                            OutlinedTextField(
                                                value = automaticThought,
                                                onValueChange = { automaticThought = it },
                                                placeholder = { Text("e.g., “They never understand me.”", color = colors.inkMuted) },
                                                minLines = 4,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color.Transparent,
                                                    unfocusedBorderColor = Color.Transparent,
                                                    focusedContainerColor = Color.Transparent,
                                                    unfocusedContainerColor = Color.Transparent,
                                                    focusedTextColor = colors.inkPrimary,
                                                    unfocusedTextColor = colors.inkPrimary
                                                ),
                                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag("ex2_thought_input")
                                            )
                                        }
                                        WashiTapeStrip(
                                            color = colors.dustySlate,
                                            rotationDegrees = -14f,
                                            width = 44.dp,
                                            height = 12.dp,
                                            modifier = Modifier.align(Alignment.TopStart).offset(x = (-6).dp, y = (-4).dp)
                                        )
                                        WashiTapeStrip(
                                            color = colors.dustyRose,
                                            rotationDegrees = 12f,
                                            width = 44.dp,
                                            height = 12.dp,
                                            modifier = Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-4).dp)
                                        )
                                    }
                                }

                                3 -> {
                                    // Panel 4 — Signature Pop-Up Paper Balance Scale + Two Columns
                                    RubberInkStamp("Panel 4 · Evidence Scale", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                                    Text("Weigh both sides gently", style = typo.cardCover, color = colors.inkPrimary)

                                    PaperBalanceScale(
                                        leftCount = evidenceFor.size,
                                        rightCount = evidenceAgainst.size,
                                        settleProgress = settleProgress
                                    )

                                    // Evidence FOR (Kraft slips)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.48f else 0.55f),
                                        border = BorderStroke(1.dp, colors.hairline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Evidence FOR (${evidenceFor.size})", style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = colors.inkPrimary)
                                            evidenceFor.forEachIndexed { idx, txt ->
                                                SlipItem(txt) { evidenceFor.removeAt(idx) }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(
                                                    value = evidenceForDraft,
                                                    onValueChange = { evidenceForDraft = it },
                                                    placeholder = { Text("e.g., We disagreed today", color = colors.inkMuted) },
                                                    singleLine = true,
                                                    colors = fieldColors,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f).testTag("ex2_ev_for_input")
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val v = evidenceForDraft.trim()
                                                        if (v.isNotBlank()) {
                                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                            evidenceFor.add(v)
                                                            evidenceForDraft = ""
                                                        }
                                                    },
                                                    modifier = Modifier.clip(CircleShape).background(colors.antiqueBrass.copy(alpha = 0.25f)).testTag("ex2_ev_for_add")
                                                ) { Icon(Icons.Rounded.Add, contentDescription = "Add evidence for", tint = colors.inkPrimary) }
                                            }
                                        }
                                    }

                                    // Evidence AGAINST (Sage slips)
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.sageLeaf.copy(alpha = if (colors.isDark) 0.28f else 0.24f),
                                        border = BorderStroke(1.dp, colors.sageLeafDeep.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Evidence AGAINST (${evidenceAgainst.size})", style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp), color = colors.inkPrimary)
                                            evidenceAgainst.forEachIndexed { idx, txt ->
                                                SlipItem(txt) { evidenceAgainst.removeAt(idx) }
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                OutlinedTextField(
                                                    value = evidenceAgainstDraft,
                                                    onValueChange = { evidenceAgainstDraft = it },
                                                    placeholder = { Text("e.g., They usually listen", color = colors.inkMuted) },
                                                    singleLine = true,
                                                    colors = fieldColors,
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.weight(1f).testTag("ex2_ev_against_input")
                                                )
                                                IconButton(
                                                    onClick = {
                                                        val v = evidenceAgainstDraft.trim()
                                                        if (v.isNotBlank()) {
                                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                                            evidenceAgainst.add(v)
                                                            evidenceAgainstDraft = ""
                                                        }
                                                    },
                                                    modifier = Modifier.clip(CircleShape).background(colors.sageLeaf.copy(alpha = 0.45f)).testTag("ex2_ev_against_add")
                                                ) { Icon(Icons.Rounded.Add, contentDescription = "Add evidence against", tint = colors.inkPrimary) }
                                            }
                                        }
                                    }
                                }

                                4 -> {
                                    // Panel 5 — Balanced Thought with pinned read-only Evidence reference chips
                                    RubberInkStamp("Panel 5 · Balanced Thought", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                                    Text("Bringing both sides together", style = typo.cardCover, color = colors.inkPrimary)
                                    if (evidenceFor.isNotEmpty() || evidenceAgainst.isNotEmpty()) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(Modifier.weight(1f)) {
                                                Surface(shape = RoundedCornerShape(10.dp), color = colors.cardstockKraft.copy(alpha = 0.42f), modifier = Modifier.fillMaxWidth()) {
                                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Text("FOR", style = typo.stampMono.copy(fontSize = 8.5.sp), color = colors.inkSecondary)
                                                        evidenceFor.take(3).forEach { Text("• $it", style = typo.bodyUi.copy(fontSize = 12.sp), color = colors.inkPrimary) }
                                                    }
                                                }
                                                WashiTapeStrip(color = colors.kraftAccent, rotationDegrees = -4f, width = 30.dp, height = 9.dp, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-4).dp))
                                            }
                                            Box(Modifier.weight(1f)) {
                                                Surface(shape = RoundedCornerShape(10.dp), color = colors.sageLeaf.copy(alpha = 0.25f), modifier = Modifier.fillMaxWidth()) {
                                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                        Text("AGAINST", style = typo.stampMono.copy(fontSize = 8.5.sp), color = colors.sageLeafDeep)
                                                        evidenceAgainst.take(3).forEach { Text("• $it", style = typo.bodyUi.copy(fontSize = 12.sp), color = colors.inkPrimary) }
                                                    }
                                                }
                                                WashiTapeStrip(color = colors.sageLeaf, rotationDegrees = 4f, width = 30.dp, height = 9.dp, modifier = Modifier.align(Alignment.TopCenter).offset(y = (-4).dp))
                                            }
                                        }
                                    }
                                    OutlinedTextField(
                                        value = balancedThought,
                                        onValueChange = { balancedThought = it },
                                        placeholder = {
                                            Text("e.g., We disagree sometimes, but that doesn't mean they don't understand me.", color = colors.inkMuted)
                                        },
                                        minLines = 4,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("ex2_balanced_input")
                                    )
                                }

                                5 -> {
                                    // Panel 6 — New Intensity Silk Ribbon Slider + Before → After Shift Comparison Ribbon
                                    RubberInkStamp("Panel 6 · Shift", inkColor = colors.dustySlateDeep, rotationDegrees = 0f)
                                    Text("How does this feel now?", style = typo.cardCover, color = colors.inkPrimary)
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("New intensity", style = typo.bodyWarm, color = colors.inkPrimary)
                                        RubberInkStamp("$newIntensity / 10", inkColor = colors.waxBotanicalSage, rotationDegrees = 0f)
                                    }
                                    SilkRibbonSlider(
                                        value = newIntensity,
                                        onValueChange = { newIntensity = it },
                                        ribbonColor = colors.sageLeaf,
                                        hapticsEnabled = settings.hapticsEnabled
                                    )
                                    IntensityShiftComparisonRibbon(
                                        initialIntensity = initialIntensity,
                                        newIntensity = newIntensity
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Discreet bottom fold arrows & Fold/Save action
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pagerState.currentPage > 0) {
                        OutlinedButton(
                            onClick = { jumpToPanel(pagerState.currentPage - 1) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text("← Prev Fold", color = colors.inkPrimary)
                        }
                    }
                    if (pagerState.currentPage < 5) {
                        Button(
                            onClick = { jumpToPanel(pagerState.currentPage + 1) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.waxSlateInk, contentColor = Color(0xFFFAF6F0)),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("ex2_next_button")
                        ) {
                            Text("Next Fold →")
                        }
                    } else {
                        Button(
                            onClick = { triggerFoldAndSave() },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.waxBotanicalSage, contentColor = Color(0xFFFAF6F0)),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("ex2_save_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Fold & Save")
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Friendly anti-overthinking escape hatch + draft save
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.cardstockSecondary.copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Too tired to analyze this?",
                            style = typo.handwrittenAccent.copy(fontSize = 19.sp),
                            color = colors.inkSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    onTakeBreather()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.dustyRose),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ex2_escape_breathe")
                            ) {
                                Text("Take a breather", maxLines = 1, color = colors.inkPrimary, fontSize = 12.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    onCrumpleToss()
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.terracotta),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ex2_escape_toss")
                            ) {
                                Text("Crumple & toss", maxLines = 1, color = colors.inkPrimary, fontSize = 12.5.sp)
                            }
                        }
                        if (pagerState.currentPage < 5) {
                            OutlinedButton(
                                onClick = { triggerFoldAndSave() },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ex2_save_draft_button")
                            ) {
                                Text("Save draft for when calmer", color = colors.inkSecondary, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SlipItem(text: String, onRemove: () -> Unit) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = colors.cardstockPrimary,
        border = BorderStroke(0.8.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("• $text", style = typo.bodyUi.copy(fontSize = 13.sp), color = colors.inkPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(Icons.Rounded.Close, contentDescription = "Remove slip", tint = colors.inkMuted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ClassicRow(label: String, value: String) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label.uppercase(), style = typo.stampMono.copy(fontSize = 9.sp), color = colors.inkMuted)
        Text(value.ifBlank { "—" }, style = typo.bodyWarm.copy(fontSize = 14.5.sp), color = colors.inkPrimary)
        HorizontalDivider(color = colors.hairline.copy(alpha = 0.6f), modifier = Modifier.padding(top = 6.dp))
    }
}
