package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActivityTicketEntity
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldSettings
import com.example.data.ThemeMode
import com.example.ui.cards.IvoryBrassToggleSlider
import com.example.ui.craft.BrassBrad
import com.example.ui.craft.RubberInkStamp
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.motion.PaperHaptics
import com.example.ui.theme.PaperStudio
import kotlinx.coroutines.launch

@Composable
fun SettingsDrawerScreen(
    settings: PaperfoldSettings,
    calmPhrases: List<KeepsakeNoteEntity>,
    tickets: List<ActivityTicketEntity>,
    onSetTheme: (ThemeMode) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit = {},
    onSetGentleMotion: (Boolean) -> Unit,
    onSetShowPms: (Boolean) -> Unit,
    onSetBreathCadence: (Int, Int, Int) -> Unit,
    onAddCalmPhrase: (String, String) -> Unit,
    onDeleteCalmPhrase: (Long) -> Unit,
    onAddCustomTicket: (String, Int?, String) -> Unit,
    onDeleteCustomTicket: (Long) -> Unit,
    onSetPin: (String?) -> Unit,
    onExportBackupJson: suspend () -> String,
    onImportBackupJson: (String) -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    var showPhraseDialog by remember { mutableStateOf(false) }
    var showTicketDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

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
            modifier = Modifier.fillMaxSize().imePadding(),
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
                        "Everything stays offline on this device. Zero accounts, zero internet permission.",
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
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onSetTheme(ThemeMode.DAYLIGHT)
                            },
                            modifier = Modifier.weight(1f).testTag("theme_daylight")
                        )
                        LightingChoiceSlip(
                            label = "Lamplight",
                            selected = settings.themeMode == ThemeMode.LAMPLIGHT,
                            accent = colors.dustySlateDeep,
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
                                onSetTheme(ThemeMode.LAMPLIGHT)
                            },
                            modifier = Modifier.weight(1f).testTag("theme_lamplight")
                        )
                        LightingChoiceSlip(
                            label = "System",
                            selected = settings.themeMode == ThemeMode.SYSTEM,
                            accent = colors.sageLeafDeep,
                            onClick = {
                                PaperHaptics.softTick(view, settings.hapticsEnabled)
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
                        onCheckedChange = onSetHaptics,
                        testTag = "toggle_haptics"
                    )
                    SettingToggleRow(
                        title = "Sound effects",
                        subtitle = "Soft paper folds, wax cracks, brass clasps & breath chimes",
                        checked = settings.soundEffectsEnabled,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = onSetSoundEffects,
                        testTag = "toggle_sound_effects"
                    )
                    SettingToggleRow(
                        title = "Gentle motion",
                        subtitle = "Replace 3D folds, shreds & petal loops with calm fades",
                        checked = settings.gentleMotion,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = onSetGentleMotion,
                        testTag = "toggle_gentle_motion"
                    )
                    SettingToggleRow(
                        title = "Show PMS context label",
                        subtitle = "Gently display supportive cycle context on Desk & Steps",
                        checked = settings.showPmsContext,
                        hapticsEnabled = settings.hapticsEnabled,
                        onCheckedChange = onSetShowPms,
                        testTag = "toggle_pms_context"
                    )
                }
            }

            // Compartment 3: Comfort & Personalization
            item {
                DrawerKraftCompartment(label = "Comfort & Personalization") {
                    Text("Breathing Rhythm (Card 04)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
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
                        Text("Calm Phrases (Card 04)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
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
                        Text("Custom Tickets (Card 03)", style = typo.bodyWarm.copy(fontWeight = FontWeight.SemiBold), color = colors.inkPrimary)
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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddCustomTicket(title, mins.toIntOrNull()?.takeIf { it > 0 }, "terracotta")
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
    hapticsEnabled: Boolean = true,
    onChange: (Int) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = typo.bodyUi.copy(fontSize = 14.sp), color = colors.inkPrimary)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = {
                    if (value > minVal) {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onChange(value - 1)
                    }
                },
                enabled = value > minVal
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", tint = colors.inkPrimary)
            }
            Text(
                "${value}s",
                style = typo.stampMono.copy(fontSize = 13.sp),
                color = colors.antiqueBrass
            )
            IconButton(
                onClick = {
                    if (value < maxVal) {
                        PaperHaptics.softTick(view, hapticsEnabled)
                        onChange(value + 1)
                    }
                },
                enabled = value < maxVal
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", tint = colors.inkPrimary)
            }
        }
    }
}
