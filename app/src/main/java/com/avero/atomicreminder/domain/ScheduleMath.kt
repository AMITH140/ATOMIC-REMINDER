package com.avero.atomicreminder.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ScheduleMath {
    fun isHabitScheduledOn(habit: Habit, date: LocalDate): Boolean {
        if (habit.archived) return false
        if (date.toEpochDay() < habit.createdEpochDay) return false
        return Weekdays.isScheduled(habit.daysMask, date.dayOfWeek.value)
    }

    fun matchesDays(mask: Int, date: LocalDate): Boolean =
        Weekdays.isScheduled(mask, date.dayOfWeek.value)

    fun reminderOccursOn(reminder: Reminder, date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        if (reminder.completed && reminder.recurrence == Recurrence.NONE) return false
        val dueDate = millisToDate(effectiveDueMillis(reminder), zoneId)
        return when (reminder.recurrence) {
            Recurrence.NONE -> dueDate == date
            Recurrence.DAILY -> !date.isBefore(dueDate)
            Recurrence.WEEKDAYS -> !date.isBefore(dueDate) && date.dayOfWeek.value <= 5
            Recurrence.WEEKLY -> !date.isBefore(dueDate) && date.dayOfWeek == dueDate.dayOfWeek
            Recurrence.CUSTOM -> !date.isBefore(dueDate) && matchesDays(reminder.daysMask, date)
        }
    }

    fun effectiveDueMillis(reminder: Reminder): Long =
        reminder.snoozedUntilMillis ?: reminder.dueAtMillis

    fun millisToDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        java.time.Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun atTime(date: LocalDate, minutesFromMidnight: Int, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val time = LocalTime.of(minutesFromMidnight / 60, minutesFromMidnight % 60)
        return LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
    }

    fun nextHabitReminderMillis(
        habit: Habit,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val minutes = habit.reminderMinutes ?: return null
        if (habit.archived) return null
        val now = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        var date = now.toLocalDate()
        repeat(8) {
            if (isHabitScheduledOn(habit, date)) {
                val trigger = atTime(date, minutes, zoneId)
                if (trigger > nowMillis) return trigger
            }
            date = date.plusDays(1)
        }
        return null
    }

    fun previousScheduledDate(mask: Int, date: LocalDate): LocalDate? {
        var cursor = date.minusDays(1)
        repeat(14) {
            if (matchesDays(mask, cursor)) return cursor
            cursor = cursor.minusDays(1)
        }
        return null
    }

    fun isoDay(day: DayOfWeek): Int = day.value
}
