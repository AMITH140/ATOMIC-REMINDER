package com.avero.atomicreminder.ui.today

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.HabitCheckIn
import com.avero.atomicreminder.domain.HabitStreaks
import com.avero.atomicreminder.domain.Priority
import com.avero.atomicreminder.domain.Recurrence
import com.avero.atomicreminder.domain.Reminder
import com.avero.atomicreminder.domain.ReminderLogic
import com.avero.atomicreminder.domain.ScheduleMath
import com.avero.atomicreminder.domain.Weekdays
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HabitRow(
    val habit: Habit,
    val completed: Boolean,
    val streak: Int,
)

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val habits: List<HabitRow> = emptyList(),
    val reminders: List<Reminder> = emptyList(),
    val completionRate: Float = 0f,
    val allHabits: List<Habit> = emptyList(),
)

class TodayViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AtomicReminderApplication
    private val repo = app.container.repository
    private val scheduler = app.container.scheduler
    private val today = MutableStateFlow(LocalDate.now())

    init {
        viewModelScope.launch {
            while (true) {
                today.value = LocalDate.now()
                delay(30_000)
            }
        }
    }

    val uiState: StateFlow<TodayUiState> = combine(
        repo.observeHabits(),
        repo.observeCheckIns(),
        repo.observeReminders(),
        today,
    ) { habits, checkIns, reminders, today ->
        val todayCheckIns = checkIns.filter { it.epochDay == today.toEpochDay() }.map { it.habitId }.toSet()
        val rows = habits.filter { ScheduleMath.isHabitScheduledOn(it, today) }.map { habit ->
            val completedDays = checkIns.filter { it.habitId == habit.id }.map { it.epochDay }.toSet()
            HabitRow(
                habit = habit,
                completed = habit.id in todayCheckIns,
                streak = HabitStreaks.currentStreak(habit, completedDays, today),
            )
        }
        val dueReminders = reminders.filter {
            ReminderLogic.isDueTodayOrOverdue(it, today, System.currentTimeMillis())
        }
        TodayUiState(
            date = today,
            habits = rows,
            reminders = dueReminders,
            completionRate = HabitStreaks.dailyCompletionRate(habits, todayCheckIns, today),
            allHabits = habits,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun toggleHabit(habitId: Long) {
        viewModelScope.launch {
            repo.toggleCheckIn(habitId, today.value.toEpochDay(), System.currentTimeMillis())
        }
    }

    fun saveHabit(habit: Habit) {
        viewModelScope.launch {
            val id = repo.saveHabit(habit)
            repo.habit(id)?.let { scheduler.scheduleHabit(it) }
        }
    }

    fun deleteHabit(id: Long) {
        viewModelScope.launch {
            scheduler.cancelHabit(id)
            repo.deleteHabit(id)
        }
    }

    fun saveReminder(reminder: Reminder) {
        viewModelScope.launch {
            val id = repo.saveReminder(reminder.copy(lastFiredDueMillis = null, completed = false))
            repo.reminder(id)?.let { scheduler.scheduleReminder(it) }
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            scheduler.cancelReminder(id)
            repo.deleteReminder(id)
        }
    }

    fun completeReminder(id: Long) {
        viewModelScope.launch {
            val updated = repo.completeReminder(id, System.currentTimeMillis())
            scheduler.cancelReminder(id)
            if (updated != null) scheduler.scheduleReminder(updated)
        }
    }

    fun snoozeReminder(id: Long) {
        viewModelScope.launch {
            val minutes = app.container.preferences.settings.first().snoozeMinutes
            val updated = repo.snoozeReminder(id, System.currentTimeMillis(), minutes)
            scheduler.cancelReminder(id)
            if (updated != null) scheduler.scheduleReminder(updated)
        }
    }

    fun newHabit(): Habit = Habit(
        title = "",
        category = "Health",
        daysMask = Weekdays.ALL,
        createdEpochDay = today.value.toEpochDay(),
    )

    fun newReminder(): Reminder = Reminder(
        title = "",
        category = "Work",
        dueAtMillis = System.currentTimeMillis() + 60 * 60 * 1000L,
        recurrence = Recurrence.NONE,
        priority = Priority.NORMAL,
        createdAtMillis = System.currentTimeMillis(),
    )
}
