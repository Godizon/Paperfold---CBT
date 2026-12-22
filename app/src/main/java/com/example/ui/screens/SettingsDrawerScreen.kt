package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityTicketEntity
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldSettings
import com.example.data.ThemeMode
import com.example.data.cycle.CycleCalculator
import com.example.data.cycle.CycleDateUtils
import com.example.data.cycle.CycleState
import com.example.data.music.MusicEngine
import com.example.ui.cards.IvoryBrassToggleSlider
import com.example.ui.craft.BrassBrad
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.cycle.SeasonalAdaptationHelper
import com.example.ui.motion.LocalReducedMotion
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsDrawerScreen(
    settings: PaperfoldSettings,
    calmPhrases: List<KeepsakeNoteEntity>,
    tickets: List<ActivityTicketEntity>,
    onSetTheme: (ThemeMode) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit = {},
    onSetGentleMotion: (Boolean) -> Unit,
    onSetShowPms: (Boolean) -> Unit = {},
    onSetBreathCadence: (Int, Int, Int) -> Unit,
    onSetUmmaasMode: (Boolean) -> Unit = {},
    onSetUmmaasUserName: (String) -> Unit = {},
    cycleState: CycleState = CycleState(),
    onSetCycleMode: (Boolean) -> Unit = {},
    onSetLastPeriodStartEpochDay: (Long) -> Unit = {},
    onSetTypicalCycleLength: (Int) -> Unit = {},
    onSetTypicalPeriodLength: (Int) -> Unit = {},
    onSetIrregularCycleMode: (Boolean) -> Unit = {},
    onSetAutoAdaptDesk: (Boolean) -> Unit = {},
    onSetSubtleSeasonalTint: (Boolean) -> Unit = {},
    onSetGentleUpcomingReminder: (Boolean) -> Unit = {},
    onOpenAlmanac: () -> Unit = {},
    onAddCalmPhrase: (String, String) -> Unit,
    onDeleteCalmPhrase: (Long) -> Unit,
    onAddCustomTicket: (String, Int?, String, String) -> Unit,
    onDeleteCustomTicket: (Long) -> Unit,
    onSetPin: (String?) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onToast: (String) -> Unit,
    onReplayStartupCard: () -> Unit = {},
    onReplayGuidedTour: () -> Unit = {},
    onSetMusicEnabled: (Boolean) -> Unit = {},
    onSetAutoPlayAmbienceWithBreather: (Boolean) -> Unit = {},
    musicEngine: MusicEngine? = null,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val context = LocalContext.current
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current
    val scope = rememberCoroutineScope()

    var showPhraseDialog by remember { mutableStateOf(false) }
    var showTicketDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showPeriodDatePicker by remember { mutableStateOf(false) }
    var reminderPermissionDeniedNote by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderPermissionDeniedNote = false
            onSetGentleUpcomingReminder(true)
        } else {
            reminderPermissionDeniedNote = true
            onSetGentleUpcomingReminder(false)
        }
    }

    // Real offline SAF Backup / Restore launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess { onToast("Offline .keepsake backup saved") }
                    .onFailure { onToast("Could not save backup file") }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
            }.onSuccess { raw ->
                if (raw.isNotBlank()) onImportBackupJson(raw)
            }.onFailure { onToast("Could not open backup file") }
        }
    }

    val localMusicPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty() && musicEngine != null) {
            scope.launch {
                val added = musicEngine.localController.addPickedAudioUris(uris)
                if (added.isNotEmpty()) {
                    onToast("Added ${added.size} local track${if (added.size == 1) "" else "s"}")
                }
            }
        }
    }

    // Open warm wooden stationery drawer backdrop
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.deskBackdrop,
                        colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.25f else 0.36f),
                        colors.deskBackdrop
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag("settings_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 620.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RubberInkStamp(text = "Desk Drawer", inkColor = colors.antiqueBrass, rotationDegrees = -1f)
                    Text("Preferences", style = typo.displayTitle, color = colors.inkPrimary)
                    Text(
                        "Your journal, mood logs & cycle stay 100% offline. Internet is used only for optional Spotify song search.",
                        style = typo.bodyUi.copy(fontSize = 13.5.sp),
                        color = colors.inkSecondary
                    )
                }
            }

            // Compartment 1: Appearance
            item {
                DrawerKraftCompartment(label = "Appearance") {
                    Text("Desk Lighting", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        LightingChoiceSlip(
                            label = "Daylight",
                            selected = settings.themeMode == ThemeMode.DAYLIGHT,
                            accent = colors.antiqueBrass,
                            onClick = {
                                PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                                sound.playPageTurn()
                                onSetTheme(ThemeMode.DAYLIGHT)
                            },
                            modifier = Modifier.weight(1f).testTag("theme_daylight")
                        )
                        LightingChoiceSlip(
                            label = "Lamplight",
                            selected = settings.themeMode == ThemeMode.LAMPLIGHT,
                            accent = colors.dustySlateDeep,
                            onClick = {
                                PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                                sound.playPageTurn()
                                onSetTheme(ThemeMode.LAMPLIGHT)
                            },
                            modifier = Modifier.weight(1f).testTag("theme_lamplight")
                        )
                        LightingChoiceSlip(
                            label = "System",
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            accent = colors.sageLeafDeep,
                            onClick = {
                                PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                                sound.playPageTurn()
                                onSetTheme(ThemeMode.SYSTEM)
                            },
                            modifier = Modifier.weight(1f).testTag("theme_system")
                        )
                    }
                }
            }

            // Compartment 2: Tactile Craft
            item {
                DrawerKraftCompartment(label = "Tactile Craft") {
                    SettingToggleRow(
                        title = "Tactile haptics",
                        subtitle = "Soft clicks on seals, beads & breath cues",
                        checked = settings.hapticsEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                            sound.playGentleButton()
                            onSetHaptics(enabled)
                        },
                        testTag = "toggle_haptics"
                    )
                    SettingToggleRow(
                        title = "Sound effects",
                        subtitle = "Soft paper folds, wax cracks, brass clasps & breath chimes",
                        checked = settings.soundEffectsEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                            sound.playGentleButton()
                            onSetSoundEffects(enabled)
                        },
                        testTag = "toggle_sound_effects"
                    )
                    SettingToggleRow(
                        title = "Gentle motion",
                        subtitle = "Replace 3D folds, shreds & petal loops with calm fades",
                        checked = settings.gentleMotion,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            PaperHaptics.paperSelect(view, settings.hapticsEnabled)
                            sound.playGentleButton()
                            onSetGentleMotion(enabled)
                        },
                        testTag = "toggle_gentle_motion"
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            PaperHaptics.paperLift(view, settings.hapticsEnabled)
                            sound.playPageTurn()
                            onReplayStartupCard()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_replay_card_button")
                    ) {
                        Text(
                            text = "Replay dedication card",
                            style = typo.bodyUi.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkPrimary
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            PaperHaptics.paperLift(view, settings.hapticsEnabled)
                            sound.playPageTurn()
                            onReplayGuidedTour()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.sageLeafDeep.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_replay_guide_button")
                    ) {
                        Text(
                            text = "Replay guided tour",
                            style = typo.bodyUi.copy(fontWeight = FontWeight.Medium),
                            color = colors.inkPrimary
                        )
                    }
                }
            }

            // Compartment 2b: Cycle Rhythm (Optional offline seasonal desk)
            item {
                val reducedMotion = LocalReducedMotion.current
                DrawerKraftCompartment(label = "Cycle Rhythm") {
                    SettingToggleRow(
                        title = "Cycle-aware desk",
                        subtitle = "OFF keeps the exact classic desk.",
                        checked = settings.cycleModeEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = onSetCycleMode,
                        testTag = "toggle_cycle_mode"
                    )

                    AnimatedVisibility(
                        visible = settings.cycleModeEnabled,
                        enter = if (reducedMotion) {
                            fadeIn(animationSpec = androidx.compose.animation.core.tween(120))
                        } else {
                            expandVertically(
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.72f,
                                    stiffness = 170f
                                )
                            ) + fadeIn(animationSpec = androidx.compose.animation.core.tween(220))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(120))
                        } else {
                            shrinkVertically() + fadeOut(animationSpec = androidx.compose.animation.core.tween(180))
                        }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.cardstockSecondary.copy(alpha = if (colors.isDark) 0.36f else 0.52f),
                            border = BorderStroke(0.9.dp, colors.antiqueBrass.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("cycle_rhythm_slip")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Tappable cream date slip for Last period started
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.cardstockPrimary,
                                    border = BorderStroke(0.9.dp, colors.hairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                                            showPeriodDatePicker = true
                                        }
                                        .testTag("cycle_last_period_button")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarToday,
                                                contentDescription = "Choose last period start date",
                                                tint = colors.antiqueBrass,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = "Last period started",
                                                    style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                                                    color = colors.inkPrimary
                                                )
                                                Text(
                                                    text = CycleDateUtils.formatEpochDay(settings.lastPeriodStartEpochDay),
                                                    style = typo.stampMono.copy(fontSize = 11.5.sp),
                                                    color = colors.antiqueBrass
                                                )
                                            }
                                        }
                                        RubberInkStamp(
                                            text = "Edit",
                                            inkColor = colors.antiqueBrass,
                                            rotationDegrees = -1.2f
                                        )
                                    }
                                }

                                CadenceRow(
                                    label = "Typical cycle length",
                                    value = settings.typicalCycleLength,
                                    minVal = CycleCalculator.MIN_CYCLE_LENGTH,
                                    maxVal = CycleCalculator.MAX_CYCLE_LENGTH,
                                    unit = "d",
                                    hapticsEnabled = settings.hapticsEnabled,
                                    testTagPrefix = "cycle_length",
                                    onChange = onSetTypicalCycleLength
                                )
                                CadenceRow(
                                    label = "Typical period length",
                                    value = settings.typicalPeriodLength,
                                    minVal = CycleCalculator.MIN_PERIOD_LENGTH,
                                    maxVal = CycleCalculator.MAX_PERIOD_LENGTH,
                                    unit = "d",
                                    hapticsEnabled = settings.hapticsEnabled,
                                    testTagPrefix = "period_length",
                                    onChange = onSetTypicalPeriodLength
                                )

                                if (cycleState.isEnabled && cycleState.cycleDay != null) {
                                    Text(
                                        text = if (settings.irregularCycleMode) {
                                            "Today: Day ${cycleState.cycleDay} · Manual season active"
                                        } else {
                                            "Today: Day ${cycleState.cycleDay} · ${cycleState.season.displayName} (avg ${cycleState.avgCycleLength}d / ${cycleState.avgPeriodLength}d)"
                                        },
                                        style = typo.bodyUi.copy(fontSize = 11.5.sp, fontStyle = FontStyle.Italic),
                                        color = colors.inkMuted
                                    )
                                }

                                SettingToggleRow(
                                    title = "Irregular cycle mode",
                                    subtitle = "Hide predictions; pick your season manually",
                                    checked = settings.irregularCycleMode,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onCheckedChange = onSetIrregularCycleMode,
                                    testTag = "toggle_cycle_irregular"
                                )
                                SettingToggleRow(
                                    title = "Auto-adapt Desk, Tickets & Breath",
                                    subtitle = "Prioritize gentler cards & exhale on harder days",
                                    checked = settings.autoAdaptDeskAndCards,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onCheckedChange = onSetAutoAdaptDesk,
                                    testTag = "toggle_cycle_auto_adapt"
                                )
                                SettingToggleRow(
                                    title = "Subtle seasonal desk tint",
                                    subtitle = "Shift paper washes & pressed botanicals",
                                    checked = settings.subtleSeasonalTint,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onCheckedChange = onSetSubtleSeasonalTint,
                                    testTag = "toggle_cycle_seasonal_tint"
                                )
                                SettingToggleRow(
                                    title = "Gentle upcoming reminder",
                                    subtitle = "Local offline nudge before softer days",
                                    checked = settings.gentleUpcomingReminder,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onCheckedChange = { enable ->
                                        if (!enable) {
                                            reminderPermissionDeniedNote = false
                                            onSetGentleUpcomingReminder(false)
                                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            reminderPermissionDeniedNote = false
                                            onSetGentleUpcomingReminder(true)
                                        }
                                    },
                                    testTag = "toggle_cycle_reminder"
                                )
                                AnimatedVisibility(visible = reminderPermissionDeniedNote) {
                                    Text(
                                        text = "Notifications are off in system settings — you can allow them anytime to get a gentle nudge.",
                                        style = typo.bodyUi.copy(
                                            fontSize = 11.5.sp,
                                            fontStyle = FontStyle.Italic,
                                            lineHeight = 16.sp
                                        ),
                                        color = colors.inkSecondary,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .testTag("reminder_permission_denied_note")
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        PaperHaptics.softTick(view, settings.hapticsEnabled)
                                        onOpenAlmanac()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("settings_open_almanac_button")
                                ) {
                                    Text(
                                        text = "Open Botanical Almanac",
                                        style = typo.bodyUi.copy(fontWeight = FontWeight.Medium),
                                        color = colors.inkPrimary
                                    )
                                }

                                Text(
                                    text = "A quiet comfort & mood rhythm guide — not a medical or contraception tracker. 100% offline.",
                                    style = typo.bodyUi.copy(
                                        fontSize = 11.5.sp,
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = 16.sp
                                    ),
                                    color = colors.inkMuted
                                )
                            }
                        }
                    }
                }
            }

            // Compartment 3: Comfort & Personalization
            item {
                val focusManager = LocalFocusManager.current
                val nameFocusRequester = remember { FocusRequester() }
                var ummaasDraft by remember(settings.ummaasUserName) { mutableStateOf(settings.ummaasUserName) }
                var requestNameFocus by remember { mutableStateOf(false) }

                LaunchedEffect(settings.ummaasModeEnabled, requestNameFocus) {
                    if (settings.ummaasModeEnabled && requestNameFocus) {
                        delay(180L)
                        runCatching { nameFocusRequester.requestFocus() }
                        requestNameFocus = false
                    }
                }

                fun commitUmmaasName() {
                    val cleaned = ummaasDraft.trim()
                    ummaasDraft = cleaned
                    onSetUmmaasUserName(cleaned)
                    focusManager.clearFocus()
                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                    if (cleaned.isNotEmpty()) {
                        onToast("Greeting saved")
                    } else {
                        onToast("Add a name to turn on")
                    }
                }

                DrawerKraftCompartment(label = "Comfort & Personalization") {
                    SettingToggleRow(
                        title = "Ummaas",
                        subtitle = "Swap the greeting for something softer.",
                        checked = settings.ummaasModeEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            onSetUmmaasMode(enabled)
                            if (enabled && settings.ummaasUserName.isBlank() && ummaasDraft.isBlank()) {
                                requestNameFocus = true
                            } else if (!enabled) {
                                focusManager.clearFocus()
                            }
                        },
                        testTag = "toggle_ummaas_mode"
                    )

                    val reducedMotion = LocalReducedMotion.current
                    AnimatedVisibility(
                        visible = settings.ummaasModeEnabled,
                        enter = if (reducedMotion) {
                            fadeIn(animationSpec = androidx.compose.animation.core.tween(120))
                        } else {
                            expandVertically(
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.72f,
                                    stiffness = 170f
                                )
                            ) + fadeIn(animationSpec = androidx.compose.animation.core.tween(220))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(120))
                        } else {
                            shrinkVertically() + fadeOut(animationSpec = androidx.compose.animation.core.tween(180))
                        }
                    ) {
                        val previewName = ummaasDraft.trim()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.dustyRose.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                            border = BorderStroke(0.9.dp, colors.dustyRose.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp)
                                .testTag("ummaas_name_slip")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "What should I call you?",
                                    style = typo.bodyWarm.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                                    color = colors.inkPrimary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Column {
                                            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                                                if (ummaasDraft.isEmpty()) {
                                                    Text(
                                                        text = "Your name or nickname",
                                                        style = typo.bodyUi.copy(fontSize = 14.sp),
                                                        color = colors.inkMuted
                                                    )
                                                }
                                                BasicTextField(
                                                    value = ummaasDraft,
                                                    onValueChange = { ummaasDraft = it.take(40) },
                                                    singleLine = true,
                                                    textStyle = typo.bodyUi.copy(
                                                        fontSize = 14.5.sp,
                                                        color = colors.inkPrimary
                                                    ),
                                                    cursorBrush = SolidColor(colors.waxOxbloodRose),
                                                    keyboardOptions = KeyboardOptions(
                                                        capitalization = KeyboardCapitalization.Words,
                                                        imeAction = ImeAction.Done
                                                    ),
                                                    keyboardActions = KeyboardActions(
                                                        onDone = { commitUmmaasName() }
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .focusRequester(nameFocusRequester)
                                                        .testTag("ummaas_name_input")
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(1.dp)
                                                    .background(colors.dustyRoseDeep.copy(alpha = 0.45f))
                                            )
                                        }
                                    }
                                    RubberInkStamp(
                                        text = "Save",
                                        inkColor = colors.waxOxbloodRose,
                                        rotationDegrees = -1.5f,
                                        onClick = { commitUmmaasName() },
                                        modifier = Modifier.testTag("ummaas_name_save_button")
                                    )
                                }
                                if (previewName.isNotEmpty()) {
                                    Text(
                                        text = "Preview: \"$UMMAAS_GREETING_PREFIX $previewName\"",
                                        style = typo.bodyUi.copy(fontSize = 12.sp, fontStyle = FontStyle.Italic),
                                        color = colors.inkMuted,
                                        modifier = Modifier.testTag("ummaas_name_preview")
                                    )
                                } else {
                                    Text(
                                        text = "Add a name to turn on",
                                        style = typo.bodyUi.copy(fontSize = 12.sp),
                                        color = colors.dustyRoseDeep
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text("Breathing Rhythm (Card 01)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                    CadenceRow("Inhale", settings.breathInhaleSec, hapticsEnabled = settings.hapticsEnabled) { next ->
                        onSetBreathCadence(next, settings.breathHoldSec, settings.breathExhaleSec)
                    }
                    CadenceRow("Soft pause", settings.breathHoldSec, minVal = 0, hapticsEnabled = settings.hapticsEnabled) { next ->
                        onSetBreathCadence(settings.breathInhaleSec, next, settings.breathExhaleSec)
                    }
                    CadenceRow("Exhale", settings.breathExhaleSec, minVal = 4, maxVal = 9, hapticsEnabled = settings.hapticsEnabled) { next ->
                        onSetBreathCadence(settings.breathInhaleSec, settings.breathHoldSec, next)
                    }

                    Spacer(Modifier.height(4.dp))

                    // Manage Calm Phrases
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Calm Phrases (Card 01)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                        IconButton(onClick = { showPhraseDialog = true }, modifier = Modifier.testTag("add_calm_phrase_button")) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add calm phrase", tint = colors.dustyRoseDeep)
                        }
                    }
                    calmPhrases.forEach { phrase ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "“${phrase.body}”",
                                style = typo.bodyUi.copy(fontSize = 13.sp),
                                color = colors.inkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            if (calmPhrases.size > 1) {
                                IconButton(onClick = { onDeleteCalmPhrase(phrase.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove phrase", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    // Manage Custom Tickets
                    val customTickets = tickets.filter { it.isCustom }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Custom Tickets (Card 02)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                        IconButton(onClick = { showTicketDialog = true }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add custom ticket", tint = colors.terracottaDeep)
                        }
                    }
                    if (customTickets.isEmpty()) {
                        Text(
                            text = "Add cozy personal favorites like “Make masala chai” or “Sit on the balcony”.",
                            style = typo.bodyUi.copy(fontSize = 12.5.sp),
                            color = colors.inkMuted
                        )
                    } else {
                        customTickets.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.title, style = typo.bodyUi.copy(fontSize = 14.sp), color = colors.inkPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteCustomTicket(t.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ticket", tint = colors.inkMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Compartment 3b: Music Room
            item {
                val reducedMotion = LocalReducedMotion.current
                val isSpotifyAvailable = musicEngine?.isSpotifyAvailable == true
                val isSpotifyAuthorized by (musicEngine?.isSpotifyAuthorized
                    ?: remember { kotlinx.coroutines.flow.MutableStateFlow(false) })
                    .collectAsStateWithLifecycle()
                val spotifyDisplayName by (musicEngine?.spotifyDisplayName
                    ?: remember { kotlinx.coroutines.flow.MutableStateFlow<String?>(null) })
                    .collectAsStateWithLifecycle()

                DrawerKraftCompartment(label = "Music Room") {
                    SettingToggleRow(
                        title = "Enable Music Room",
                        subtitle = "Show vintage turntable shortcut & floating ticket slip",
                        checked = settings.musicEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = onSetMusicEnabled,
                        testTag = "toggle_music_enabled"
                    )

                    AnimatedVisibility(
                        visible = settings.musicEnabled,
                        enter = if (reducedMotion) {
                            fadeIn(animationSpec = androidx.compose.animation.core.tween(120))
                        } else {
                            expandVertically(
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.72f,
                                    stiffness = 170f
                                )
                            ) + fadeIn(animationSpec = androidx.compose.animation.core.tween(220))
                        },
                        exit = if (reducedMotion) {
                            fadeOut(animationSpec = androidx.compose.animation.core.tween(120))
                        } else {
                            shrinkVertically() + fadeOut(animationSpec = androidx.compose.animation.core.tween(180))
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Spotify Connection cream slip
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.cardstockSecondary.copy(alpha = if (colors.isDark) 0.36f else 0.52f),
                                border = BorderStroke(0.9.dp, colors.antiqueBrass.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Album,
                                            contentDescription = null,
                                            tint = colors.antiqueBrass,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Spotify Connection",
                                                style = typo.bodyWarm.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                                                color = colors.inkPrimary
                                            )
                                            val statusText = when {
                                                !isSpotifyAvailable -> "Not configured in build"
                                                isSpotifyAuthorized && !spotifyDisplayName.isNullOrBlank() -> "Connected as $spotifyDisplayName"
                                                isSpotifyAuthorized -> "Connected"
                                                else -> "Not connected"
                                            }
                                            Text(
                                                text = statusText,
                                                style = typo.bodyUi.copy(fontSize = 12.sp),
                                                color = colors.inkSecondary,
                                                modifier = Modifier.testTag("spotify_connection_status")
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                            val engine = musicEngine ?: return@OutlinedButton
                                            if (isSpotifyAuthorized) {
                                                engine.spotifyController.signOut()
                                                onToast("Spotify disconnected")
                                            } else {
                                                val activity = context.findDrawerActivity()
                                                if (activity == null) {
                                                    onToast("Open from app window to connect Spotify")
                                                    return@OutlinedButton
                                                }
                                                scope.launch {
                                                    val launched = engine.spotifyController.launchPkceLogin(activity)
                                                    if (!launched) {
                                                        val err = engine.spotifyController.state.value.errorMessage
                                                            ?: "Spotify isn't configured in this build"
                                                        onToast(err)
                                                    }
                                                }
                                            }
                                        },
                                        enabled = isSpotifyAvailable || isSpotifyAuthorized,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.7f)),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("spotify_connection_button")
                                    ) {
                                        Text(
                                            text = if (isSpotifyAuthorized) "Disconnect" else "Connect",
                                            color = colors.inkPrimary
                                        )
                                    }
                                }
                            }

                            SettingToggleRow(
                                title = "Soft ambience while breathing",
                                subtitle = "Gently fade in rain during Card 01 breathing",
                                checked = settings.autoPlayAmbienceWithBreather,
                                hapticsEnabled = settings.hapticsEnabled,
                                onCheckedChange = onSetAutoPlayAmbienceWithBreather,
                                testTag = "toggle_breather_ambience"
                            )

                            OutlinedButton(
                                onClick = {
                                    PaperHaptics.softTick(view, settings.hapticsEnabled)
                                    localMusicPickerLauncher.launch(arrayOf("audio/*"))
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, colors.hairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_pick_local_music_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = colors.inkPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Pick local music files", color = colors.inkPrimary)
                            }
                        }
                    }
                }
            }

            // Compartment 4: Privacy
            item {
                DrawerKraftCompartment(label = "Privacy") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = colors.antiqueBrass)
                            Column {
                                Text("Private PIN Lock", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                                Text(
                                    text = if (settings.isPinEnabled) "4-digit envelope clasp active" else "Optional lock on app open",
                                    style = typo.bodyUi.copy(fontSize = 12.5.sp),
                                    color = colors.inkSecondary
                                )
                            }
                        }
                        if (settings.isPinEnabled) {
                            OutlinedButton(
                                onClick = {
                                    PaperHaptics.claspClick(view, settings.hapticsEnabled)
                                    onSetPin(null)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.hairline),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Turn off", color = colors.inkPrimary) }
                        } else {
                            OutlinedButton(
                                onClick = { showPinDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, colors.antiqueBrass),
                                modifier = Modifier.height(48.dp)
                            ) { Text("Set PIN", color = colors.inkPrimary) }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    Text("Offline Keepsake Backup (SAF)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
                    Text(
                        "Save or restore a single local .keepsake file directly on your phone storage — zero cloud involved.",
                        style = typo.bodyUi.copy(fontSize = 12.5.sp),
                        color = colors.inkSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("paperfold_backup.keepsake.json") },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Upload, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export", maxLines = 1, color = colors.inkPrimary)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.hairline),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, tint = colors.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore", maxLines = 1, color = colors.inkPrimary)
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showPhraseDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPhraseDialog = false },
            containerColor = colors.cardstockPrimary,
            title = { Text("New Calm Phrase", style = typo.cardCover, color = colors.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Short label") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.dustyRoseDeep, focusedTextColor = colors.inkPrimary, unfocusedTextColor = colors.inkPrimary)
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Sentence to show or copy") },
                        minLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.dustyRoseDeep, focusedTextColor = colors.inkPrimary, unfocusedTextColor = colors.inkPrimary)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (body.isNotBlank()) {
                            onAddCalmPhrase(title, body)
                            showPhraseDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.dustyRoseDeep, contentColor = Color(0xFFFAF6F0))
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showPhraseDialog = false }) { Text("Cancel", color = colors.inkSecondary) } }
        )
    }

    if (showTicketDialog) {
        var title by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("") }
        var selectedTags by remember { mutableStateOf(setOf("ANY")) }
        AlertDialog(
            onDismissRequest = { showTicketDialog = false },
            containerColor = colors.cardstockPrimary,
            title = { Text("New Activity Ticket", style = typo.cardCover, color = colors.inkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Activity") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.terracottaDeep, focusedTextColor = colors.inkPrimary, unfocusedTextColor = colors.inkPrimary)
                    )
                    OutlinedTextField(
                        value = mins,
                        onValueChange = { s -> mins = s.filter { it.isDigit() }.take(3) },
                        label = { Text("Optional timer (minutes)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.terracottaDeep, focusedTextColor = colors.inkPrimary, unfocusedTextColor = colors.inkPrimary)
                    )
                    Text(
                        text = "Best for (optional)",
                        style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 0.7.sp),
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
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = label,
                                    style = typo.bodyUi.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (picked) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (picked) colors.terracottaDeep else colors.inkSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddCustomTicket(
                                title,
                                mins.toIntOrNull()?.takeIf { it > 0 },
                                "terracotta",
                                SeasonalAdaptationHelper.formatTags(selectedTags)
                            )
                            showTicketDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.terracottaDeep, contentColor = Color(0xFFFAF6F0))
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showTicketDialog = false }) { Text("Cancel", color = colors.inkSecondary) } }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = colors.cardstockPrimary,
            title = { Text("Set 4-Digit PIN", style = typo.cardCover, color = colors.inkPrimary) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { s -> pin = s.filter { it.isDigit() }.take(4) },
                    label = { Text("Choose 4 digits") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.antiqueBrass, focusedTextColor = colors.inkPrimary, unfocusedTextColor = colors.inkPrimary)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin.length == 4) {
                            onSetPin(pin)
                            showPinDialog = false
                        }
                    },
                    enabled = pin.length == 4,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.antiqueBrass, contentColor = Color(0xFFFAF6F0))
                ) { Text("Enable Lock") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel", color = colors.inkSecondary) } }
        )
    }

    if (showPeriodDatePicker) {
        val todayEpochDay = remember { CycleDateUtils.todayEpochDay() }
        val todayUtcMillis = remember(todayEpochDay) { CycleDateUtils.epochDayToUtcPickerMillis(todayEpochDay) }
        val initialUtcMillis = remember(settings.lastPeriodStartEpochDay, todayEpochDay) {
            if (settings.lastPeriodStartEpochDay in 1L..todayEpochDay) {
                CycleDateUtils.epochDayToUtcPickerMillis(settings.lastPeriodStartEpochDay)
            } else {
                todayUtcMillis
            }
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtcMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    CycleDateUtils.utcPickerMillisToEpochDay(utcTimeMillis) <= todayEpochDay
            }
        )
        DatePickerDialog(
            onDismissRequest = { showPeriodDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = colors.cardstockPrimary),
            confirmButton = {
                TextButton(
                    onClick = {
                        val pickedMillis = datePickerState.selectedDateMillis
                        if (pickedMillis != null) {
                            val chosenDay = CycleDateUtils.utcPickerMillisToEpochDay(pickedMillis)
                                .coerceAtMost(todayEpochDay)
                            onSetLastPeriodStartEpochDay(chosenDay)
                            PaperHaptics.softTick(view, settings.hapticsEnabled)
                        }
                        showPeriodDatePicker = false
                    },
                    modifier = Modifier.testTag("cycle_date_confirm_button")
                ) {
                    Text("Save", color = colors.antiqueBrass, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPeriodDatePicker = false }) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = colors.cardstockPrimary,
                    titleContentColor = colors.inkPrimary,
                    headlineContentColor = colors.inkPrimary,
                    weekdayContentColor = colors.inkMuted,
                    subheadContentColor = colors.inkSecondary,
                    yearContentColor = colors.inkPrimary,
                    currentYearContentColor = colors.antiqueBrass,
                    selectedYearContentColor = Color(0xFFFAF6F0),
                    selectedYearContainerColor = colors.antiqueBrass,
                    dayContentColor = colors.inkPrimary,
                    selectedDayContentColor = Color(0xFFFAF6F0),
                    selectedDayContainerColor = colors.antiqueBrass,
                    todayContentColor = colors.antiqueBrass,
                    todayDateBorderColor = colors.antiqueBrass
                )
            )
        }
    }
}

