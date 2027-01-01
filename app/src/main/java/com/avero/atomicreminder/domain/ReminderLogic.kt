package com.avero.atomicreminder.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

object ReminderLogic {
    const val DEFAULT_SNOOZE_MINUTES = 10

    fun snooze(nowMillis: Long, minutes: Int = DEFAULT_SNOOZE_MINUTES): Long =
        nowMillis + minutes * 60_000L

    fun complete(
        reminder: Reminder,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Reminder {
        if (reminder.recurrence == Recurrence.NONE) {
            return reminder.copy(completed = true, snoozedUntilMillis = null, lastFiredDueMillis = null)
        }
        val next = nextOccurrenceAfter(reminder, nowMillis, zoneId)
            ?: return reminder.copy(completed = true, snoozedUntilMillis = null, lastFiredDueMillis = null)
        return reminder.copy(
            dueAtMillis = next,
            completed = false,
            snoozedUntilMillis = null,
            lastFiredDueMillis = null,
        )
    }

    fun rolloverIfNeeded(
        reminder: Reminder,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Reminder {
        if (reminder.completed && reminder.recurrence == Recurrence.NONE) return reminder
        val effective = ScheduleMath.effectiveDueMillis(reminder)
        if (effective >= nowMillis) return reminder
        if (reminder.recurrence == Recurrence.NONE) return reminder
        val next = nextOccurrenceAfter(reminder, nowMillis, zoneId) ?: return reminder
        return reminder.copy(
            dueAtMillis = next,
            snoozedUntilMillis = null,
            completed = false,
            lastFiredDueMillis = null,
        )
    }

    fun nextOccurrenceAfter(
        reminder: Reminder,
        afterMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        val zone = zoneId
        val original = Instant.ofEpochMilli(reminder.dueAtMillis).atZone(zone)
        val time: LocalTime = original.toLocalTime()
        var date = Instant.ofEpochMilli(afterMillis).atZone(zone).toLocalDate()
        val afterTime = Instant.ofEpochMilli(afterMillis).atZone(zone).toLocalTime()
        if (!afterTime.isBefore(time)) {
            date = date.plusDays(1)
        }
        repeat(16) {
            if (occursOnDate(reminder, date, original.toLocalDate())) {
                return date.atTime(time).atZone(zone).toInstant().toEpochMilli()
            }
            date = date.plusDays(1)
        }
        return null
    }

    fun isDueTodayOrOverdue(
        reminder: Reminder,
        today: LocalDate,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (reminder.completed && reminder.recurrence == Recurrence.NONE) return false
        val due = ScheduleMath.effectiveDueMillis(reminder)
        val dueDate = ScheduleMath.millisToDate(due, zoneId)
        if (dueDate.isBefore(today) && reminder.recurrence == Recurrence.NONE) return true
        if (dueDate == today) return true
        return reminder.recurrence != Recurrence.NONE &&
            ScheduleMath.reminderOccursOn(reminder, today, zoneId) &&
            due <= nowMillis + 24 * 60 * 60 * 1000L
    }

    private fun occursOnDate(reminder: Reminder, date: LocalDate, startDate: LocalDate): Boolean {
        if (date.isBefore(startDate)) return false
        return when (reminder.recurrence) {
            Recurrence.NONE -> date == startDate
            Recurrence.DAILY -> true
            Recurrence.WEEKDAYS -> date.dayOfWeek.value <= 5
            Recurrence.WEEKLY -> date.dayOfWeek == startDate.dayOfWeek
            Recurrence.CUSTOM -> ScheduleMath.matchesDays(reminder.daysMask, date)
        }
    }
}
