package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityCompletionEntity
import com.example.data.ActivityTicketEntity
import com.example.data.KeepsakeNoteEntity
import com.example.data.PaperfoldDatabase
import com.example.data.PaperfoldRepository
import com.example.data.PaperfoldSettings
import com.example.data.PreferencesManager
import com.example.data.RegulationSessionEntity
import com.example.data.ThemeMode
import com.example.data.ThoughtCheckEntity
import com.example.data.ThoughtRecordEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DeskTab { DESK, MEMORY_BOX, SETTINGS }

sealed interface AppDestination {
    data object Home : AppDestination
    data object Exercise1Gatefold : AppDestination
    data object Exercise2Accordion : AppDestination
    data object Exercise3PocketDeck : AppDestination
    data object Exercise4PopupSos : AppDestination
    data object SecretPocketNotes : AppDestination
}

data class ThoughtRecordSeed(
    val situation: String = "",
    val automaticThought: String = ""
)

class PaperfoldViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PaperfoldDatabase.getInstance(application)
    private val repository = PaperfoldRepository(db)
    val prefs = PreferencesManager(application)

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

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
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
            repository.saveThoughtCheck(entity)
            if (thenOpenRecord) {
                openExercise2WithSeed(entity.situation, entity.automaticThought)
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
            repository.saveThoughtRecord(entity)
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
    fun addCustomTicket(title: String, suggestedMinutes: Int?, colorToken: String = "terracotta") {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addCustomTicket(title, suggestedMinutes, colorToken)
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
            repository.saveActivityCompletion(entity)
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
            repository.saveRegulationSession(entity)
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

    fun setPin(rawPin: String?) = viewModelScope.launch {
        prefs.setPin(rawPin)
        if (!rawPin.isNullOrBlank()) {
            _isUnlocked.value = true
            showToast("Private PIN lock turned on")
        } else {
            showToast("Private PIN lock turned off")
        }
    }

    // Offline SAF Backup
    suspend fun buildBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            runCatching { repository.importBackupJson(rawJson) }
                .onSuccess { count -> showToast("Restored $count keepsake entries") }
                .onFailure { showToast("Could not read that keepsake file") }
        }
    }
}