/**
 * Shallow kraft wooden drawer compartment holding a cream index slip pinned by tiny brass brads.
 */
@Composable
private fun DrawerKraftCompartment(
    label: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 620.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.cardstockKraft.copy(alpha = if (colors.isDark) 0.40f else 0.46f))
            .border(1.dp, colors.hairline.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .paperElevationShadow(elevationDp = 3.dp, shape = RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(colors.cardstockPrimary)
                .paperFiberGrain(seed = 418 + label.hashCode())
                .border(0.8.dp, colors.hairline, RoundedCornerShape(12.dp))
        ) {
            BrassBrad(
                size = 9.dp,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            )
            BrassBrad(
                size = 9.dp,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = label.uppercase(),
                    style = typo.stampMono.copy(fontSize = 9.sp, letterSpacing = 1.3.sp),
                    color = colors.antiqueBrass,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                content()
            }
        }
    }
}

@Composable
private fun LightingChoiceSlip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = if (colors.isDark) 0.30f else 0.18f) else colors.cardstockSecondary.copy(alpha = 0.65f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.8.dp,
            color = if (selected) accent else colors.hairline
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = typo.stampMono.copy(
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                ),
                color = colors.inkPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    hapticsEnabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = typo.bodyWarm.copy(fontSize = 14.5.sp, fontWeight = FontWeight.Medium), color = colors.inkPrimary)
            Text(subtitle, style = typo.bodyUi.copy(fontSize = 12.sp), color = colors.inkSecondary)
        }
        IvoryBrassToggleSlider(
            checked = checked,
            onCheckedChange = onCheckedChange,
            hapticsEnabled = hapticsEnabled,
            testTag = testTag
        )
    }
}

@Composable
private fun CadenceRow(
    label: String,
    value: Int,
    minVal: Int = 3,
    maxVal: Int = 6,
    unit: String = "s",
    hapticsEnabled: Boolean = true,
    testTagPrefix: String? = null,
    onChange: (Int) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val unitLabel = if (unit == "d") "$value d" else "${value}$unit"
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = typo.bodyUi.copy(fontSize = 14.sp), color = colors.inkPrimary, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = {
                    if (value > minVal) {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onChange(value - 1)
                    }
                },
                enabled = value > minVal,
                modifier = if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_dec") else Modifier
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = colors.inkPrimary)
            }
            Text(
                text = unitLabel,
                style = typo.stampMono.copy(fontSize = 13.sp),
                color = colors.antiqueBrass,
                modifier = if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_value") else Modifier
            )
            IconButton(
                onClick = {
                    if (value < maxVal) {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onChange(value + 1)
                    }
                },
                enabled = value < maxVal,
                modifier = if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_inc") else Modifier
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = colors.inkPrimary)
            }
        }
    }
}

private tailrec fun Context.findDrawerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findDrawerActivity()
    else -> null
}
