package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaperfoldSettings
import com.example.data.ThoughtCheckEntity
import com.example.ui.cards.BrassPullTabSleeve
import com.example.ui.cards.DogEarExampleFlap
import com.example.ui.cards.GatefoldCard
import com.example.ui.components.TiltState
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.TornSlipShape
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.TiltOffset
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Exercise1GatefoldScreen(
    settings: PaperfoldSettings,
    tilt: TiltState,
    onBack: () -> Unit,
    onSave: (ThoughtCheckEntity, Boolean) -> Unit,
    onTakeBreather: () -> Unit = {},
    onCrumpleToss: () -> Unit = {}
) {
    BackHandler { onBack() }

    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val studioTilt = if (reducedMotion) TiltOffset() else TiltOffset(tilt.x, tilt.y)

    var isOpen by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }
    var flutterNoteActive by remember { mutableStateOf(false) }
    val flutterProgress = remember { Animatable(0f) }

    var situation by remember { mutableStateOf("") }
    var automaticThought by remember { mutableStateOf("") }
    var assumingChoice by remember { mutableStateOf("Maybe") }
    var assumptionNote by remember { mutableStateOf("") }
    var trueChoice by remember { mutableStateOf("Unsure") }
    var trueNote by remember { mutableStateOf("") }
    var pullTabRevealed by remember { mutableStateOf(false) }
    var alternativeThought by remember { mutableStateOf("") }
    var showExample by remember { mutableStateOf(false) }

    val choiceOptions = listOf("Yes", "Maybe", "Unsure", "No")

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.sageLeafDeep,
        unfocusedBorderColor = colors.hairline,
        focusedTextColor = colors.inkPrimary,
        unfocusedTextColor = colors.inkPrimary,
        focusedContainerColor = colors.cardstockPrimary.copy(alpha = 0.86f),
        unfocusedContainerColor = colors.cardstockPrimary.copy(alpha = 0.72f),
        cursorColor = colors.sageLeafDeep
    )

    fun buildEntity() = ThoughtCheckEntity(
        createdAt = System.currentTimeMillis(),
        situation = situation.trim().ifBlank { "Moment of pause" },
        automaticThought = automaticThought.trim(),
        assumingWithoutEvidence = assumingChoice,
        assumptionNote = assumptionNote.trim().ifBlank { null },
        necessarilyTrue = trueChoice,
        necessarilyTrueNote = trueNote.trim().ifBlank { null },
        alternativeThought = alternativeThought.trim()
    )

    fun triggerSaveAndClose() {
        if (isClosing || flutterNoteActive) return
        isClosing = true
        scope.launch {
            delay(if (reducedMotion) 280L else 540L)
            onSave(buildEntity(), false)
        }
    }

    fun triggerGoDeeperHandoff() {
        if (isClosing || flutterNoteActive) return
        PaperHaptics.claspClick(view, settings.hapticsEnabled)
        flutterNoteActive = true
        scope.launch {
            if (!reducedMotion) {
                flutterProgress.animateTo(1f, tween(340, easing = PaperMotionSpecs.EnvelopeSlideEase))
            }
            onSave(buildEntity(), true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ex1_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Desk", tint = colors.inkPrimary)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RubberInkStamp(text = "Card 03 · Gatefold", inkColor = colors.sageLeafDeep, rotationDegrees = 0f)
                    Spacer(Modifier.height(2.dp))
                    Text("Pause & Check", style = typo.cardCover, color = colors.inkPrimary)
                }
                Spacer(modifier = Modifier.size(48.dp))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Handcrafted Gatefold Greeting Card Wrapper
            GatefoldCard(
                isOpen = isOpen,
                isClosing = isClosing,
                onOpenRequested = { isOpen = true },
                tilt = studioTilt,
                hapticsEnabled = settings.hapticsEnabled,
                modifier = Modifier.widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 18.dp, top = 16.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Dog-Ear "Example" Fold-Out Corner Flap
                    DogEarExampleFlap(
                        expanded = showExample,
                        onToggle = { showExample = !showExample },
                        hapticsEnabled = settings.hapticsEnabled
                    ) {
                        ExampleLine("Situation:", "Partner hasn't replied to a message.")
                        ExampleLine("Automatic thought:", "“They don't care about me.”")
                        ExampleLine("Alternative:", "“They might be busy. I don't have enough information yet.”")
                    }

                    // Prompt 1
                    PromptTitle("Prompt 1", "What exactly happened?")
                    OutlinedTextField(
                        value = situation,
                        onValueChange = { situation = it },
                        placeholder = { Text("Just the facts, without guessing…", color = colors.inkMuted) },
                        minLines = 2,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("ex1_situation_input")
                    )

                    // Prompt 2
                    PromptTitle("Prompt 2", "What am I thinking right now?")
                    OutlinedTextField(
                        value = automaticThought,
                        onValueChange = { automaticThought = it },
                        placeholder = { Text("The first automatic thought that arrived…", color = colors.inkMuted) },
                        minLines = 2,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("ex1_thought_input")
                    )

                    // Prompt 3 — Tactile RubberInkStamp Choices
                    PromptTitle("Prompt 3", "Am I assuming something without evidence?")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        choiceOptions.forEachIndexed { idx, opt ->
                            val selected = assumingChoice == opt
                            RubberInkStamp(
                                text = opt,
                                inkColor = if (selected) colors.waxBotanicalSage else colors.inkMuted,
                                rotationDegrees = listOf(-1.8f, 1.2f, -0.8f, 1.6f)[idx % 4],
                                pressed = selected,
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    assumingChoice = opt
                                },
                                modifier = Modifier
                                    .background(
                                        if (selected) colors.sageLeaf.copy(alpha = 0.25f) else Color.Transparent,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .testTag("ex1_assume_$opt")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assumptionNote,
                        onValueChange = { assumptionNote = it },
                        placeholder = { Text("Optional note on what I might be filling in…", color = colors.inkMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Prompt 4 — Tactile RubberInkStamp Choices
                    PromptTitle("Prompt 4", "Is this thought necessarily true?")
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        choiceOptions.forEachIndexed { idx, opt ->
                            val selected = trueChoice == opt
                            RubberInkStamp(
                                text = opt,
                                inkColor = if (selected) colors.waxBotanicalSage else colors.inkMuted,
                                rotationDegrees = listOf(1.2f, -1.5f, 0.9f, -1.1f)[idx % 4],
                                pressed = selected,
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    trueChoice = opt
                                },
                                modifier = Modifier
                                    .background(
                                        if (selected) colors.sageLeaf.copy(alpha = 0.25f) else Color.Transparent,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .testTag("ex1_true_$opt")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = trueNote,
                        onValueChange = { trueNote = it },
                        placeholder = { Text("Optional note…", color = colors.inkMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(4.dp))

                    // Signature Brass Pull-Tab Reveal for Alternative Thought
                    BrassPullTabSleeve(
                        isRevealed = pullTabRevealed,
                        onRevealed = { pullTabRevealed = true },
                        tilt = studioTilt,
                        hapticsEnabled = settings.hapticsEnabled
                    ) {
                        OutlinedTextField(
                            value = alternativeThought,
                            onValueChange = { alternativeThought = it },
                            label = { Text("A realistic alternative thought") },
                            placeholder = {
                                Text("e.g., They might be busy. I don't have enough information yet.", color = colors.inkMuted)
                            },
                            minLines = 3,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ex1_alt_input")
                        )
                    }
                }
            }

            // Save & Go Deeper Actions (only once unfolded)
            if (isOpen && !isClosing) {
                Spacer(modifier = Modifier.height(16.dp))
                val hasText = situation.isNotBlank() || automaticThought.isNotBlank() || alternativeThought.isNotBlank()
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { triggerSaveAndClose() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.waxBotanicalSage,
                            contentColor = Color(0xFFFAF6F0)
                        ),
                        modifier = Modifier.testTag("ex1_save_button").fillMaxWidth().height(52.dp)
                    ) {
                        Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (hasText) "Tuck Away / Save" else "Save draft / skip for now",
                            style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }

                    OutlinedButton(
                        onClick = { triggerGoDeeperHandoff() },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.dustySlateDeep),
                        modifier = Modifier.testTag("ex1_go_deeper_button").fillMaxWidth().height(50.dp)
                    ) {
                        Text(
                            "Go Deeper (Thought Record)",
                            style = typo.bodyUi.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.inkPrimary
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(18.dp))
                    }

                    // Friendly escape hatch so overthinking stops immediately
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.cardstockSecondary.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, colors.hairline),
                        modifier = Modifier.fillMaxWidth()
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
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("ex1_escape_breathe")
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
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("ex1_escape_toss")
                                ) {
                                    Text("Crumple & toss", maxLines = 1, color = colors.inkPrimary, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }

        // Fluttering paper note gliding forward during handoff to Exercise 2
        if (flutterNoteActive && !reducedMotion) {
            Surface(
                shape = TornSlipShape(seed = 5),
                color = colors.cardstockPrimary,
                border = BorderStroke(1.dp, colors.dustySlate),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 40.dp)
                    .graphicsLayer {
                        translationX = flutterProgress.value * 160f
                        translationY = flutterProgress.value * -80f
                        rotationZ = flutterProgress.value * 12f
                        scaleX = 1f - flutterProgress.value * 0.25f
                        scaleY = 1f - flutterProgress.value * 0.25f
                    }
                    .alpha(1f - flutterProgress.value * 0.7f)
            ) {
                Text(
                    text = "Carrying your thought forward…",
                    style = typo.handwrittenAccent,
                    color = colors.inkPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun PromptTitle(tag: String, question: String) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        RubberInkStamp(text = tag, inkColor = colors.sageLeafDeep, rotationDegrees = 0f)
        Text(question, style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
    }
}

@Composable
private fun ExampleLine(label: String, value: String) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Text(
        text = "$label $value",
        style = typo.bodyUi.copy(fontSize = 13.5.sp, fontStyle = FontStyle.Italic),
        color = colors.inkSecondary
    )
}
