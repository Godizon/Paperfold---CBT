package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeMode
import com.example.ui.AppDestination
import com.example.ui.DeskTab
import com.example.ui.PaperfoldViewModel
import com.example.ui.components.rememberDeviceTilt
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.ProvidePaperSound
import com.example.ui.motion.ProvideReducedMotion
import com.example.ui.screens.DeskScreen
import com.example.ui.screens.Exercise1GatefoldScreen
import com.example.ui.screens.Exercise2AccordionScreen
import com.example.ui.screens.Exercise3PocketDeckScreen
import com.example.ui.screens.Exercise4PopupSosScreen
import com.example.ui.screens.MemoryBoxScreen
import com.example.ui.screens.PinLockOverlay
import com.example.ui.screens.SecretPocketNotesScreen
import com.example.ui.screens.SettingsDrawerScreen
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.PaperStudioTheme
import com.example.ui.theme.PaperfoldTheme
import com.example.ui.theme.paperDeskBackdrop
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PaperfoldAppRoot()
        }
    }
}

@Composable
fun PaperfoldAppRoot(vm: PaperfoldViewModel = viewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.DAYLIGHT -> false
        ThemeMode.LAMPLIGHT -> true
        ThemeMode.SYSTEM -> systemDark
    }

    PaperStudioTheme(darkTheme = useDark) {
        PaperfoldTheme(darkTheme = useDark) {
            ProvideReducedMotion(appGentleMotion = settings.gentleMotion) {
                ProvidePaperSound(enabled = settings.soundEffectsEnabled) {
                val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()

                if (settings.isPinEnabled && !isUnlocked) {
                    PinLockOverlay(
                        onVerify = { pin ->
                            vm.prefs.verifyPin(pin, settings.pinHash)
                        },
                        hapticsEnabled = settings.hapticsEnabled,
                        onUnlockComplete = { vm.setUnlockedForSession() }
                    )
                    return@ProvidePaperSound
                }

                val selectedTab by vm.selectedTab.collectAsStateWithLifecycle()
                val destination by vm.destination.collectAsStateWithLifecycle()
                val recordSeed by vm.recordSeed.collectAsStateWithLifecycle()
                val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()

                val checks by vm.thoughtChecks.collectAsStateWithLifecycle()
                val records by vm.thoughtRecords.collectAsStateWithLifecycle()
                val tickets by vm.activityTickets.collectAsStateWithLifecycle()
                val completions by vm.activityCompletions.collectAsStateWithLifecycle()
                val sessions by vm.regulationSessions.collectAsStateWithLifecycle()
                val calmPhrases by vm.calmPhrases.collectAsStateWithLifecycle()
                val secretNotes by vm.secretNotes.collectAsStateWithLifecycle()

                val tilt by rememberDeviceTilt(enabled = !settings.gentleMotion)
                val colors = PaperStudio.colors

                LaunchedEffect(toastMessage) {
                    if (toastMessage != null) {
                        delay(2600L)
                        vm.clearToast()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .paperDeskBackdrop()
                        .paperFiberGrain()
                ) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            if (destination == AppDestination.Home) {
                                FolderIndexTabBar(
                                    selectedTab = selectedTab,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onSelectTab = vm::selectTab
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AnimatedContent(
                                targetState = destination,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "main_dest"
                            ) { dest ->
                                when (dest) {
                                    AppDestination.Home -> {
                                        AnimatedContent(
                                            targetState = selectedTab,
                                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                                            label = "home_tab"
                                        ) { tab ->
                                            when (tab) {
                                                DeskTab.DESK -> DeskScreen(
                                                    settings = settings,
                                                    tilt = tilt,
                                                    secretUnlockedCount = secretNotes.count { it.isUnlocked },
                                                    secretTotalCount = secretNotes.size,
                                                    totalMemoriesCount = checks.size + records.size + completions.size + sessions.size,
                                                    onOpenCard = vm::openDestination,
                                                    onOpenSecretNotes = { vm.openDestination(AppDestination.SecretPocketNotes) }
                                                )
                                                DeskTab.MEMORY_BOX -> MemoryBoxScreen(
                                                    checks = checks,
                                                    records = records,
                                                    completions = completions,
                                                    sessions = sessions,
                                                    onDeleteCheck = vm::deleteThoughtCheck,
                                                    onDeleteRecord = vm::deleteThoughtRecord,
                                                    onDeleteCompletion = vm::deleteActivityCompletion,
                                                    onDeleteSession = vm::deleteRegulationSession
                                                )
                                                DeskTab.SETTINGS -> SettingsDrawerScreen(
                                                    settings = settings,
                                                    calmPhrases = calmPhrases,
                                                    tickets = tickets,
                                                    onSetTheme = vm::setThemeMode,
                                                    onSetHaptics = vm::setHapticsEnabled,
                                                    onSetSoundEffects = vm::setSoundEffectsEnabled,
                                                    onSetGentleMotion = vm::setGentleMotion,
                                                    onSetShowPms = vm::setShowPmsContext,
                                                    onSetBreathCadence = vm::setBreathCadence,
                                                    onAddCalmPhrase = vm::addCalmPhrase,
                                                    onDeleteCalmPhrase = vm::deleteKeepsakeNote,
                                                    onAddCustomTicket = vm::addCustomTicket,
                                                    onDeleteCustomTicket = vm::deleteTicket,
                                                    onSetPin = vm::setPin,
                                                    onExportBackupJson = vm::buildBackupJson,
                                                    onImportBackupJson = vm::importBackupJson,
                                                    onToast = vm::showToast
                                                )
                                            }
                                        }
                                    }

                                    AppDestination.Exercise1Gatefold -> Exercise1GatefoldScreen(
                                        settings = settings,
                                        tilt = tilt,
                                        onBack = vm::goBackHome,
                                        onSave = { entity, thenGoDeeper ->
                                            vm.saveThoughtCheck(entity, thenGoDeeper)
                                        }
                                    )

                                    AppDestination.Exercise2Accordion -> Exercise2AccordionScreen(
                                        settings = settings,
                                        seed = recordSeed,
                                        onBack = vm::goBackHome,
                                        onSave = { entity -> vm.saveThoughtRecord(entity) }
                                    )

                                    AppDestination.Exercise3PocketDeck -> Exercise3PocketDeckScreen(
                                        settings = settings,
                                        tickets = tickets,
                                        onBack = vm::goBackHome,
                                        onAddCustomTicket = vm::addCustomTicket,
                                        onSaveCompletion = vm::saveActivityCompletion
                                    )

                                    AppDestination.Exercise4PopupSos -> Exercise4PopupSosScreen(
                                        settings = settings,
                                        calmPhrases = calmPhrases,
                                        onBack = vm::goBackHome,
                                        onToast = vm::showToast,
                                        onComplete = { session, next -> vm.saveRegulationSession(session, next) }
                                    )

                                    AppDestination.SecretPocketNotes -> SecretPocketNotesScreen(
                                        settings = settings,
                                        notes = secretNotes,
                                        onUnlockNote = vm::unlockSecretNote,
                                        onBack = vm::goBackHome
                                    )
                                }
                            }

                            // Gentle floating paper slip toast
                            AnimatedVisibility(
                                visible = toastMessage != null,
                                enter = slideInVertically { -it } + fadeIn(),
                                exit = slideOutVertically { -it } + fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 12.dp, start = 24.dp, end = 24.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.inkPrimary,
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(1.dp, colors.antiqueBrass.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = toastMessage.orEmpty(),
                                        style = PaperStudio.typography.bodyUi.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Medium),
                                        color = colors.cardstockPrimary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

private data class FolderTabSpec(
    val tab: DeskTab,
    val label: String,
    val icon: ImageVector,
    val activeIcon: ImageVector,
    val testTag: String
)

/**
 * Stitched File-Folder Index Tabs navigation bar:
 * Three cardstock divider tabs overlapping softly along the lower edge;
 * active tab pops upward 6.dp with a tiny glowing antique brass dot marker.
 */
@Composable
private fun FolderIndexTabBar(
    selectedTab: DeskTab,
    hapticsEnabled: Boolean,
    onSelectTab: (DeskTab) -> Unit
) {
    val colors = PaperStudio.colors
    val typo = PaperStudio.typography
    val view = LocalView.current
    val sound = LocalPaperSoundPlayer.current

    val tabs = listOf(
        FolderTabSpec(DeskTab.DESK, "Desk", Icons.Outlined.MenuBook, Icons.Rounded.MenuBook, "nav_tab_desk"),
        FolderTabSpec(DeskTab.MEMORY_BOX, "Memory Box", Icons.Outlined.Inbox, Icons.Rounded.Inbox, "nav_tab_memory"),
        FolderTabSpec(DeskTab.SETTINGS, "Drawer", Icons.Outlined.Tune, Icons.Rounded.Tune, "nav_tab_settings")
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.cardstockSecondary.copy(alpha = 0.85f))
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 6.dp, start = 10.dp, end = 10.dp, bottom = 0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy((-4).dp),
            verticalAlignment = Alignment.Bottom
        ) {
            tabs.forEach { spec ->
                val isActive = selectedTab == spec.tab
                val lift by animateDpAsState(
                    targetValue = if (isActive) (-6).dp else 0.dp,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
                    label = "tab_lift_${spec.label}"
                )
                val tabShape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .zIndex(if (isActive) 2f else 1f)
                        .offset(y = lift)
                        .paperElevationShadow(elevationDp = if (isActive) 5.dp else 1.5.dp, shape = tabShape)
                        .clip(tabShape)
                        .background(if (isActive) colors.cardstockPrimary else colors.cardstockSecondary)
                        .paperFiberGrain()
                        .border(
                            width = 1.dp,
                            color = if (isActive) colors.antiqueBrass.copy(alpha = 0.55f) else colors.hairline,
                            shape = tabShape
                        )
                        .then(
                            if (isActive) Modifier.stitchedBorder(
                                color = colors.inkMuted.copy(alpha = 0.30f),
                                insetDp = 5.dp,
                                cornerRadiusDp = 10.dp,
                                strokeWidthDp = 1.dp
                            ) else Modifier
                        )
                        .testTag(spec.testTag)
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Tab) {
                            if (!isActive) {
                                PaperHaptics.softTick(view, hapticsEnabled)
                                sound.playSoftTick()
                                onSelectTab(spec.tab)
                            }
                        }
                        .padding(top = 10.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = if (isActive) spec.activeIcon else spec.icon,
                                contentDescription = spec.label,
                                tint = if (isActive) colors.inkPrimary else colors.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = 5.dp, y = (-2).dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(colors.brassHighlight, colors.antiqueBrass)
                                            )
                                        )
                                )
                            }
                        }
                        Text(
                            text = spec.label,
                            style = typo.bodyUi.copy(
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isActive) colors.inkPrimary else colors.inkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
