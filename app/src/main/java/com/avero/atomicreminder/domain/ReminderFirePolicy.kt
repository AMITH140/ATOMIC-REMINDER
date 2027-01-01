package com.avero.atomicreminder.domain

object ReminderFirePolicy {
    fun shouldFire(reminder: Reminder, nowMillis: Long): Boolean {
        if (reminder.completed && reminder.recurrence == Recurrence.NONE) return false
        val due = ScheduleMath.effectiveDueMillis(reminder)
        if (due > nowMillis) return false
        return reminder.lastFiredDueMillis != due
    }

    fun shouldScheduleImmediate(reminder: Reminder, nowMillis: Long): Boolean =
        shouldFire(reminder, nowMillis)
}
