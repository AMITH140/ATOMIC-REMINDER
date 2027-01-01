package com.avero.atomicreminder.notify

import android.content.Context
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.R
import com.avero.atomicreminder.domain.FocusClock
import com.avero.atomicreminder.domain.FocusMode
import com.avero.atomicreminder.domain.FocusPhase
import com.avero.atomicreminder.domain.FocusSession
import com.avero.atomicreminder.domain.FocusStats
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object FocusCompletion {
    private val mutex = Mutex()

    suspend fun completeIfDue(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val app = context.applicationContext as AtomicReminderApplication
        return mutex.withLock {
            val settings = app.container.preferences.current()
            if (!settings.activeFocusRunning) return false
            val remaining = FocusClock.restoredRemaining(
                running = true,
                storedRemainingSeconds = settings.activeFocusRemainingSeconds,
                endAtMillis = settings.activeFocusEndAtMillis,
                nowMillis = nowMillis,
            )
            if (remaining > 0) return false
            val phase = runCatching { FocusPhase.valueOf(settings.activeFocusPhase) }.getOrDefault(FocusPhase.FOCUS)
            val mode = runCatching { FocusMode.valueOf(settings.activeFocusMode) }.getOrDefault(FocusMode.POMODORO)
            if (phase == FocusPhase.FOCUS) {
                if (settings.lastLoggedFocusStartedAt != settings.activeFocusStartedAt) {
                    app.container.repository.logFocusSession(
                        FocusSession(
                            startedAtMillis = settings.activeFocusStartedAt,
                            endedAtMillis = nowMillis,
                            plannedSeconds = settings.activeFocusPlannedSeconds,
                            actualSeconds = settings.activeFocusPlannedSeconds,
                            mode = mode,
                            completed = true,
                            linkedHabitId = settings.linkedHabitId.takeIf { it >= 0L },
                        ),
                    )
                }
                val breakSeconds = FocusStats.breakSeconds(mode, settings.customBreakMinutes)
                app.container.preferences.saveFocusSession(
                    startedAt = settings.activeFocusStartedAt,
                    plannedSeconds = breakSeconds,
                    remainingSeconds = breakSeconds,
                    running = false,
                    mode = mode.name,
                    phase = FocusPhase.BREAK.name,
                    linkedHabitId = settings.linkedHabitId,
                    endAtMillis = 0L,
                    lastLoggedFocusStartedAt = settings.activeFocusStartedAt,
                )
                NotificationHelper.showFocusComplete(
                    context,
                    context.getString(R.string.focus_complete_title),
                    context.getString(R.string.focus_complete_body),
                )
            } else {
                val planned = FocusStats.plannedSeconds(mode, settings.customFocusMinutes)
                app.container.preferences.saveFocusSession(
                    startedAt = 0L,
                    plannedSeconds = planned,
                    remainingSeconds = planned,
                    running = false,
                    mode = mode.name,
                    phase = FocusPhase.IDLE.name,
                    linkedHabitId = settings.linkedHabitId,
                    endAtMillis = 0L,
                )
                NotificationHelper.showFocusComplete(
                    context,
                    context.getString(R.string.break_over_title),
                    context.getString(R.string.break_over_body),
                )
            }
            app.container.scheduler.cancelFocusAlarm()
            true
        }
    }
}
