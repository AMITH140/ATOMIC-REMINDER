package com.avero.atomicreminder.ui.stats

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.FocusStats
import com.avero.atomicreminder.domain.FocusSummary
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.HabitStreaks
import com.avero.atomicreminder.domain.ScheduleMath
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class HabitStat(
    val habit: Habit,
    val current: Int,
    val longest: Int,
)

data class HeatCell(
    val date: LocalDate,
    val rate: Float,
    val scheduled: Boolean,
)

data class StatsUiState(
    val habitStats: List<HabitStat> = emptyList(),
    val heatmap: List<HeatCell> = emptyList(),
    val monthLabel: String = "",
    val todayRate: Float = 0f,
    val focus: FocusSummary = FocusSummary(0, 0, 0, 0),
)

class StatsViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = (application as AtomicReminderApplication).container.repository
    private val today = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.launch {
            while (true) {
                today.value = LocalDate.now()
                delay(30_000)
            }
        }
    }

    val uiState: StateFlow<StatsUiState> = combine(
        repo.observeHabits(),
        repo.observeCheckIns(),
        repo.observeFocusSessions(),
        today,
    ) { habits, checkIns, sessions, today ->
        val month = YearMonth.from(today)
        val stats = habits.map { habit ->
            val days = checkIns.filter { it.habitId == habit.id }.map { it.epochDay }.toSet()
            val streaks = HabitStreaks.calculate(habit, days, today)
            HabitStat(habit, streaks.current, streaks.longest)
        }
        val heatmap = (1..month.lengthOfMonth()).map { day ->
            val date = month.atDay(day)
            val scheduled = habits.filter { ScheduleMath.isHabitScheduledOn(it, date) }
            val doneIds = checkIns.filter { it.epochDay == date.toEpochDay() }.map { it.habitId }.toSet()
            HeatCell(
                date = date,
                rate = HabitStreaks.dailyCompletionRate(habits, doneIds, date),
                scheduled = scheduled.isNotEmpty() && !date.isAfter(today),
            )
        }
        val todayDone = checkIns.filter { it.epochDay == today.toEpochDay() }.map { it.habitId }.toSet()
        StatsUiState(
            habitStats = stats,
            heatmap = heatmap,
            monthLabel = month.month.name.lowercase().replaceFirstChar { it.titlecase() } + " ${month.year}",
            todayRate = HabitStreaks.dailyCompletionRate(habits, todayDone, today),
            focus = FocusStats.summarize(sessions, today),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())
}
