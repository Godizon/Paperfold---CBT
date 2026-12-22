package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityCompletionEntity
import com.example.data.ActivityTicketEntity
import com.example.data.CycleLogEntity
import com.example.data.DailyComfortLogEntity
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldDatabase
import com.example.data.PaperfoldRepository
import com.example.data.PaperfoldSettings
import com.example.data.PreferencesManager
import com.example.data.RegulationSessionEntity
import com.example.data.SeasonalPlaylistRef
import com.example.data.ThemeMode
import com.example.data.ThoughtCheckEntity
import com.example.data.ThoughtRecordEntity
import com.example.data.cycle.CycleCalculator
import com.example.data.cycle.CycleDateUtils
import com.example.data.cycle.CyclePeriodHelper
import com.example.data.cycle.CycleSeason
import com.example.data.cycle.CycleState
import com.example.data.music.MusicEngine
import com.example.notifications.CycleReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DeskTab { DESK, MEMORY_BOX, ALMANAC, SETTINGS }

sealed interface AppDestination {
    data object Home : AppDestination
    data object Exercise1Gatefold : AppDestination
    data object Exercise2Accordion : AppDestination
    data object Exercise3PocketDeck : AppDestination
    data object Exercise4PopupSos : AppDestination
    data object CrumpleAndToss : AppDestination
    data object SecretPocketNotes : AppDestination
    data object Turntable : AppDestination
}

data class ThoughtRecordSeed(
    val situation: String = "",
    val automaticThought: String = ""
)

class PaperfoldViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PaperfoldDatabase.getInstance(application)
    private val repository = PaperfoldRepository(db)
    val prefs = PreferencesManager(application)
    val musicEngine = MusicEngine(application, viewModelScope, repository = repository)

    private val _selectedTab = MutableStateFlow(DeskTab.DESK)
    val selectedTab: StateFlow<DeskTab> = _selectedTab.asStateFlow()

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Home)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _recordSeed = MutableStateFlow<ThoughtRecordSeed?>(null)
    val recordSeed: StateFlow<ThoughtRecordSeed?> = _recordSeed.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _showStartupCard = MutableStateFlow(true)
    val showStartupCard: StateFlow<Boolean> = _showStartupCard.asStateFlow()

    private val _showGuidedTourReplay = MutableStateFlow(false)
    val showGuidedTourReplay: StateFlow<Boolean> = _showGuidedTourReplay.asStateFlow()

    private val _bypassAutoTour = MutableStateFlow(false)
    val bypassAutoTour: StateFlow<Boolean> = _bypassAutoTour.asStateFlow()

    private val _showAlmanacSheet = MutableStateFlow(false)
    val showAlmanacSheet: StateFlow<Boolean> = _showAlmanacSheet.asStateFlow()

    private val _pendingRestTicket = MutableStateFlow(false)
    val pendingRestTicket: StateFlow<Boolean> = _pendingRestTicket.asStateFlow()

    fun openAlmanac() {
        _showAlmanacSheet.value = false
        _selectedTab.value = DeskTab.ALMANAC
    }

    fun closeAlmanac() {
        _showAlmanacSheet.value = false
        _selectedTab.value = DeskTab.DESK
    }

    fun openGentleRestTicketFromAlmanac() {
        _showAlmanacSheet.value = false
        _selectedTab.value = DeskTab.DESK
        _pendingRestTicket.value = true
        _destination.value = AppDestination.Exercise3PocketDeck
    }

    fun consumePendingRestTicket() {
        _pendingRestTicket.value = false
    }

    fun dismissStartupCard() {
        _showStartupCard.value = false
    }

    fun bypassStartupForReminder() {
        _showStartupCard.value = false
        _bypassAutoTour.value = true
    }

    fun replayStartupCard() {
        _showStartupCard.value = true
    }

    fun replayGuidedTour() {
        _showGuidedTourReplay.value = true
    }

    fun completeGuidedTour() {
        _showGuidedTourReplay.value = false
        _bypassAutoTour.value = true
        viewModelScope.launch {
            prefs.setGuidedTourCompleted(true)
        }
    }

    val settings: StateFlow<PaperfoldSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PaperfoldSettings()
    )

    val thoughtChecks: StateFlow<List<ThoughtCheckEntity>> = repository.thoughtChecks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val thoughtRecords: StateFlow<List<ThoughtRecordEntity>> = repository.thoughtRecords.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activityTickets: StateFlow<List<ActivityTicketEntity>> = repository.activityTickets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activityCompletions: StateFlow<List<ActivityCompletionEntity>> = repository.activityCompletions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val regulationSessions: StateFlow<List<RegulationSessionEntity>> = repository.regulationSessions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val calmPhrases: StateFlow<List<KeepsakeNoteEntity>> = repository.calmPhrases.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val secretNotes: StateFlow<List<KeepsakeNoteEntity>> = repository.secretNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cycleLogs: StateFlow<List<CycleLogEntity>> = repository.cycleLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val dailyComfortLogs: StateFlow<List<DailyComfortLogEntity>> = repository.dailyComfortLogs.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val cycleState: StateFlow<CycleState> = combine(
        settings,
        cycleLogs,
        dailyComfortLogs
    ) { currentSettings, logs, comfortLogs ->
        val today = CycleDateUtils.todayEpochDay()
        val todayLog = comfortLogs.firstOrNull { it.epochDay == today }
        CycleCalculator.calculate(
            settings = currentSettings,
            cycleLogs = logs,
            todayLog = todayLog,
            todayEpochDay = today
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CycleState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            combine(settings, cycleState) { currentSettings, currentCycle ->
                currentSettings to currentCycle
            }.collect { (currentSettings, currentCycle) ->
                if (!currentSettings.settingsLoaded) return@collect
                runCatching {
                    CycleReminderScheduler.syncSchedule(
                        context = getApplication(),
                        settings = currentSettings,
                        cycleState = currentCycle
                    )
                }
            }
        }
    }

    fun selectTab(tab: DeskTab) {
        _selectedTab.value = tab
        _destination.value = AppDestination.Home
    }

    fun openDestination(dest: AppDestination) {
        if (dest != AppDestination.Exercise2Accordion) {
            _recordSeed.value = null
        }
        _destination.value = dest
    }

    fun openTurntable(autoPlayUri: String? = null) {
        _recordSeed.value = null
        if (!autoPlayUri.isNullOrBlank()) {
            musicEngine.playUri(autoPlayUri)
        }
        _destination.value = AppDestination.Turntable
    }

    fun goBackHome() {
        _destination.value = AppDestination.Home
        _recordSeed.value = null
    }

    fun openExercise2WithSeed(situation: String, automaticThought: String) {
        _recordSeed.value = ThoughtRecordSeed(situation = situation, automaticThought = automaticThought)
        _destination.value = AppDestination.Exercise2Accordion
    }

    fun clearRecordSeed() {
        _recordSeed.value = null
    }

    fun showToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun unlockWithPin(rawPin: String): Boolean {
        val ok = prefs.verifyPin(rawPin, settings.value.pinHash)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun setUnlockedForSession() {
        _isUnlocked.value = true
    }

    // Exercise 1
    fun saveThoughtCheck(entity: ThoughtCheckEntity, thenOpenRecord: Boolean = false) {
        viewModelScope.launch {
            val activeCycle = cycleState.value
            val stamped = if (activeCycle.isEnabled) {
                entity.copy(
                    cycleDay = entity.cycleDay ?: activeCycle.cycleDay,
                    cycleSeason = entity.cycleSeason ?: activeCycle.season.name
                )
            } else {
                entity
            }
            repository.saveThoughtCheck(stamped)
            if (thenOpenRecord) {
                openExercise2WithSeed(stamped.situation, stamped.automaticThought)
            } else {
                showToast("Tucked gently into your Memory Box")
                goBackHome()
            }
        }
    }

    fun deleteThoughtCheck(id: Long) {
        viewModelScope.launch {
            repository.deleteThoughtCheck(id)
            showToast("Card shredded cleanly")
        }
    }

    // Exercise 2
    fun saveThoughtRecord(entity: ThoughtRecordEntity) {
        viewModelScope.launch {
            val activeCycle = cycleState.value
            val stamped = if (activeCycle.isEnabled) {
                entity.copy(
                    cycleDay = entity.cycleDay ?: activeCycle.cycleDay,
                    cycleSeason = entity.cycleSeason ?: activeCycle.season.name
                )
            } else {
                entity
            }
            repository.saveThoughtRecord(stamped)
            showToast("Booklet wrapped & tucked away")
            goBackHome()
        }
    }

    fun deleteThoughtRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteThoughtRecord(id)
            showToast("Record shredded cleanly")
        }
    }

    // Exercise 3
    fun addCustomTicket(
        title: String,
        suggestedMinutes: Int?,
        colorToken: String = "terracotta",
        seasonTagsCsv: String = "ANY"
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addCustomTicket(title, suggestedMinutes, colorToken, seasonTagsCsv)
            showToast("Added to your ticket pocket")
        }
    }

    fun deleteTicket(id: Long) {
        viewModelScope.launch {
            repository.deleteTicket(id)
        }
    }

    fun saveActivityCompletion(entity: ActivityCompletionEntity) {
        viewModelScope.launch {
            val activeCycle = cycleState.value
            val stamped = if (activeCycle.isEnabled) {
                entity.copy(
                    cycleDay = entity.cycleDay ?: activeCycle.cycleDay,
                    cycleSeason = entity.cycleSeason ?: activeCycle.season.name
                )
            } else {
                entity
            }
            repository.saveActivityCompletion(stamped)
            showToast("A pressed flower added to Gentle Days")
        }
    }

    fun deleteActivityCompletion(id: Long) {
        viewModelScope.launch {
            repository.deleteActivityCompletion(id)
            showToast("Entry shredded cleanly")
        }
    }

    // Exercise 4
    fun saveRegulationSession(entity: RegulationSessionEntity, nextDestination: AppDestination = AppDestination.Home) {
        viewModelScope.launch {
            val activeCycle = cycleState.value
            val stamped = if (activeCycle.isEnabled) {
                entity.copy(
                    cycleDay = entity.cycleDay ?: activeCycle.cycleDay,
                    cycleSeason = entity.cycleSeason ?: activeCycle.season.name
                )
            } else {
                entity
            }
            repository.saveRegulationSession(stamped)
            val msg = when (entity.outcome) {
                "NeededMoreTime" -> "Holding space — take all the time you need"
                "MovedToRecord" -> "Saved your pause note"
                else -> "Petal tucked into your Memory Box"
            }
            showToast(msg)
            _destination.value = nextDestination
        }
    }

    fun deleteRegulationSession(id: Long) {
        viewModelScope.launch {
            repository.deleteRegulationSession(id)
            showToast("Note shredded cleanly")
        }
    }

    // Calm phrases & Secret Pocket Notes
    fun addCalmPhrase(title: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.addCalmPhrase(title, body)
            showToast("Calm note slip saved")
        }
    }

    fun deleteKeepsakeNote(id: Long) {
        viewModelScope.launch {
            repository.deleteKeepsakeNote(id)
        }
    }

    fun unlockSecretNote(note: KeepsakeNoteEntity) {
        viewModelScope.launch {
            repository.markSecretNoteUnlocked(note)
        }
    }

    // Preferences
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    fun setSoundEffectsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setSoundEffectsEnabled(enabled) }
    fun setGentleMotion(enabled: Boolean) = viewModelScope.launch { prefs.setGentleMotion(enabled) }
    fun setShowPmsContext(enabled: Boolean) = viewModelScope.launch { prefs.setShowPmsContext(enabled) }
    fun setBreathCadence(inSec: Int, holdSec: Int, outSec: Int) =
        viewModelScope.launch { prefs.setBreathCadence(inSec, holdSec, outSec) }
    fun setUmmaasModeEnabled(enabled: Boolean) =
        viewModelScope.launch { prefs.setUmmaasModeEnabled(enabled) }
    fun setUmmaasUserName(name: String) =
        viewModelScope.launch { prefs.setUmmaasUserName(name) }
    fun saveActiveTimer(
        ticketId: Long,
        totalSeconds: Int,
        remainingSeconds: Int,
        endElapsedMs: Long,
        endEpochMs: Long
    ) = viewModelScope.launch {
        prefs.saveActiveTimer(ticketId, totalSeconds, remainingSeconds, endElapsedMs, endEpochMs)
    }
    fun clearActiveTimer() = viewModelScope.launch { prefs.clearActiveTimer() }

    // Cycle Rhythm Preferences
    fun setCycleModeEnabled(enabled: Boolean) =
        viewModelScope.launch { prefs.setCycleModeEnabled(enabled) }

    fun setLastPeriodStartEpochDay(epochDay: Long) = viewModelScope.launch {
        prefs.setLastPeriodStartEpochDay(epochDay)
        if (epochDay > 0L) {
            repository.recordPeriodStart(epochDay)
        }
    }

    fun setTypicalCycleLength(days: Int) =
        viewModelScope.launch { prefs.setTypicalCycleLength(days) }

    fun setTypicalPeriodLength(days: Int) =
        viewModelScope.launch { prefs.setTypicalPeriodLength(days) }

    fun setIrregularCycleMode(enabled: Boolean) =
        viewModelScope.launch { prefs.setIrregularCycleMode(enabled) }

    fun setAutoAdaptDeskAndCards(enabled: Boolean) =
        viewModelScope.launch { prefs.setAutoAdaptDeskAndCards(enabled) }

    fun setSubtleSeasonalTint(enabled: Boolean) =
        viewModelScope.launch { prefs.setSubtleSeasonalTint(enabled) }

    fun setGentleUpcomingReminder(enabled: Boolean) =
        viewModelScope.launch { prefs.setGentleUpcomingReminder(enabled) }

    // Botanical Almanac Actions
    fun logPeriodStartedToday(todayEpochDay: Long = CycleDateUtils.todayEpochDay()) = viewModelScope.launch {
        val currentLogs = cycleLogs.value
        val alreadyOpenToday = currentLogs.any { it.isActive && it.startEpochDay == todayEpochDay }
        if (!alreadyOpenToday) {
            // Close any previous open period log softly before starting today
            val closedPrev = currentLogs.map { log ->
                if (log.isActive && log.endEpochDay == null && log.startEpochDay < todayEpochDay) {
                    val estEnd = minOf(
                        todayEpochDay - 1L,
                        log.startEpochDay + cycleState.value.avgPeriodLength - 1L
                    ).coerceAtLeast(log.startEpochDay)
                    log.copy(endEpochDay = estEnd, isActive = false)
                } else {
                    log.copy(isActive = false)
                }
            }
            val next = closedPrev + CycleLogEntity(
                startEpochDay = todayEpochDay,
                endEpochDay = null,
                isActive = true
            )
            repository.replaceCycleLogs(next)
        }
        prefs.setLastPeriodStartEpochDay(todayEpochDay)
        showToast("Rest days noted gently")
    }

    fun logPeriodEndedToday(todayEpochDay: Long = CycleDateUtils.todayEpochDay()) = viewModelScope.launch {
        val currentLogs = cycleLogs.value
        val activeLog = currentLogs.maxByOrNull { it.startEpochDay }
        if (activeLog != null && activeLog.startEpochDay <= todayEpochDay) {
            val next = currentLogs.map { log ->
                if (log.id == activeLog.id) {
                    log.copy(endEpochDay = todayEpochDay, isActive = false)
                } else {
                    log.copy(isActive = false)
                }
            }
            repository.replaceCycleLogs(next)
        } else if (settings.value.lastPeriodStartEpochDay in 1L..todayEpochDay) {
            repository.saveCycleLog(
                CycleLogEntity(
                    startEpochDay = settings.value.lastPeriodStartEpochDay,
                    endEpochDay = todayEpochDay,
                    isActive = false
                )
            )
        }
        showToast("Period window closed softly")
    }

    fun togglePeriodDay(targetEpochDay: Long, todayEpochDay: Long = CycleDateUtils.todayEpochDay()) =
        viewModelScope.launch {
            if (targetEpochDay <= 0L || targetEpochDay > todayEpochDay) return@launch
            val updated = CyclePeriodHelper.toggleDay(
                targetDay = targetEpochDay,
                existingLogs = cycleLogs.value,
                avgPeriodLength = cycleState.value.avgPeriodLength,
                todayEpochDay = todayEpochDay
            )
            repository.replaceCycleLogs(updated)
            val latestStart = updated.maxOfOrNull { it.startEpochDay } ?: 0L
            prefs.setLastPeriodStartEpochDay(latestStart)
        }

    fun setDailyFlowLevel(epochDay: Long, flowLevel: String?) = viewModelScope.launch {
        val existing = repository.getDailyComfortLog(epochDay)
            ?: DailyComfortLogEntity(epochDay = epochDay)
        val nextFlow = if (existing.flowLevel == flowLevel) null else flowLevel
        repository.upsertDailyComfortLog(existing.copy(flowLevel = nextFlow))
    }

    fun toggleDailyComfortTag(epochDay: Long, tag: String) = viewModelScope.launch {
        val existing = repository.getDailyComfortLog(epochDay)
            ?: DailyComfortLogEntity(epochDay = epochDay)
        val currentTags = CyclePeriodHelper.parseComfortTags(existing.comfortTagsCsv).toMutableSet()
        if (!currentTags.add(tag)) {
            currentTags.remove(tag)
        }
        repository.upsertDailyComfortLog(
            existing.copy(comfortTagsCsv = CyclePeriodHelper.formatComfortTags(currentTags))
        )
    }

    fun setManualSeasonOverride(epochDay: Long, season: CycleSeason?) = viewModelScope.launch {
        val existing = repository.getDailyComfortLog(epochDay)
            ?: DailyComfortLogEntity(epochDay = epochDay)
        repository.upsertDailyComfortLog(
            existing.copy(manualSeasonOverride = season?.name)
        )
    }

    fun setPin(rawPin: String?) = viewModelScope.launch {
        prefs.setPin(rawPin)
        if (!rawPin.isNullOrBlank()) {
            _isUnlocked.value = true
            showToast("Private PIN lock turned on")
        } else {
            showToast("Private PIN lock turned off")
        }
    }

    fun setSeasonalPlaylist(seasonKey: String, ref: SeasonalPlaylistRef?) = viewModelScope.launch {
        prefs.setSeasonalPlaylist(seasonKey, ref)
        if (ref == null) {
            showToast("Seasonal playlist pin removed")
        } else {
            showToast("Pinned \"${ref.title}\"")
        }
    }

    fun setAutoPlayAmbienceWithBreather(enabled: Boolean) = viewModelScope.launch {
        prefs.setAutoPlayAmbienceWithBreather(enabled)
    }

    fun setMusicEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setMusicEnabled(enabled)
        if (!enabled) {
            musicEngine.pauseAll()
            if (_destination.value == AppDestination.Turntable) {
                _destination.value = AppDestination.Home
            }
        }
    }

    fun recordMusicSearch(query: String) = viewModelScope.launch {
        prefs.recordMusicSearch(query)
    }

    fun clearMusicSearches() = viewModelScope.launch {
        prefs.clearMusicSearches()
    }

    fun handleSpotifyRedirectUri(uri: Uri?) {
        musicEngine.spotifyController.handleRedirectUri(uri) { ok, msg ->
            if (ok) {
                showToast("Spotify connected")
                musicEngine.refreshRecordCrate(force = true)
            } else if (!msg.isNullOrBlank()) {
                showToast(msg)
            }
        }
    }

    // Offline SAF Backup
    suspend fun buildBackupJson(): String = repository.exportBackupJson(settings.value)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            runCatching {
                repository.importBackupJson(rawJson) { obj ->
                    if (obj.has("cycleModeEnabled")) prefs.setCycleModeEnabled(obj.optBoolean("cycleModeEnabled", false))
                    if (obj.has("lastPeriodStartEpochDay")) prefs.setLastPeriodStartEpochDay(obj.optLong("lastPeriodStartEpochDay", 0L))
                    if (obj.has("typicalCycleLength")) prefs.setTypicalCycleLength(obj.optInt("typicalCycleLength", 28))
                    if (obj.has("typicalPeriodLength")) prefs.setTypicalPeriodLength(obj.optInt("typicalPeriodLength", 5))
                    if (obj.has("irregularCycleMode")) prefs.setIrregularCycleMode(obj.optBoolean("irregularCycleMode", false))
                    if (obj.has("autoAdaptDeskAndCards")) prefs.setAutoAdaptDeskAndCards(obj.optBoolean("autoAdaptDeskAndCards", true))
                    if (obj.has("subtleSeasonalTint")) prefs.setSubtleSeasonalTint(obj.optBoolean("subtleSeasonalTint", true))
                    if (obj.has("gentleUpcomingReminder")) prefs.setGentleUpcomingReminder(obj.optBoolean("gentleUpcomingReminder", false))
                }
            }
                .onSuccess { count -> showToast("Restored $count keepsake entries") }
                .onFailure { showToast("Could not read that keepsake file") }
        }
    }

    override fun onCleared() {
        super.onCleared()
        musicEngine.release()
    }
}
