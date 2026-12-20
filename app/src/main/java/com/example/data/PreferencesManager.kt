package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.paperfoldDataStore by preferencesDataStore(name = "paperfold_settings")

enum class ThemeMode { SYSTEM, DAYLIGHT, LAMPLIGHT }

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
    val quietNoteDraft: String = ""
) {
    val isPinEnabled: Boolean get() = !pinHash.isNullOrBlank()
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
            pinHash = prefs[Keys.PIN_HASH]?.ifBlank { null }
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
}
