package com.avero.atomicreminder.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val version: Int = 1,
    val exportedAtMillis: Long,
    val habits: List<BackupHabit>,
    val checkIns: List<BackupCheckIn>,
    val reminders: List<BackupReminder>,
    val focusSessions: List<BackupFocusSession>,
)

@Serializable
data class BackupHabit(
    val id: Long,
    val title: String,
    val category: String,
    val daysMask: Int,
    val reminderMinutes: Int? = null,
    val cueNote: String = "",
    val createdEpochDay: Long,
    val archived: Boolean = false,
)

@Serializable
data class BackupCheckIn(
    val habitId: Long,
    val epochDay: Long,
    val completedAtMillis: Long,
)

@Serializable
data class BackupReminder(
    val id: Long,
    val title: String,
    val category: String,
    val notes: String = "",
    val priority: String,
    val dueAtMillis: Long,
    val recurrence: String,
    val daysMask: Int,
    val completed: Boolean,
    val snoozedUntilMillis: Long? = null,
    val createdAtMillis: Long,
    val lastFiredDueMillis: Long? = null,
)

@Serializable
data class BackupFocusSession(
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val plannedSeconds: Int,
    val actualSeconds: Int,
    val mode: String,
    val completed: Boolean,
    val linkedHabitId: Long? = null,
)
