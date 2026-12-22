package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.random.Random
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
import androidx.compose.material.icons.outlined.Eco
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ThemeMode
import com.example.data.music.AmbientTrack
import com.example.data.music.SpotifyController
import com.example.ui.AppDestination
import com.example.ui.DeskTab
import com.example.ui.PaperfoldViewModel
import com.example.ui.cards.CrumpleTossCardScreen
import com.example.ui.components.rememberDeviceTilt
import com.example.ui.cycle.CycleAlmanacContent
import com.example.ui.craft.paperElevationShadow
import com.example.ui.craft.paperFiberGrain
import com.example.ui.craft.stitchedBorder
import com.example.ui.motion.LocalPaperSoundPlayer
import com.example.ui.motion.PaperHaptics
import com.example.ui.motion.PaperMotionSpecs
import com.example.ui.motion.ProvidePaperSound
import com.example.ui.motion.ProvideReducedMotion
import com.example.ui.music.NowPlayingTicketSlip
import com.example.ui.music.TurntableScreen
import com.example.ui.screens.DeskScreen
import com.example.ui.screens.Exercise1GatefoldScreen
import com.example.ui.screens.Exercise2AccordionScreen
import com.example.ui.screens.Exercise3PocketDeckScreen
import com.example.ui.screens.Exercise4PopupSosScreen
import com.example.ui.screens.MemoryBoxScreen
import com.example.ui.screens.PinLockOverlay
import com.example.ui.screens.SecretPocketNotesScreen
import com.example.ui.screens.SettingsDrawerScreen
import com.example.ui.startup.KeepsakeGuidedTour
import com.example.ui.startup.MadeWithLoveSplash
import com.example.ui.theme.PaperStudio
import com.example.ui.theme.PaperStudioTheme
import com.example.ui.theme.PaperfoldTheme
import com.example.ui.theme.paperDeskBackdrop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var appViewModel: PaperfoldViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val vm = androidx.lifecycle.ViewModelProvider(this)[PaperfoldViewModel::class.java]
        appViewModel = vm
        if (savedInstanceState == null && intent?.getBooleanExtra(EXTRA_SKIP_STARTUP_SPLASH, false) == true) {
            vm.bypassStartupForReminder()
        }
        consumeSpotifyCallbackIntent(intent, vm)
        enableEdgeToEdge()
        setContent {
            PaperfoldAppRoot(vm = vm)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val vm = appViewModel ?: androidx.lifecycle.ViewModelProvider(this)[PaperfoldViewModel::class.java]
        consumeSpotifyCallbackIntent(intent, vm)
    }

    private fun consumeSpotifyCallbackIntent(intent: Intent?, vm: PaperfoldViewModel) {
        val data = intent?.data ?: return
        if (SpotifyController.isSpotifyCallbackUri(data)) {
            vm.bypassStartupForReminder()
            vm.handleSpotifyRedirectUri(data)
            intent.data = null
        }
    }

    companion object {
        const val EXTRA_SKIP_STARTUP_SPLASH = "skip_startup_splash"
    }
}

