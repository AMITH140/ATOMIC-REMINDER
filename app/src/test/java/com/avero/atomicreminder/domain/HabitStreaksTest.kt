package com.avero.atomicreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class HabitStreaksTest {
    private val monday = LocalDate.of(2026, 3, 16) // Monday
    private val habit = Habit(
        id = 1,
        title = "Read",
        category = "Mind",
        daysMask = Weekdays.ALL,
        createdEpochDay = monday.minusDays(20).toEpochDay(),
    )

    @Test
    fun currentStreakCountsConsecutiveCompletedDaysIncludingToday() {
        val completed = setOf(
            monday.toEpochDay(),
            monday.minusDays(1).toEpochDay(),
            monday.minusDays(2).toEpochDay(),
        )
        assertEquals(3, HabitStreaks.currentStreak(habit, completed, monday))
    }

    @Test
    fun currentStreakHoldsIfTodayIsStillOpen() {
        val completed = setOf(
            monday.minusDays(1).toEpochDay(),
            monday.minusDays(2).toEpochDay(),
        )
        assertEquals(2, HabitStreaks.currentStreak(habit, completed, monday))
    }

    @Test
    fun weekdayHabitSkipsWeekendWithoutBreakingStreak() {
        val weekdayHabit = habit.copy(daysMask = Weekdays.WEEKDAYS)
        val friday = LocalDate.of(2026, 3, 13)
        val mondayAfter = LocalDate.of(2026, 3, 16)
        val completed = setOf(
            friday.toEpochDay(),
            friday.minusDays(1).toEpochDay(),
            mondayAfter.toEpochDay(),
        )
        assertEquals(3, HabitStreaks.currentStreak(weekdayHabit, completed, mondayAfter))
    }

    @Test
    fun longestStreakIgnoresGapsAndTodayMiss() {
        val completed = setOf(
            monday.minusDays(6).toEpochDay(),
            monday.minusDays(5).toEpochDay(),
            monday.minusDays(4).toEpochDay(),
            monday.minusDays(2).toEpochDay(),
            monday.minusDays(1).toEpochDay(),
        )
        val result = HabitStreaks.calculate(habit, completed, monday)
        assertEquals(2, result.current)
        assertEquals(3, result.longest)
    }

    @Test
    fun dailyCompletionRateUsesOnlyScheduledHabits() {
        val weekendOnly = habit.copy(id = 2, daysMask = Weekdays.WEEKENDS)
        val rate = HabitStreaks.dailyCompletionRate(
            habits = listOf(habit, weekendOnly),
            completedHabitIds = setOf(1),
            date = monday,
        )
        assertEquals(1f, rate)
    }
}
