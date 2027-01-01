package com.avero.atomicreminder.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "atomic_prefs")

data class UserSettings(
    val onboardingComplete: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val snoozeMinutes: Int = 10,
    val customFocusMinutes: Int = 25,
    val customBreakMinutes: Int = 5,
    val activeFocusStartedAt: Long = 0L,
    val activeFocusPlannedSeconds: Int = 0,
    val activeFocusRemainingSeconds: Int = 0,
    val activeFocusRunning: Boolean = false,
    val activeFocusMode: String = "POMODORO",
    val activeFocusPhase: String = "IDLE",
    val linkedHabitId: Long = -1L,
    val activeFocusEndAtMillis: Long = 0L,
    val lastLoggedFocusStartedAt: Long = 0L,
)

class UserPreferences(private val context: Context) {
    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            onboardingComplete = prefs[ONBOARDING] ?: false,
            notificationsEnabled = prefs[NOTIFICATIONS] ?: true,
            snoozeMinutes = prefs[SNOOZE] ?: 10,
            customFocusMinutes = prefs[CUSTOM_FOCUS] ?: 25,
            customBreakMinutes = prefs[CUSTOM_BREAK] ?: 5,
            activeFocusStartedAt = prefs[FOCUS_STARTED] ?: 0L,
            activeFocusPlannedSeconds = prefs[FOCUS_PLANNED] ?: 0,
            activeFocusRemainingSeconds = prefs[FOCUS_REMAINING] ?: 0,
            activeFocusRunning = prefs[FOCUS_RUNNING] ?: false,
            activeFocusMode = prefs[FOCUS_MODE] ?: "POMODORO",
            activeFocusPhase = prefs[FOCUS_PHASE] ?: "IDLE",
            linkedHabitId = prefs[LINKED_HABIT] ?: -1L,
            activeFocusEndAtMillis = prefs[FOCUS_END_AT] ?: 0L,
            lastLoggedFocusStartedAt = prefs[FOCUS_LOGGED_STARTED] ?: 0L,
        )
    }

    suspend fun current(): UserSettings = settings.first()

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[ONBOARDING] = complete }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[NOTIFICATIONS] = enabled }
    }

    suspend fun setSnoozeMinutes(minutes: Int) {
        context.dataStore.edit { it[SNOOZE] = minutes.coerceIn(5, 60) }
    }

    suspend fun setCustomDurations(focusMinutes: Int, breakMinutes: Int) {
        context.dataStore.edit {
            it[CUSTOM_FOCUS] = focusMinutes.coerceIn(5, 120)
            it[CUSTOM_BREAK] = breakMinutes.coerceIn(1, 45)
        }
    }

    suspend fun saveFocusSession(
        startedAt: Long,
        plannedSeconds: Int,
        remainingSeconds: Int,
        running: Boolean,
        mode: String,
        phase: String,
        linkedHabitId: Long,
        endAtMillis: Long = 0L,
        lastLoggedFocusStartedAt: Long? = null,
    ) {
        context.dataStore.edit {
            it[FOCUS_STARTED] = startedAt
            it[FOCUS_PLANNED] = plannedSeconds
            it[FOCUS_REMAINING] = remainingSeconds
            it[FOCUS_RUNNING] = running
            it[FOCUS_MODE] = mode
            it[FOCUS_PHASE] = phase
            it[LINKED_HABIT] = linkedHabitId
            it[FOCUS_END_AT] = endAtMillis
            if (lastLoggedFocusStartedAt != null) {
                it[FOCUS_LOGGED_STARTED] = lastLoggedFocusStartedAt
            }
        }
    }

    companion object {
        private val ONBOARDING = booleanPreferencesKey("onboarding_complete")
        private val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        private val SNOOZE = intPreferencesKey("snooze_minutes")
        private val CUSTOM_FOCUS = intPreferencesKey("custom_focus_minutes")
        private val CUSTOM_BREAK = intPreferencesKey("custom_break_minutes")
        private val FOCUS_STARTED = longPreferencesKey("focus_started_at")
        private val FOCUS_PLANNED = intPreferencesKey("focus_planned_seconds")
        private val FOCUS_REMAINING = intPreferencesKey("focus_remaining_seconds")
        private val FOCUS_RUNNING = booleanPreferencesKey("focus_running")
        private val FOCUS_MODE = stringPreferencesKey("focus_mode")
        private val FOCUS_PHASE = stringPreferencesKey("focus_phase")
        private val LINKED_HABIT = longPreferencesKey("linked_habit_id")
        private val FOCUS_END_AT = longPreferencesKey("focus_end_at")
        private val FOCUS_LOGGED_STARTED = longPreferencesKey("focus_logged_started_at")
    }
}
