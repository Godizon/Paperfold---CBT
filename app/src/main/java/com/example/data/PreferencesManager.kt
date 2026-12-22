package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.ceil

private val Context.paperfoldDataStore by preferencesDataStore(name = "paperfold_settings")

enum class ThemeMode { SYSTEM, DAYLIGHT, LAMPLIGHT }

data class SeasonalPlaylistRef(
    val uri: String,
    val title: String
)

data class PaperfoldSettings(
    val themeMode: ThemeMode = ThemeMode.DAYLIGHT,
    val hapticsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val gentleMotion: Boolean = false,
    val showPmsContext: Boolean = false,
    val breathInhaleSec: Int = 4,
    val breathHoldSec: Int = 2,
    val breathExhaleSec: Int = 6,
    val pinHash: String? = null,
    val quietNoteDraft: String = "",
    val hasCompletedGuidedTour: Boolean = false,
    val ummaasModeEnabled: Boolean = false,
    val ummaasUserName: String = "",
    val activeTimerTicketId: Long = -1L,
    val activeTimerTotalSec: Int = 0,
    val activeTimerRemainingSec: Int = 0,
    val activeTimerEndElapsedMs: Long = 0L,
    val activeTimerEndEpochMs: Long = 0L,
    val cycleModeEnabled: Boolean = false,
    val lastPeriodStartEpochDay: Long = 0L,
    val typicalCycleLength: Int = 28,
    val typicalPeriodLength: Int = 5,
    val irregularCycleMode: Boolean = false,
    val autoAdaptDeskAndCards: Boolean = true,
    val subtleSeasonalTint: Boolean = true,
    val gentleUpcomingReminder: Boolean = false,
    val seasonalPlaylistsMap: Map<String, SeasonalPlaylistRef> = emptyMap(),
    val autoPlayAmbienceWithBreather: Boolean = false,
    val musicEnabled: Boolean = true,
    val recentMusicSearches: List<String> = emptyList(),
    val settingsLoaded: Boolean = false
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank()
    val hasActiveTimer: Boolean get() = activeTimerTicketId > 0L && activeTimerTotalSec > 0
    val isActiveTimerRunning: Boolean get() = hasActiveTimer && (activeTimerEndElapsedMs > 0L || activeTimerEndEpochMs > 0L)
}

/**
 * Computes remaining countdown seconds using monotonic elapsedRealtime when the device has not
 * rebooted, falling back cleanly to wall-clock epoch time across reboots.
 */
