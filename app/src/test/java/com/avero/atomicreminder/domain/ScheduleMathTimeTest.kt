package com.avero.atomicreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class ScheduleMathTimeTest {
    @Test
    fun midnightBoundaryUsesTheLocalZone() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val utc = ZoneOffset.UTC
        val justAfterTokyoMidnight = LocalDateTime.of(2026, 3, 17, 0, 30).atZone(tokyo).toInstant().toEpochMilli()
        assertEquals(LocalDate.of(2026, 3, 17), ScheduleMath.millisToDate(justAfterTokyoMidnight, tokyo))
        assertEquals(LocalDate.of(2026, 3, 16), ScheduleMath.millisToDate(justAfterTokyoMidnight, utc))
    }

    @Test
    fun nextHabitReminderRollsToTomorrowAfterTodaysCue() {
        val zone = ZoneOffset.UTC
        val habit = Habit(
            id = 1,
            title = "Walk",
            category = "Health",
            daysMask = Weekdays.ALL,
            reminderMinutes = 8 * 60,
            createdEpochDay = LocalDate.of(2026, 3, 1).toEpochDay(),
        )
        val afterCue = LocalDateTime.of(2026, 3, 16, 8, 1).toInstant(zone).toEpochMilli()
        val next = ScheduleMath.nextHabitReminderMillis(habit, afterCue, zone)
        val expected = LocalDateTime.of(2026, 3, 17, 8, 0).toInstant(zone).toEpochMilli()
        assertEquals(expected, next)
    }

    @Test
    fun weekdayHabitSkipsWeekendWhenFindingNextCue() {
        val zone = ZoneOffset.UTC
        val habit = Habit(
            id = 2,
            title = "Standup",
            category = "Work",
            daysMask = Weekdays.WEEKDAYS,
            reminderMinutes = 9 * 60,
            createdEpochDay = LocalDate.of(2026, 3, 1).toEpochDay(),
        )
        val fridayAfterCue = LocalDateTime.of(2026, 3, 20, 10, 0).toInstant(zone).toEpochMilli()
        val next = ScheduleMath.nextHabitReminderMillis(habit, fridayAfterCue, zone)
        val monday = LocalDateTime.of(2026, 3, 23, 9, 0).toInstant(zone).toEpochMilli()
        assertEquals(monday, next)
    }

    @Test
    fun dstSpringForwardStillProducesAValidInstant() {
        val newYork = ZoneId.of("America/New_York")
        val date = LocalDate.of(2026, 3, 8)
        val millis = ScheduleMath.atTime(date, 3 * 60, newYork)
        assertEquals(date, ScheduleMath.millisToDate(millis, newYork))
        assertTrue(millis > 0)
    }

    @Test
    fun reminderDoesNotOccurBeforeItsDueDate() {
        val zone = ZoneOffset.UTC
        val due = LocalDateTime.of(2026, 3, 16, 9, 0).toInstant(zone).toEpochMilli()
        val reminder = Reminder(
            id = 3,
            title = "Pay rent",
            category = "Home",
            dueAtMillis = due,
            recurrence = Recurrence.DAILY,
            createdAtMillis = due,
        )
        assertFalse(ScheduleMath.reminderOccursOn(reminder, LocalDate.of(2026, 3, 15), zone))
        assertTrue(ScheduleMath.reminderOccursOn(reminder, LocalDate.of(2026, 3, 16), zone))
    }
}
