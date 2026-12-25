package com.avero.atomicreminder.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ScheduleMathTest {
    private val monday = LocalDate.of(2026, 3, 16)
    private val saturday = LocalDate.of(2026, 3, 21)

    @Test
    fun weekdayMaskMatchesMondayAndRejectsSaturday() {
        assertTrue(ScheduleMath.matchesDays(Weekdays.WEEKDAYS, monday))
        assertFalse(ScheduleMath.matchesDays(Weekdays.WEEKDAYS, saturday))
    }

    @Test
    fun customDaysMatchSelectedIsoBits() {
        val mask = Weekdays.bitForIsoDay(1) or Weekdays.bitForIsoDay(3)
        assertTrue(ScheduleMath.matchesDays(mask, monday))
        assertFalse(ScheduleMath.matchesDays(mask, monday.plusDays(1)))
        assertTrue(ScheduleMath.matchesDays(mask, monday.plusDays(2)))
    }

    @Test
    fun habitIsNotScheduledBeforeCreationOrWhenArchived() {
        val habit = Habit(
            id = 1,
            title = "Walk",
            category = "Health",
            daysMask = Weekdays.ALL,
            createdEpochDay = monday.toEpochDay(),
        )
        assertFalse(ScheduleMath.isHabitScheduledOn(habit, monday.minusDays(1)))
        assertTrue(ScheduleMath.isHabitScheduledOn(habit, monday))
        assertFalse(ScheduleMath.isHabitScheduledOn(habit.copy(archived = true), monday))
    }

    @Test
    fun customReminderOccursOnlyOnSelectedDays() {
        val due = saturday.minusDays(5).atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val reminder = Reminder(
            id = 4,
            title = "Standup",
            category = "Work",
            dueAtMillis = due,
            recurrence = Recurrence.CUSTOM,
            daysMask = Weekdays.WEEKDAYS,
            createdAtMillis = due,
        )
        assertTrue(ScheduleMath.reminderOccursOn(reminder, monday, ZoneOffset.UTC))
        assertFalse(ScheduleMath.reminderOccursOn(reminder, saturday, ZoneOffset.UTC))
    }
}
