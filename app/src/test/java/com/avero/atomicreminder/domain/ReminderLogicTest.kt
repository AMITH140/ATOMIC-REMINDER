package com.avero.atomicreminder.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class ReminderLogicTest {
    private val zone = ZoneOffset.UTC
    private val mondayMorning = LocalDateTime.of(2026, 3, 16, 9, 0).toInstant(zone).toEpochMilli()

    @Test
    fun snoozeAddsConfiguredMinutes() {
        assertEquals(mondayMorning + 10 * 60_000L, ReminderLogic.snooze(mondayMorning, 10))
    }

    @Test
    fun completingOneOffMarksCompleted() {
        val reminder = sample(Recurrence.NONE)
        val completed = ReminderLogic.complete(reminder, mondayMorning, zone)
        assertTrue(completed.completed)
        assertNull(completed.snoozedUntilMillis)
    }

    @Test
    fun completingDailyReminderRollsToNextDay() {
        val reminder = sample(Recurrence.DAILY)
        val completed = ReminderLogic.complete(reminder, mondayMorning + 1_000, zone)
        val expected = LocalDateTime.of(2026, 3, 17, 9, 0).toInstant(zone).toEpochMilli()
        assertFalse(completed.completed)
        assertEquals(expected, completed.dueAtMillis)
    }

    @Test
    fun weekdayRolloverSkipsWeekend() {
        val friday = LocalDateTime.of(2026, 3, 20, 9, 0).toInstant(zone).toEpochMilli()
        val reminder = sample(Recurrence.WEEKDAYS).copy(dueAtMillis = friday)
        val next = ReminderLogic.nextOccurrenceAfter(reminder, friday + 1_000, zone)
        val monday = LocalDateTime.of(2026, 3, 23, 9, 0).toInstant(zone).toEpochMilli()
        assertEquals(monday, next)
    }

    @Test
    fun overdueRecurringReminderRollsForward() {
        val reminder = sample(Recurrence.DAILY)
        val later = LocalDateTime.of(2026, 3, 18, 10, 0).toInstant(zone).toEpochMilli()
        val rolled = ReminderLogic.rolloverIfNeeded(reminder, later, zone)
        val expected = LocalDateTime.of(2026, 3, 19, 9, 0).toInstant(zone).toEpochMilli()
        assertEquals(expected, rolled.dueAtMillis)
        assertNull(rolled.snoozedUntilMillis)
    }

    private fun sample(recurrence: Recurrence) = Reminder(
        id = 7,
        title = "Stretch",
        category = "Health",
        dueAtMillis = mondayMorning,
        recurrence = recurrence,
        daysMask = Weekdays.ALL,
        createdAtMillis = mondayMorning,
    )
}
