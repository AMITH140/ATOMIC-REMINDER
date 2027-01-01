package com.avero.atomicreminder.ui.focus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.FocusClock
import com.avero.atomicreminder.domain.FocusMode
import com.avero.atomicreminder.domain.FocusPhase
import com.avero.atomicreminder.domain.FocusStats
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.notify.FocusCompletion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

data class FocusUiState(
    val mode: FocusMode = FocusMode.POMODORO,
    val phase: FocusPhase = FocusPhase.IDLE,
    val remainingSeconds: Int = 25 * 60,
    val plannedSeconds: Int = 25 * 60,
    val running: Boolean = false,
    val customFocusMinutes: Int = 25,
    val customBreakMinutes: Int = 5,
    val linkedHabitId: Long? = null,
    val habits: List<Habit> = emptyList(),
    val minutesToday: Int = 0,
)

class FocusViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AtomicReminderApplication
    private val repo = app.container.repository
    private val prefs = app.container.preferences
    private val scheduler = app.container.scheduler

    private val mode = MutableStateFlow(FocusMode.POMODORO)
    private val phase = MutableStateFlow(FocusPhase.IDLE)
    private val remaining = MutableStateFlow(25 * 60)
    private val planned = MutableStateFlow(25 * 60)
    private val running = MutableStateFlow(false)
    private val customFocus = MutableStateFlow(25)
    private val customBreak = MutableStateFlow(5)
    private val linkedHabit = MutableStateFlow<Long?>(null)
    private var startedAt = 0L
    private var endAtMillis = 0L
    private var ticker: Job? = null

    val uiState: StateFlow<FocusUiState> = combine(
        combine(mode, phase, remaining, planned, running) { m, p, r, pl, run ->
            Quint(m, p, r, pl, run)
        },
        combine(customFocus, customBreak, linkedHabit, repo.observeHabits(), repo.observeFocusSessions()) { cf, cb, link, habits, sessions ->
            FocusBits(cf, cb, link, habits, FocusStats.summarize(sessions, LocalDate.now()).minutesToday)
        },
    ) { timer, bits ->
        FocusUiState(
            mode = timer.mode,
            phase = timer.phase,
            remainingSeconds = timer.remaining,
            plannedSeconds = timer.planned,
            running = timer.running,
            customFocusMinutes = bits.customFocus,
            customBreakMinutes = bits.customBreak,
            linkedHabitId = bits.linked,
            habits = bits.habits,
            minutesToday = bits.minutesToday,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusUiState())

    init {
        viewModelScope.launch {
            prefs.settings.collect { settings ->
                customFocus.value = settings.customFocusMinutes
                customBreak.value = settings.customBreakMinutes
            }
        }
        viewModelScope.launch { restore() }
    }

    fun restore() {
        viewModelScope.launch {
            val settings = prefs.settings.first()
            mode.value = runCatching { FocusMode.valueOf(settings.activeFocusMode) }.getOrDefault(FocusMode.POMODORO)
            phase.value = runCatching { FocusPhase.valueOf(settings.activeFocusPhase) }.getOrDefault(FocusPhase.IDLE)
            planned.value = settings.activeFocusPlannedSeconds.takeIf { it > 0 }
                ?: FocusStats.plannedSeconds(mode.value, settings.customFocusMinutes)
            startedAt = settings.activeFocusStartedAt
            linkedHabit.value = settings.linkedHabitId.takeIf { it >= 0L }
            endAtMillis = settings.activeFocusEndAtMillis
            val restored = FocusClock.restoredRemaining(
                running = settings.activeFocusRunning,
                storedRemainingSeconds = settings.activeFocusRemainingSeconds.takeIf { it > 0 } ?: planned.value,
                endAtMillis = settings.activeFocusEndAtMillis,
                nowMillis = System.currentTimeMillis(),
            )
            remaining.value = restored
            if (settings.activeFocusRunning && restored <= 0) {
                FocusCompletion.completeIfDue(getApplication())
                applyStoredState()
            } else if (settings.activeFocusRunning && restored > 0) {
                running.value = true
                startTicker()
            } else {
                running.value = false
                ticker?.cancel()
            }
        }
    }

    fun selectMode(newMode: FocusMode) {
        if (running.value) return
        mode.value = newMode
        phase.value = FocusPhase.IDLE
        planned.value = FocusStats.plannedSeconds(newMode, customFocus.value)
        remaining.value = planned.value
        persist()
    }

    fun setCustom(focusMinutes: Int, breakMinutes: Int) {
        customFocus.value = focusMinutes
        customBreak.value = breakMinutes
        viewModelScope.launch { prefs.setCustomDurations(focusMinutes, breakMinutes) }
        if (!running.value && mode.value == FocusMode.CUSTOM) {
            planned.value = FocusStats.plannedSeconds(FocusMode.CUSTOM, focusMinutes)
            remaining.value = planned.value
        }
    }

    fun linkHabit(id: Long?) {
        linkedHabit.value = id
        persist()
    }

    fun start() {
        if (phase.value == FocusPhase.IDLE) {
            phase.value = FocusPhase.FOCUS
            planned.value = FocusStats.plannedSeconds(mode.value, customFocus.value)
            remaining.value = planned.value
            startedAt = System.currentTimeMillis()
        }
        running.value = true
        endAtMillis = FocusClock.endAtMillis(System.currentTimeMillis(), remaining.value)
        startTicker()
        scheduler.scheduleFocusAlarm(endAtMillis)
        persist()
    }

    fun pause() {
        remaining.value = FocusClock.restoredRemaining(true, remaining.value, endAtMillis, System.currentTimeMillis())
        running.value = false
        endAtMillis = 0L
        ticker?.cancel()
        scheduler.cancelFocusAlarm()
        persist()
    }

    fun reset() {
        running.value = false
        ticker?.cancel()
        scheduler.cancelFocusAlarm()
        phase.value = FocusPhase.IDLE
        planned.value = FocusStats.plannedSeconds(mode.value, customFocus.value)
        remaining.value = planned.value
        startedAt = 0L
        endAtMillis = 0L
        persist()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive && running.value) {
                val left = FocusClock.remainingSeconds(endAtMillis, System.currentTimeMillis())
                remaining.value = left
                if (left <= 0) {
                    running.value = false
                    FocusCompletion.completeIfDue(getApplication())
                    applyStoredState()
                    break
                }
                delay(250)
            }
        }
    }

    private suspend fun applyStoredState() {
        val settings = prefs.settings.first()
        mode.value = runCatching { FocusMode.valueOf(settings.activeFocusMode) }.getOrDefault(mode.value)
        phase.value = runCatching { FocusPhase.valueOf(settings.activeFocusPhase) }.getOrDefault(FocusPhase.IDLE)
        planned.value = settings.activeFocusPlannedSeconds.takeIf { it > 0 } ?: planned.value
        remaining.value = settings.activeFocusRemainingSeconds
        running.value = settings.activeFocusRunning
        startedAt = settings.activeFocusStartedAt
        endAtMillis = settings.activeFocusEndAtMillis
        linkedHabit.value = settings.linkedHabitId.takeIf { it >= 0L }
        ticker?.cancel()
    }

    private fun persist() {
        viewModelScope.launch {
            prefs.saveFocusSession(
                startedAt = startedAt,
                plannedSeconds = planned.value,
                remainingSeconds = remaining.value,
                running = running.value,
                mode = mode.value.name,
                phase = phase.value.name,
                linkedHabitId = linkedHabit.value ?: -1L,
                endAtMillis = endAtMillis,
            )
        }
    }

    private data class Quint(
        val mode: FocusMode,
        val phase: FocusPhase,
        val remaining: Int,
        val planned: Int,
        val running: Boolean,
    )

    private data class FocusBits(
        val customFocus: Int,
        val customBreak: Int,
        val linked: Long?,
        val habits: List<Habit>,
        val minutesToday: Int,
    )
}
