package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.focusDataStore: DataStore<Preferences> by preferencesDataStore(name = "focuslock_prefs")

data class FocusSettings(
    val focusMode: FocusModeType = FocusModeType.NORMAL,
    val strictModeEndMillis: Long = 0L,
    val strictBlockAllNotifications: Boolean = true,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val bypassMinutesDefault: Int = 15,
    val protectionPausedUntilMillis: Long = 0L,
    val themeOption: ThemeOption = ThemeOption.SYSTEM,
    val timerEndMillis: Long = 0L,
    val timerTotalMillis: Long = 25 * 60_000L,
    val timerPausedRemainingMillis: Long = 25 * 60_000L,
    val timerRunning: Boolean = false,
    val timerLabel: String = "Deep Study",
    val timerBlockApps: Boolean = true,
    val clapSoundEnabled: Boolean = true
) {
    val hasPassword: Boolean get() = passwordHash.isNotEmpty() && passwordSalt.isNotEmpty()

    fun isStrictActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return focusMode == FocusModeType.STRICT && strictModeEndMillis > nowMillis
    }

    fun isTimerBlockingActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return timerRunning && timerBlockApps && timerEndMillis > nowMillis
    }
}

class PreferencesManager(private val context: Context) {

    private object Keys {
        val FOCUS_MODE = stringPreferencesKey("focus_mode")
        val STRICT_END_MILLIS = longPreferencesKey("strict_end_millis")
        val STRICT_BLOCK_ALL_NOTIF = booleanPreferencesKey("strict_block_all_notif")
        val PASSWORD_HASH = stringPreferencesKey("password_hash")
        val PASSWORD_SALT = stringPreferencesKey("password_salt")
        val BYPASS_MINUTES = intPreferencesKey("bypass_minutes")
        val PAUSED_UNTIL_MILLIS = longPreferencesKey("paused_until_millis")
        val THEME_OPTION = stringPreferencesKey("theme_option")
        val TIMER_END_MILLIS = longPreferencesKey("timer_end_millis")
        val TIMER_TOTAL_MILLIS = longPreferencesKey("timer_total_millis")
        val TIMER_PAUSED_REMAINING = longPreferencesKey("timer_paused_remaining")
        val TIMER_RUNNING = booleanPreferencesKey("timer_running")
        val TIMER_LABEL = stringPreferencesKey("timer_label")
        val TIMER_BLOCK_APPS = booleanPreferencesKey("timer_block_apps")
        val CLAP_SOUND_ENABLED = booleanPreferencesKey("clap_sound_enabled")
    }

    val settingsFlow: Flow<FocusSettings> = context.focusDataStore.data.map { prefs ->
        FocusSettings(
            focusMode = FocusModeType.fromCode(prefs[Keys.FOCUS_MODE]),
            strictModeEndMillis = prefs[Keys.STRICT_END_MILLIS] ?: 0L,
            strictBlockAllNotifications = prefs[Keys.STRICT_BLOCK_ALL_NOTIF] ?: true,
            passwordHash = prefs[Keys.PASSWORD_HASH] ?: "",
            passwordSalt = prefs[Keys.PASSWORD_SALT] ?: "",
            bypassMinutesDefault = prefs[Keys.BYPASS_MINUTES] ?: 15,
            protectionPausedUntilMillis = prefs[Keys.PAUSED_UNTIL_MILLIS] ?: 0L,
            themeOption = ThemeOption.fromCode(prefs[Keys.THEME_OPTION]),
            timerEndMillis = prefs[Keys.TIMER_END_MILLIS] ?: 0L,
            timerTotalMillis = prefs[Keys.TIMER_TOTAL_MILLIS] ?: (25 * 60_000L),
            timerPausedRemainingMillis = prefs[Keys.TIMER_PAUSED_REMAINING] ?: (25 * 60_000L),
            timerRunning = prefs[Keys.TIMER_RUNNING] ?: false,
            timerLabel = prefs[Keys.TIMER_LABEL] ?: "Deep Study",
            timerBlockApps = prefs[Keys.TIMER_BLOCK_APPS] ?: true,
            clapSoundEnabled = prefs[Keys.CLAP_SOUND_ENABLED] ?: true
        )
    }

    suspend fun getSettingsOnce(): FocusSettings = settingsFlow.first()

    suspend fun setPassword(password: String) {
        val (hash, salt) = PasswordHasher.hash(password)
        context.focusDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_HASH] = hash
            prefs[Keys.PASSWORD_SALT] = salt
        }
    }

    suspend fun clearPassword() {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.PASSWORD_HASH] = ""
            prefs[Keys.PASSWORD_SALT] = ""
        }
    }

    suspend fun startStrictMode(durationMillis: Long, blockAllNotifications: Boolean) {
        val endMillis = System.currentTimeMillis() + durationMillis
        context.focusDataStore.edit { prefs ->
            prefs[Keys.FOCUS_MODE] = FocusModeType.STRICT.code
            prefs[Keys.STRICT_END_MILLIS] = endMillis
            prefs[Keys.STRICT_BLOCK_ALL_NOTIF] = blockAllNotifications
            prefs[Keys.PAUSED_UNTIL_MILLIS] = 0L
        }
    }

    suspend fun checkAndReleaseExpiredStrictMode() {
        val now = System.currentTimeMillis()
        context.focusDataStore.edit { prefs ->
            val mode = FocusModeType.fromCode(prefs[Keys.FOCUS_MODE])
            val end = prefs[Keys.STRICT_END_MILLIS] ?: 0L
            if (mode == FocusModeType.STRICT && end <= now) {
                prefs[Keys.FOCUS_MODE] = FocusModeType.NORMAL.code
                prefs[Keys.STRICT_END_MILLIS] = 0L
            }
        }
    }

    suspend fun setStrictBlockAllNotifications(blockAll: Boolean) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.STRICT_BLOCK_ALL_NOTIF] = blockAll
        }
    }

    suspend fun setBypassMinutesDefault(minutes: Int) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.BYPASS_MINUTES] = minutes.coerceIn(5, 120)
        }
    }

    suspend fun setProtectionPausedUntil(untilMillis: Long) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.PAUSED_UNTIL_MILLIS] = untilMillis
        }
    }

    suspend fun setThemeOption(theme: ThemeOption) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.THEME_OPTION] = theme.code
        }
    }

    suspend fun updateTimerState(
        running: Boolean,
        endMillis: Long,
        totalMillis: Long,
        pausedRemainingMillis: Long,
        label: String,
        blockApps: Boolean
    ) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.TIMER_RUNNING] = running
            prefs[Keys.TIMER_END_MILLIS] = endMillis
            prefs[Keys.TIMER_TOTAL_MILLIS] = totalMillis
            prefs[Keys.TIMER_PAUSED_REMAINING] = pausedRemainingMillis
            prefs[Keys.TIMER_LABEL] = label
            prefs[Keys.TIMER_BLOCK_APPS] = blockApps
        }
    }

    suspend fun setClapSoundEnabled(enabled: Boolean) {
        context.focusDataStore.edit { prefs ->
            prefs[Keys.CLAP_SOUND_ENABLED] = enabled
        }
    }
}
