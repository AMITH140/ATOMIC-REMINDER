package com.avero.atomicreminder.domain

enum class Recurrence {
    NONE,
    DAILY,
    WEEKDAYS,
    WEEKLY,
    CUSTOM,
}

enum class Priority {
    LOW,
    NORMAL,
    HIGH,
}

enum class FocusMode {
    POMODORO,
    DEEP_WORK,
    CUSTOM,
}

enum class FocusPhase {
    IDLE,
    FOCUS,
    BREAK,
}

object Weekdays {
    const val ALL: Int = 0b1111111
    const val WEEKDAYS: Int = 0b0011111
    const val WEEKENDS: Int = 0b1100000

    val LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun bitForIsoDay(isoDay: Int): Int {
        require(isoDay in 1..7) { "ISO day must be 1..7" }
        return 1 shl (isoDay - 1)
    }

    fun isScheduled(mask: Int, isoDay: Int): Boolean = mask and bitForIsoDay(isoDay) != 0

    fun toggle(mask: Int, isoDay: Int): Int = mask xor bitForIsoDay(isoDay)

    fun fromRecurrence(recurrence: Recurrence, customMask: Int): Int = when (recurrence) {
        Recurrence.NONE -> 0
        Recurrence.DAILY -> ALL
        Recurrence.WEEKDAYS -> WEEKDAYS
        Recurrence.WEEKLY -> customMask.takeIf { it != 0 } ?: ALL
        Recurrence.CUSTOM -> customMask
    }
}

data class Habit(
    val id: Long = 0,
    val title: String,
    val category: String,
    val daysMask: Int = Weekdays.ALL,
    val reminderMinutes: Int? = null,
    val cueNote: String = "",
    val createdEpochDay: Long,
    val archived: Boolean = false,
)

data class HabitCheckIn(
    val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val completedAtMillis: Long,
)

data class Reminder(
    val id: Long = 0,
    val title: String,
    val category: String,
    val notes: String = "",
    val priority: Priority = Priority.NORMAL,
    val dueAtMillis: Long,
    val recurrence: Recurrence = Recurrence.NONE,
    val daysMask: Int = 0,
    val completed: Boolean = false,
    val snoozedUntilMillis: Long? = null,
    val createdAtMillis: Long,
    val lastFiredDueMillis: Long? = null,
)

data class FocusSession(
    val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val plannedSeconds: Int,
    val actualSeconds: Int,
    val mode: FocusMode,
    val completed: Boolean,
    val linkedHabitId: Long? = null,
)

object Categories {
    val ALL = listOf("Health", "Work", "Mind", "Home", "Fitness", "Other")
}
