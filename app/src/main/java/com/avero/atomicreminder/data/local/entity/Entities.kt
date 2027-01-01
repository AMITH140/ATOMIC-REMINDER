package com.avero.atomicreminder.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val daysMask: Int,
    val reminderMinutes: Int?,
    val cueNote: String,
    val createdEpochDay: Long,
    val archived: Boolean = false,
)

@Entity(
    tableName = "habit_check_ins",
    indices = [Index(value = ["habitId", "epochDay"], unique = true)],
)
data class HabitCheckInEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val epochDay: Long,
    val completedAtMillis: Long,
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val notes: String,
    val priority: String,
    val dueAtMillis: Long,
    val recurrence: String,
    val daysMask: Int,
    val completed: Boolean,
    val snoozedUntilMillis: Long?,
    val createdAtMillis: Long,
    val lastFiredDueMillis: Long? = null,
)

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val endedAtMillis: Long,
    val plannedSeconds: Int,
    val actualSeconds: Int,
    val mode: String,
    val completed: Boolean,
    val linkedHabitId: Long?,
)