@Composable
fun PaperfoldAppRoot(
    vm: PaperfoldViewModel = viewModel()
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val showStartupCard by vm.showStartupCard.collectAsStateWithLifecycle()
    val showGuidedTourReplay by vm.showGuidedTourReplay.collectAsStateWithLifecycle()
    val bypassAutoTour by vm.bypassAutoTour.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.DAYLIGHT -> false
        ThemeMode.LAMPLIGHT -> true
        ThemeMode.SYSTEM -> systemDark
    }
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(activity, useDark) {
        activity?.enableEdgeToEdge(
            statusBarStyle = if (useDark) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            },
            navigationBarStyle = if (useDark) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
        )
        onDispose { }
    }

    PaperStudioTheme(darkTheme = useDark) {
        PaperfoldTheme(darkTheme = useDark) {
            ProvideReducedMotion(appGentleMotion = settings.gentleMotion) {
                ProvidePaperSound(enabled = settings.soundEffectsEnabled) {
                val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    if (showStartupCard) {
                        // Avoid composing the heavy Desk/Pager & second tilt sensor behind the opaque splash
                        MadeWithLoveSplash(
                            onFinished = vm::dismissStartupCard,
                            hapticsEnabled = settings.hapticsEnabled,
                            soundEnabled = settings.soundEffectsEnabled,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(100f)
                        )
                    } else if (settings.isPinEnabled && !isUnlocked) {
                        PinLockOverlay(
                            onVerify = { pin ->
                                vm.prefs.verifyPin(pin, settings.pinHash)
                            },
                            hapticsEnabled = settings.hapticsEnabled,
                            onUnlockComplete = { vm.setUnlockedForSession() }
                        )
                    } else {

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
                val cycleState by vm.cycleState.collectAsStateWithLifecycle()
                val cycleLogs by vm.cycleLogs.collectAsStateWithLifecycle()
                val dailyComfortLogs by vm.dailyComfortLogs.collectAsStateWithLifecycle()
                val pendingRestTicket by vm.pendingRestTicket.collectAsStateWithLifecycle()
                val playerState by vm.musicEngine.state.collectAsStateWithLifecycle()
                val miniPlayerDismissed by vm.musicEngine.miniPlayerDismissed.collectAsStateWithLifecycle()

                val showFloatingMiniPlayer = settings.musicEnabled &&
                    !miniPlayerDismissed &&
                    (destination == AppDestination.Home ||
                        destination == AppDestination.Exercise4PopupSos ||
                        destination == AppDestination.Exercise3PocketDeck ||
                        destination == AppDestination.CrumpleAndToss) &&
                    (playerState.isPlaying ||
                        playerState.title.isNotBlank() ||
                        playerState.ambientTrack != AmbientTrack.NONE)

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
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val slipOuterModifier = if (showFloatingMiniPlayer) {
                                    if (destination == AppDestination.Home) {
                                        Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    } else {
                                        Modifier
                                            .windowInsetsPadding(WindowInsets.navigationBars)
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    }
                                } else {
                                    Modifier
                                }
                                NowPlayingTicketSlip(
                                    visible = showFloatingMiniPlayer,
                                    playerState = playerState,
                                    hapticsEnabled = settings.hapticsEnabled,
                                    onOpenTurntable = { vm.openTurntable() },
                                    onTogglePlayPause = { vm.musicEngine.togglePlayPause() },
                                    onSkipNext = { vm.musicEngine.skipNext() },
                                    onDismiss = { vm.musicEngine.dismissMiniPlayer() },
                                    modifier = slipOuterModifier
                                )
                                if (destination == AppDestination.Home) {
                                    FolderIndexTabBar(
                                        selectedTab = selectedTab,
                                        hapticsEnabled = settings.hapticsEnabled,
                                        onSelectTab = vm::selectTab
                                    )
                                }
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
                                transitionSpec = {
                                    if (targetState == AppDestination.Turntable && !settings.gentleMotion) {
                                        (slideInVertically(
                                            tween(380, easing = PaperMotionSpecs.EnvelopeSlideEase)
                                        ) { it / 2 } + fadeIn(tween(240))) togetherWith fadeOut(tween(180))
                                    } else if (initialState == AppDestination.Turntable && !settings.gentleMotion) {
                                        fadeIn(tween(220)) togetherWith (slideOutVertically(
                                            tween(300, easing = PaperMotionSpecs.EnvelopeSlideEase)
                                        ) { it / 2 } + fadeOut(tween(200)))
                                    } else {
                                        fadeIn() togetherWith fadeOut()
                                    }
                                },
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
                                                    hasSeasonSecretNote = cycleState.isEnabled &&
                                                        cycleState.season != com.example.data.cycle.CycleSeason.CLASSIC &&
                                                        secretNotes.any { it.preferredSeason == cycleState.season.name },
                                                    totalMemoriesCount = checks.size + records.size + completions.size + sessions.size,
                                                    onOpenCard = vm::openDestination,
                                                    onOpenSecretNotes = { vm.openDestination(AppDestination.SecretPocketNotes) },
                                                    onOpenGuide = vm::replayGuidedTour,
                                                    cycleState = cycleState,
                                                    onOpenAlmanac = vm::openAlmanac,
                                                    onOpenTurntable = { vm.openTurntable() }
                                                )
                                                DeskTab.MEMORY_BOX -> MemoryBoxScreen(
                                                    checks = checks,
                                                    records = records,
                                                    completions = completions,
                                                    sessions = sessions,
                                                    cycleModeEnabled = cycleState.isEnabled,
                                                    onDeleteCheck = vm::deleteThoughtCheck,
                                                    onDeleteRecord = vm::deleteThoughtRecord,
                                                    onDeleteCompletion = vm::deleteActivityCompletion,
                                                    onDeleteSession = vm::deleteRegulationSession
                                                )
                                                DeskTab.ALMANAC -> CycleAlmanacContent(
                                                    settings = settings,
                                                    cycleState = cycleState,
                                                    cycleLogs = cycleLogs,
                                                    dailyComfortLogs = dailyComfortLogs,
                                                    onDismiss = vm::closeAlmanac,
                                                    onPeriodStartedToday = { vm.logPeriodStartedToday() },
                                                    onPeriodEndedToday = { vm.logPeriodEndedToday() },
                                                    onTogglePeriodDay = { day -> vm.togglePeriodDay(day) },
                                                    onSelectFlowLevel = vm::setDailyFlowLevel,
                                                    onToggleComfortTag = vm::toggleDailyComfortTag,
                                                    onSetManualSeasonOverride = vm::setManualSeasonOverride,
                                                    onOpenGentleRestTicket = vm::openGentleRestTicketFromAlmanac,
                                                    thoughtChecks = checks,
                                                    thoughtRecords = records,
                                                    activityCompletions = completions,
                                                    regulationSessions = sessions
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
                                                    onSetUmmaasMode = vm::setUmmaasModeEnabled,
                                                    onSetUmmaasUserName = vm::setUmmaasUserName,
                                                    cycleState = cycleState,
                                                    onSetCycleMode = vm::setCycleModeEnabled,
                                                    onSetLastPeriodStartEpochDay = vm::setLastPeriodStartEpochDay,
                                                    onSetTypicalCycleLength = vm::setTypicalCycleLength,
                                                    onSetTypicalPeriodLength = vm::setTypicalPeriodLength,
                                                    onSetIrregularCycleMode = vm::setIrregularCycleMode,
                                                    onSetAutoAdaptDesk = vm::setAutoAdaptDeskAndCards,
                                                    onSetSubtleSeasonalTint = vm::setSubtleSeasonalTint,
                                                    onSetGentleUpcomingReminder = vm::setGentleUpcomingReminder,
                                                    onOpenAlmanac = vm::openAlmanac,
                                                    onAddCalmPhrase = vm::addCalmPhrase,
                                                    onDeleteCalmPhrase = vm::deleteKeepsakeNote,
                                                    onAddCustomTicket = { title, minutes, colorToken, seasonTagsCsv ->
                                                        vm.addCustomTicket(title, minutes, colorToken, seasonTagsCsv)
                                                    },
                                                    onDeleteCustomTicket = vm::deleteTicket,
                                                    onSetPin = vm::setPin,
                                                    onExportBackupJson = vm::buildBackupJson,
                                                    onImportBackupJson = vm::importBackupJson,
                                                    onToast = vm::showToast,
                                                    onReplayStartupCard = vm::replayStartupCard,
                                                    onReplayGuidedTour = vm::replayGuidedTour,
                                                    onSetMusicEnabled = vm::setMusicEnabled,
                                                    onSetAutoPlayAmbienceWithBreather = vm::setAutoPlayAmbienceWithBreather,
                                                    musicEngine = vm.musicEngine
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
                                        },
                                        onTakeBreather = { vm.openDestination(AppDestination.Exercise4PopupSos) },
                                        onCrumpleToss = { vm.openDestination(AppDestination.CrumpleAndToss) }
                                    )

                                    AppDestination.Exercise2Accordion -> Exercise2AccordionScreen(
                                        settings = settings,
                                        seed = recordSeed,
                                        onBack = vm::goBackHome,
                                        onSave = { entity -> vm.saveThoughtRecord(entity) },
                                        onTakeBreather = { vm.openDestination(AppDestination.Exercise4PopupSos) },
                                        onCrumpleToss = { vm.openDestination(AppDestination.CrumpleAndToss) }
                                    )

                                    AppDestination.Exercise3PocketDeck -> Exercise3PocketDeckScreen(
                                        settings = settings,
                                        tickets = tickets,
                                        cycleState = cycleState,
                                        onBack = vm::goBackHome,
                                        onAddCustomTicket = { title, minutes, colorToken, seasonTagsCsv ->
                                            vm.addCustomTicket(title, minutes, colorToken, seasonTagsCsv)
                                        },
                                        onSaveCompletion = vm::saveActivityCompletion,
                                        onSaveActiveTimer = vm::saveActiveTimer,
                                        onClearActiveTimer = vm::clearActiveTimer,
                                        preselectRestTicket = pendingRestTicket,
                                        onConsumePreselectRestTicket = vm::consumePendingRestTicket,
                                        musicEnabled = settings.musicEnabled,
                                        seasonalPinnedPlaylist = if (cycleState.isEnabled) {
                                            settings.seasonalPlaylistsMap[cycleState.season.name]
                                        } else {
                                            null
                                        },
                                        onOpenTurntable = { uri -> vm.openTurntable(uri) }
                                    )

                                    AppDestination.Exercise4PopupSos -> Exercise4PopupSosScreen(
                                        settings = settings,
                                        calmPhrases = calmPhrases,
                                        cycleState = cycleState,
                                        onBack = vm::goBackHome,
                                        onToast = vm::showToast,
                                        onComplete = { session, next -> vm.saveRegulationSession(session, next) },
                                        onOpenCrumpleToss = { vm.openDestination(AppDestination.CrumpleAndToss) },
                                        onBeginBreatherAmbience = { vm.musicEngine.beginBreatherAmbience() },
                                        onEndBreatherAmbience = { vm.musicEngine.endBreatherAmbience() }
                                    )

                                    AppDestination.CrumpleAndToss -> CrumpleTossCardScreen(
                                        settings = settings,
                                        onBack = vm::goBackHome,
                                        onTakeBreather = { vm.openDestination(AppDestination.Exercise4PopupSos) }
                                    )

                                    AppDestination.SecretPocketNotes -> SecretPocketNotesScreen(
                                        settings = settings,
                                        notes = secretNotes,
                                        cycleState = cycleState,
                                        onUnlockNote = vm::unlockSecretNote,
                                        onBack = vm::goBackHome,
                                        onReplayStartupCard = vm::replayStartupCard
                                    )

                                    AppDestination.Turntable -> TurntableScreen(
                                        musicEngine = vm.musicEngine,
                                        settings = settings,
                                        cycleState = cycleState,
                                        onBack = vm::goBackHome,
                                        onPinPlaylistToSeason = vm::setSeasonalPlaylist,
                                        onRecordSearch = vm::recordMusicSearch,
                                        onClearSearches = vm::clearMusicSearches,
                                        onToast = vm::showToast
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

                    val shouldShowGuidedTour = !showStartupCard &&
                        (!settings.isPinEnabled || isUnlocked) &&
                        (showGuidedTourReplay || (settings.settingsLoaded && !settings.hasCompletedGuidedTour && !bypassAutoTour))

                    if (shouldShowGuidedTour) {
                        KeepsakeGuidedTour(
                            onFinished = vm::completeGuidedTour,
                            hapticsEnabled = settings.hapticsEnabled,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(90f)
                        )
                    }
                    if (!showStartupCard && (!settings.isPinEnabled || isUnlocked)) {
                        PaperfoldButterflySurprise(
                            enabled = true,
                            hapticsEnabled = settings.hapticsEnabled,
                            modifier = Modifier.fillMaxSize().zIndex(140f)
                        )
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
 * Four cardstock divider tabs overlapping softly along the lower edge;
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
        FolderTabSpec(DeskTab.ALMANAC, "Almanac", Icons.Outlined.Eco, Icons.Outlined.Eco, "nav_tab_almanac"),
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
                                PaperHaptics.paperSelect(view, hapticsEnabled)
                                sound.playPageTurn()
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

/**
 * A tiny folded-paper love note that occasionally drifts across the whole app,
 * settles somewhere unobtrusive, and takes off again. Tapping it sends it away.
 */
@Composable
private fun PaperfoldButterflySurprise(
    enabled: Boolean,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = PaperStudio.colors
    val sound = LocalPaperSoundPlayer.current
    val view = LocalView.current
    val progress = remember { Animatable(0f) }
    var resting by androidx.compose.runtime.remember { mutableStateOf(false) }
    var noteRevealed by androidx.compose.runtime.remember { mutableStateOf(false) }
    var cycleSeed by androidx.compose.runtime.remember { mutableIntStateOf(0) }
    var restX by androidx.compose.runtime.remember { mutableStateOf(0f) }
    var restY by androidx.compose.runtime.remember { mutableStateOf(0f) }
    var flightDirection by androidx.compose.runtime.remember { mutableIntStateOf(1) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val scope = rememberCoroutineScope()
    val wingFlap by androidx.compose.animation.core.rememberInfiniteTransition(label = "origami_wings")
        .animateFloat(
            initialValue = 0.18f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(190, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "wing_fold"
        )
    val lifecycleOwner = LocalLifecycleOwner.current
    var appInForeground by androidx.compose.runtime.remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            appInForeground = event == Lifecycle.Event.ON_START ||
                event == Lifecycle.Event.ON_RESUME
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                appInForeground = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(enabled, cycleSeed) {
        if (!enabled) return@LaunchedEffect
        // Count down only while Paperfold is visible. Switching apps pauses the
        // remaining wait; returning resumes it instead of triggering a missed surprise.
        // Make the first surprise arrive soon after launch so users can verify
        // the feature; later appearances remain occasional and unpredictable.
        var remainingWaitMs = if (cycleSeed == 0) {
            Random.nextLong(8_000L, 60_000L)
        } else {
            Random.nextLong(4L * 60_000L, 8L * 60_000L)
        }
        while (remainingWaitMs > 0L) {
            if (appInForeground) {
                val stepMs = minOf(100L, remainingWaitMs)
                delay(stepMs)
                remainingWaitMs -= stepMs
            } else {
                delay(100L)
            }
        }
        restX = Random.nextFloat().coerceIn(0.12f, 0.72f)
        restY = Random.nextFloat().coerceIn(0.16f, 0.68f)
        flightDirection = if (Random.nextBoolean()) 1 else -1
        resting = false
        noteRevealed = false
        sound.playPaperSlide()
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            animationSpec = tween<Float>(Random.nextInt(1050, 1750), easing = FastOutSlowInEasing)
        )
        resting = true
        sound.playWaxCrack(volume = 0.28f)
        PaperHaptics.paperSettle(view, hapticsEnabled)
        // Keep the note around long enough to notice without making it intrusive.
        delay(Random.nextLong(30_000L, 45_000L))
        resting = false
        sound.playPaperFold(volume = 0.34f)
        progress.animateTo(
            2f,
            animationSpec = tween<Float>(Random.nextInt(950, 1550), easing = LinearOutSlowInEasing)
        )
        cycleSeed++
    }

    if (!enabled) return
    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val cardWidth = 88.dp
        val cardHeight = 76.dp
        val cardWidthPx = with(density) { cardWidth.toPx() }
        val cardHeightPx = with(density) { cardHeight.toPx() }
        val p = progress.value
        val startX = if (flightDirection > 0) -cardWidthPx else widthPx + cardWidthPx
        val endX = if (flightDirection > 0) widthPx + cardWidthPx else -cardWidthPx
        val settledX = (widthPx - cardWidthPx) * restX
        val settledY = (heightPx - cardHeightPx) * restY
        val x = when {
            p <= 1f -> startX + (settledX - startX) * p
            else -> settledX + (endX - settledX) * (p - 1f)
        }
        val y = when {
            p <= 1f -> settledY + (1f - p) * 24f * flightDirection
            else -> settledY - (p - 1f) * 46f * flightDirection
        }
        val visible = p > 0f && p < 2f
        if (visible) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(x.toInt(), y.toInt()) }
                    .graphicsLayer {
                        val takeoff = if (p > 1f) p - 1f else 0f
                        rotationZ = (1f - p.coerceAtMost(1f)) * -9f + takeoff * 24f * flightDirection
                        alpha = if (p > 1.82f) (2f - p) / 0.18f else 1f
                        // No rectangular elevation shadow: the butterfly must float as a cut-paper silhouette.
                        shadowElevation = 0f
                    }
                    .clickable(
                        interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        if (!noteRevealed) {
                            noteRevealed = true
                            PaperHaptics.paperLift(view, hapticsEnabled)
                            sound.playPaperFold(volume = 0.42f)
                        } else {
                            noteRevealed = false
                            resting = false
                            cycleSeed++
                            scope.launch {
                                progress.animateTo(2f, animationSpec = tween<Float>(720, easing = LinearOutSlowInEasing))
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (noteRevealed) {
                    Box(
                        modifier = Modifier
                            .size(190.dp, 112.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.cardstockPrimary)
                            .paperFiberGrain(seed = 714)
                            .padding(horizontal = 15.dp, vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(Modifier.matchParentSize()) {
                            val crease = colors.antiqueBrass.copy(alpha = 0.30f)
                            drawLine(crease, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), 1.dp.toPx())
                            drawLine(crease, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), 1.dp.toPx())
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                "I love you",
                                style = PaperStudio.typography.cardCover.copy(fontSize = 22.sp),
                                color = colors.inkPrimary,
                                maxLines = 1
                            )
                            Text(
                                "— folded with care",
                                style = PaperStudio.typography.bodyUi.copy(fontSize = 9.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                                color = colors.inkSecondary
                            )
                        }
                    }
                } else {
                    Canvas(Modifier.size(88.dp, 76.dp)) {
                        val center = Offset(size.width * 0.5f, size.height * 0.53f)
                        val wingSpan = size.width * 0.46f
                        val upper = size.height * 0.43f
                        val lower = size.height * 0.37f
                        val leftUpper = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x - wingSpan, center.y - upper)
                            lineTo(center.x - wingSpan * 0.78f, center.y + upper * 0.12f)
                            close()
                        }
                        val leftLower = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x - wingSpan * 0.78f, center.y + upper * 0.12f)
                            lineTo(center.x - wingSpan * 0.36f, center.y + lower)
                            close()
                        }
                        val rightUpper = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x + wingSpan, center.y - upper * 0.58f)
                            lineTo(center.x + wingSpan * 0.82f, center.y + upper * 0.10f)
                            close()
                        }
                        val rightLower = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(center.x + wingSpan * 0.82f, center.y + upper * 0.10f)
                            lineTo(center.x + wingSpan * 0.42f, center.y + lower)
                            close()
                        }
                        drawContext.transform.scale(wingFlap, 1f, center)
                        drawPath(leftUpper, Color(0xFFD7B9B0))
                        drawPath(leftLower, Color(0xFFC7BBA0))
                        drawPath(rightUpper, Color(0xFFE2C9A5))
                        drawPath(rightLower, Color(0xFFD0A88D))
                        val fold = colors.antiqueBrass.copy(alpha = 0.85f)
                        listOf(leftUpper, leftLower, rightUpper, rightLower).forEach {
                            drawPath(it, fold, style = Stroke(1.1.dp.toPx()))
                        }
                        drawContext.transform.scale(1f / wingFlap.coerceAtLeast(0.18f), 1f, center)
                        drawLine(colors.inkSecondary, Offset(center.x, center.y - 7.dp.toPx()), Offset(center.x, center.y + 13.dp.toPx()), 2.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(fold, center, Offset(center.x - wingSpan * 0.78f, center.y - upper * 0.88f), 0.9.dp.toPx())
                        drawLine(fold, center, Offset(center.x + wingSpan * 0.78f, center.y - upper * 0.48f), 0.9.dp.toPx())
                        drawLine(colors.inkMuted, Offset(center.x, center.y - 7.dp.toPx()), Offset(center.x - 4.dp.toPx(), center.y - 14.dp.toPx()), 1.dp.toPx())
                        drawLine(colors.inkMuted, Offset(center.x, center.y - 7.dp.toPx()), Offset(center.x + 4.dp.toPx(), center.y - 14.dp.toPx()), 1.dp.toPx())
                    }
                }
            }
        }
    }
}