fun computeRemainingTimerSeconds(
    endElapsedMs: Long,
    endEpochMs: Long,
    nowElapsedMs: Long,
    nowEpochMs: Long
): Int {
    val remainingMs = when {
        endElapsedMs > 0L && endEpochMs > 0L -> {
            val monoDelta = endElapsedMs - nowElapsedMs
            val wallDelta = endEpochMs - nowEpochMs
            if (abs(monoDelta - wallDelta) <= 5_000L) monoDelta else wallDelta
        }
        endElapsedMs > 0L -> endElapsedMs - nowElapsedMs
        endEpochMs > 0L -> endEpochMs - nowEpochMs
        else -> 0L
    }
    return if (remainingMs <= 0L) 0 else ceil(remainingMs / 1000.0).toInt()
}

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val GENTLE_MOTION = booleanPreferencesKey("gentle_motion")
        val SHOW_PMS_CONTEXT = booleanPreferencesKey("show_pms_context")
        val BREATH_INHALE = intPreferencesKey("breath_inhale_sec")
        val BREATH_HOLD = intPreferencesKey("breath_hold_sec")
        val BREATH_EXHALE = intPreferencesKey("breath_exhale_sec")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val GUIDED_TOUR_DONE = booleanPreferencesKey("guided_tour_completed")
        val UMMAAS_MODE_ENABLED = booleanPreferencesKey("ummaas_mode_enabled")
        val UMMAAS_USER_NAME = stringPreferencesKey("ummaas_user_name")
        val ACTIVE_TIMER_TICKET_ID = longPreferencesKey("active_timer_ticket_id")
        val ACTIVE_TIMER_TOTAL_SEC = intPreferencesKey("active_timer_total_sec")
        val ACTIVE_TIMER_REMAINING_SEC = intPreferencesKey("active_timer_remaining_sec")
        val ACTIVE_TIMER_END_ELAPSED_MS = longPreferencesKey("active_timer_end_elapsed_ms")
        val ACTIVE_TIMER_END_EPOCH_MS = longPreferencesKey("active_timer_end_epoch_ms")
        val CYCLE_MODE_ENABLED = booleanPreferencesKey("cycle_mode_enabled")
        val LAST_PERIOD_START_EPOCH_DAY = longPreferencesKey("last_period_start_epoch_day")
        val TYPICAL_CYCLE_LENGTH = intPreferencesKey("typical_cycle_length")
        val TYPICAL_PERIOD_LENGTH = intPreferencesKey("typical_period_length")
        val IRREGULAR_CYCLE_MODE = booleanPreferencesKey("irregular_cycle_mode")
        val AUTO_ADAPT_DESK_AND_CARDS = booleanPreferencesKey("auto_adapt_desk_and_cards")
        val SUBTLE_SEASONAL_TINT = booleanPreferencesKey("subtle_seasonal_tint")
        val GENTLE_UPCOMING_REMINDER = booleanPreferencesKey("gentle_upcoming_reminder")
        val SEASONAL_PLAYLISTS_JSON = stringPreferencesKey("seasonal_playlists_json")
        val AUTO_PLAY_AMBIENCE_BREATHER = booleanPreferencesKey("auto_play_ambience_with_breather")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val RECENT_MUSIC_SEARCHES_JSON = stringPreferencesKey("recent_music_searches_json")
    }

    val settingsFlow: Flow<PaperfoldSettings> = context.paperfoldDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DAYLIGHT.name
        PaperfoldSettings(
            themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.DAYLIGHT),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            gentleMotion = prefs[Keys.GENTLE_MOTION] ?: false,
            showPmsContext = prefs[Keys.SHOW_PMS_CONTEXT] ?: false,
            breathInhaleSec = (prefs[Keys.BREATH_INHALE] ?: 4).coerceIn(3, 6),
            breathHoldSec = (prefs[Keys.BREATH_HOLD] ?: 2).coerceIn(0, 4),
            breathExhaleSec = (prefs[Keys.BREATH_EXHALE] ?: 6).coerceIn(4, 9),
            pinHash = prefs[Keys.PIN_HASH]?.ifBlank { null },
            hasCompletedGuidedTour = prefs[Keys.GUIDED_TOUR_DONE] ?: false,
            ummaasModeEnabled = prefs[Keys.UMMAAS_MODE_ENABLED] ?: false,
            ummaasUserName = prefs[Keys.UMMAAS_USER_NAME] ?: "",
            activeTimerTicketId = prefs[Keys.ACTIVE_TIMER_TICKET_ID] ?: -1L,
            activeTimerTotalSec = prefs[Keys.ACTIVE_TIMER_TOTAL_SEC] ?: 0,
            activeTimerRemainingSec = prefs[Keys.ACTIVE_TIMER_REMAINING_SEC] ?: 0,
            activeTimerEndElapsedMs = prefs[Keys.ACTIVE_TIMER_END_ELAPSED_MS] ?: 0L,
            activeTimerEndEpochMs = prefs[Keys.ACTIVE_TIMER_END_EPOCH_MS] ?: 0L,
            cycleModeEnabled = prefs[Keys.CYCLE_MODE_ENABLED] ?: false,
            lastPeriodStartEpochDay = prefs[Keys.LAST_PERIOD_START_EPOCH_DAY] ?: 0L,
            typicalCycleLength = (prefs[Keys.TYPICAL_CYCLE_LENGTH] ?: 28).coerceIn(21, 45),
            typicalPeriodLength = (prefs[Keys.TYPICAL_PERIOD_LENGTH] ?: 5).coerceIn(2, 10),
            irregularCycleMode = prefs[Keys.IRREGULAR_CYCLE_MODE] ?: false,
            autoAdaptDeskAndCards = prefs[Keys.AUTO_ADAPT_DESK_AND_CARDS] ?: true,
            subtleSeasonalTint = prefs[Keys.SUBTLE_SEASONAL_TINT] ?: true,
            gentleUpcomingReminder = prefs[Keys.GENTLE_UPCOMING_REMINDER] ?: false,
            seasonalPlaylistsMap = decodeSeasonalPlaylists(prefs[Keys.SEASONAL_PLAYLISTS_JSON]),
            autoPlayAmbienceWithBreather = prefs[Keys.AUTO_PLAY_AMBIENCE_BREATHER] ?: false,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            recentMusicSearches = decodeRecentSearches(prefs[Keys.RECENT_MUSIC_SEARCHES_JSON]),
            settingsLoaded = true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.paperfoldDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun setGentleMotion(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.GENTLE_MOTION] = enabled }
    }

    suspend fun setShowPmsContext(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.SHOW_PMS_CONTEXT] = enabled }
    }

    suspend fun setBreathCadence(inhale: Int, hold: Int, exhale: Int) {
        context.paperfoldDataStore.edit {
            it[Keys.BREATH_INHALE] = inhale.coerceIn(3, 6)
            it[Keys.BREATH_HOLD] = hold.coerceIn(0, 4)
            it[Keys.BREATH_EXHALE] = exhale.coerceIn(4, 9)
        }
    }

    suspend fun setPin(rawPin: String?) {
        context.paperfoldDataStore.edit {
            if (rawPin.isNullOrBlank()) {
                it.remove(Keys.PIN_HASH)
            } else {
                it[Keys.PIN_HASH] = hashPin(rawPin)
            }
        }
    }

    suspend fun setGuidedTourCompleted(completed: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.GUIDED_TOUR_DONE] = completed }
    }

    suspend fun setUmmaasModeEnabled(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.UMMAAS_MODE_ENABLED] = enabled }
    }

    suspend fun setUmmaasUserName(name: String) {
        context.paperfoldDataStore.edit { it[Keys.UMMAAS_USER_NAME] = name.trim() }
    }

    suspend fun saveActiveTimer(
        ticketId: Long,
        totalSeconds: Int,
        remainingSeconds: Int,
        endElapsedMs: Long,
        endEpochMs: Long
    ) {
        context.paperfoldDataStore.edit {
            it[Keys.ACTIVE_TIMER_TICKET_ID] = ticketId
            it[Keys.ACTIVE_TIMER_TOTAL_SEC] = totalSeconds
            it[Keys.ACTIVE_TIMER_REMAINING_SEC] = remainingSeconds.coerceAtLeast(0)
            it[Keys.ACTIVE_TIMER_END_ELAPSED_MS] = endElapsedMs.coerceAtLeast(0L)
            it[Keys.ACTIVE_TIMER_END_EPOCH_MS] = endEpochMs.coerceAtLeast(0L)
        }
    }

    suspend fun clearActiveTimer() {
        context.paperfoldDataStore.edit {
            it.remove(Keys.ACTIVE_TIMER_TICKET_ID)
            it.remove(Keys.ACTIVE_TIMER_TOTAL_SEC)
            it.remove(Keys.ACTIVE_TIMER_REMAINING_SEC)
            it.remove(Keys.ACTIVE_TIMER_END_ELAPSED_MS)
            it.remove(Keys.ACTIVE_TIMER_END_EPOCH_MS)
        }
    }

    suspend fun setCycleModeEnabled(enabled: Boolean) {
        context.paperfoldDataStore.edit {
            it[Keys.CYCLE_MODE_ENABLED] = enabled
            if (!enabled) {
                it[Keys.SHOW_PMS_CONTEXT] = false
            }
        }
    }

    suspend fun setLastPeriodStartEpochDay(epochDay: Long) {
        context.paperfoldDataStore.edit { it[Keys.LAST_PERIOD_START_EPOCH_DAY] = epochDay.coerceAtLeast(0L) }
    }

    suspend fun setTypicalCycleLength(days: Int) {
        context.paperfoldDataStore.edit { it[Keys.TYPICAL_CYCLE_LENGTH] = days.coerceIn(21, 45) }
    }

    suspend fun setTypicalPeriodLength(days: Int) {
        context.paperfoldDataStore.edit { it[Keys.TYPICAL_PERIOD_LENGTH] = days.coerceIn(2, 10) }
    }

    suspend fun setIrregularCycleMode(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.IRREGULAR_CYCLE_MODE] = enabled }
    }

    suspend fun setAutoAdaptDeskAndCards(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.AUTO_ADAPT_DESK_AND_CARDS] = enabled }
    }

    suspend fun setSubtleSeasonalTint(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.SUBTLE_SEASONAL_TINT] = enabled }
    }

    suspend fun setGentleUpcomingReminder(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.GENTLE_UPCOMING_REMINDER] = enabled }
    }

    suspend fun setSeasonalPlaylist(seasonKey: String, ref: SeasonalPlaylistRef?) {
        context.paperfoldDataStore.edit { prefs ->
            val current = decodeSeasonalPlaylists(prefs[Keys.SEASONAL_PLAYLISTS_JSON]).toMutableMap()
            if (ref == null || ref.uri.isBlank()) {
                current.remove(seasonKey)
            } else {
                current[seasonKey] = ref
            }
            prefs[Keys.SEASONAL_PLAYLISTS_JSON] = encodeSeasonalPlaylists(current)
        }
    }

    suspend fun setAutoPlayAmbienceWithBreather(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.AUTO_PLAY_AMBIENCE_BREATHER] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.paperfoldDataStore.edit { it[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun recordMusicSearch(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        context.paperfoldDataStore.edit { prefs ->
            val current = decodeRecentSearches(prefs[Keys.RECENT_MUSIC_SEARCHES_JSON])
            val updated = updateRecentSearches(current, cleaned, MAX_RECENT_SEARCHES)
            prefs[Keys.RECENT_MUSIC_SEARCHES_JSON] = encodeRecentSearches(updated)
        }
    }

    suspend fun clearMusicSearches() {
        context.paperfoldDataStore.edit { it.remove(Keys.RECENT_MUSIC_SEARCHES_JSON) }
    }

    fun verifyPin(rawPin: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return hashPin(rawPin) == storedHash
    }

    private fun hashPin(pin: String): String {
        val salt = "paperfold_offline_salt_v1"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        fun encodeSeasonalPlaylists(map: Map<String, SeasonalPlaylistRef>): String {
            val root = JsonObject()
            map.forEach { (seasonKey, ref) ->
                if (ref.uri.isNotBlank()) {
                    val entry = JsonObject().apply {
                        addProperty("uri", ref.uri)
                        addProperty("title", ref.title)
                    }
                    root.add(seasonKey, entry)
                }
            }
            return root.toString()
        }

        fun decodeSeasonalPlaylists(raw: String?): Map<String, SeasonalPlaylistRef> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val root = JsonParser.parseString(raw).asJsonObject
                val out = linkedMapOf<String, SeasonalPlaylistRef>()
                for ((key, value) in root.entrySet()) {
                    if (!value.isJsonObject) continue
                    val obj = value.asJsonObject
                    val uri = obj.get("uri")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                    if (uri.isNotEmpty()) {
                        val title = obj.get("title")?.takeIf { it.isJsonPrimitive }?.asString
                            ?.ifBlank { "Saved playlist" } ?: "Saved playlist"
                        out[key] = SeasonalPlaylistRef(uri = uri, title = title)
                    }
                }
                out
            }.getOrDefault(emptyMap())
        }

        const val MAX_RECENT_SEARCHES = 8

        fun updateRecentSearches(
            existing: List<String>,
            newQuery: String,
            maxCount: Int = MAX_RECENT_SEARCHES
        ): List<String> {
            val cleaned = newQuery.trim()
            if (cleaned.isEmpty()) return existing.take(maxCount)
            return (listOf(cleaned) + existing.filterNot { it.equals(cleaned, ignoreCase = true) })
                .take(maxCount)
        }

        fun encodeRecentSearches(queries: List<String>): String {
            val arr = JsonArray()
            queries.take(MAX_RECENT_SEARCHES).forEach { q ->
                if (q.isNotBlank()) arr.add(q.trim())
            }
            return arr.toString()
        }

        fun decodeRecentSearches(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JsonParser.parseString(raw).asJsonArray
                buildList {
                    for (el in arr) {
                        if (el.isJsonPrimitive) {
                            val s = el.asString.trim()
                            if (s.isNotEmpty()) add(s)
                        }
                    }
                }.take(MAX_RECENT_SEARCHES)
            }.getOrDefault(emptyList())
        }
    }
}
