package com.avero.atomicreminder.ui.focus

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.FocusMode
import com.avero.atomicreminder.domain.FocusPhase
import com.avero.atomicreminder.domain.FocusSession
import com.avero.atomicreminder.domain.FocusStats
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.notify.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

    private val mode = MutableStateFlow(FocusMode.POMODORO)
    private val phase = MutableStateFlow(FocusPhase.IDLE)
    private val remaining = MutableStateFlow(25 * 60)
    private val planned = MutableStateFlow(25 * 60)
    private val running = MutableStateFlow(false)
    private val customFocus = MutableStateFlow(25)
    private val customBreak = MutableStateFlow(5)
    private val linkedHabit = MutableStateFlow<Long?>(null)
    private var startedAt = 0L
    private var ticker: Job? = null
    private var lastTickElapsed = 0L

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
    }

    fun selectMode(newMode: FocusMode) {
        if (running.value) return
        mode.value = newMode
        phase.value = FocusPhase.IDLE
        planned.value = FocusStats.plannedSeconds(newMode, customFocus.value)
        remaining.value = planned.value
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
    }

    fun start() {
        if (phase.value == FocusPhase.IDLE) {
            phase.value = FocusPhase.FOCUS
            planned.value = FocusStats.plannedSeconds(mode.value, customFocus.value)
            remaining.value = planned.value
            startedAt = System.currentTimeMillis()
        }
        running.value = true
        lastTickElapsed = SystemClock.elapsedRealtime()
        ticker?.cancel()
        ticker = viewModelScope.launch {
            while (isActive && running.value) {
                delay(250)
                val now = SystemClock.elapsedRealtime()
                val delta = ((now - lastTickElapsed) / 1000).toInt()
                if (delta > 0) {
                    lastTickElapsed += delta * 1000L
                    remaining.value = (remaining.value - delta).coerceAtLeast(0)
                    if (remaining.value == 0) onPhaseComplete()
                }
            }
        }
        persist()
    }

    fun pause() {
        running.value = false
        ticker?.cancel()
        persist()
    }

    fun reset() {
        running.value = false
        ticker?.cancel()
        phase.value = FocusPhase.IDLE
        planned.value = FocusStats.plannedSeconds(mode.value, customFocus.value)
        remaining.value = planned.value
        persist()
    }

    private fun onPhaseComplete() {
        running.value = false
        ticker?.cancel()
        if (phase.value == FocusPhase.FOCUS) {
            val ended = System.currentTimeMillis()
            viewModelScope.launch {
                repo.logFocusSession(
                    FocusSession(
                        startedAtMillis = startedAt,
                        endedAtMillis = ended,
                        plannedSeconds = planned.value,
                        actualSeconds = planned.value,
                        mode = mode.value,
                        completed = true,
                        linkedHabitId = linkedHabit.value,
                    ),
                )
            }
            NotificationHelper.showFocusComplete(
                getApplication(),
                "Focus complete",
                "Nice work. Take a short break.",
            )
            phase.value = FocusPhase.BREAK
            planned.value = FocusStats.breakSeconds(mode.value, customBreak.value)
            remaining.value = planned.value
        } else {
            NotificationHelper.showFocusComplete(
                getApplication(),
                "Break over",
                "Ready for another focused block?",
            )
            phase.value = FocusPhase.IDLE
            planned.value = FocusStats.plannedSeconds(mode.value, customFocus.value)
            remaining.value = planned.value
        }
        persist()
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
