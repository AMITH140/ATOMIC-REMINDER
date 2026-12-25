package com.avero.atomicreminder.domain

import java.time.LocalDate

data class StreakResult(
    val current: Int,
    val longest: Int,
)

object HabitStreaks {
    fun calculate(
        habit: Habit,
        completedEpochDays: Set<Long>,
        today: LocalDate,
    ): StreakResult {
        val current = currentStreak(habit, completedEpochDays, today)
        val longest = longestStreak(habit, completedEpochDays, today)
        return StreakResult(current = current, longest = maxOf(current, longest))
    }

    fun currentStreak(
        habit: Habit,
        completedEpochDays: Set<Long>,
        today: LocalDate,
    ): Int {
        var cursor = today
        val todayScheduled = ScheduleMath.isHabitScheduledOn(habit, today)
        val todayDone = today.toEpochDay() in completedEpochDays
        if (!todayScheduled || !todayDone) {
            cursor = previousScheduledOnOrBefore(habit, today.minusDays(1)) ?: return 0
        }
        var streak = 0
        while (ScheduleMath.isHabitScheduledOn(habit, cursor)) {
            if (cursor.toEpochDay() !in completedEpochDays) break
            streak += 1
            cursor = cursor.minusDays(1)
            while (!ScheduleMath.isHabitScheduledOn(habit, cursor) &&
                cursor.toEpochDay() >= habit.createdEpochDay
            ) {
                cursor = cursor.minusDays(1)
            }
        }
        return streak
    }

    fun longestStreak(
        habit: Habit,
        completedEpochDays: Set<Long>,
        today: LocalDate,
    ): Int {
        if (completedEpochDays.isEmpty()) return 0
        var cursor = LocalDate.ofEpochDay(habit.createdEpochDay)
        var longest = 0
        var running = 0
        while (!cursor.isAfter(today)) {
            if (ScheduleMath.isHabitScheduledOn(habit, cursor)) {
                if (cursor.toEpochDay() in completedEpochDays) {
                    running += 1
                    longest = maxOf(longest, running)
                } else if (cursor != today) {
                    running = 0
                }
            }
            cursor = cursor.plusDays(1)
        }
        return longest
    }

    fun dailyCompletionRate(
        habits: List<Habit>,
        completedHabitIds: Set<Long>,
        date: LocalDate,
    ): Float {
        val scheduled = habits.filter { ScheduleMath.isHabitScheduledOn(it, date) }
        if (scheduled.isEmpty()) return 0f
        val done = scheduled.count { it.id in completedHabitIds }
        return done.toFloat() / scheduled.size.toFloat()
    }

    private fun previousScheduledOnOrBefore(habit: Habit, date: LocalDate): LocalDate? {
        var cursor = date
        repeat(21) {
            if (ScheduleMath.isHabitScheduledOn(habit, cursor)) return cursor
            cursor = cursor.minusDays(1)
        }
        return null
    }
}
