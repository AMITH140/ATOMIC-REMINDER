package com.avero.atomicreminder.data.local

import com.avero.atomicreminder.data.local.entity.FocusSessionEntity
import com.avero.atomicreminder.data.local.entity.HabitCheckInEntity
import com.avero.atomicreminder.data.local.entity.HabitEntity
import com.avero.atomicreminder.data.local.entity.ReminderEntity
import com.avero.atomicreminder.domain.FocusMode
import com.avero.atomicreminder.domain.FocusSession
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.HabitCheckIn
import com.avero.atomicreminder.domain.Priority
import com.avero.atomicreminder.domain.Recurrence
import com.avero.atomicreminder.domain.Reminder

fun HabitEntity.toDomain() = Habit(
    id = id,
    title = title,
    category = category,
    daysMask = daysMask,
    reminderMinutes = reminderMinutes,
    cueNote = cueNote,
    createdEpochDay = createdEpochDay,
    archived = archived,
)

fun Habit.toEntity() = HabitEntity(
    id = id,
    title = title,
    category = category,
    daysMask = daysMask,
    reminderMinutes = reminderMinutes,
    cueNote = cueNote,
    createdEpochDay = createdEpochDay,
    archived = archived,
)

fun HabitCheckInEntity.toDomain() = HabitCheckIn(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    completedAtMillis = completedAtMillis,
)

fun ReminderEntity.toDomain() = Reminder(
    id = id,
    title = title,
    category = category,
    notes = notes,
    priority = runCatching { Priority.valueOf(priority) }.getOrDefault(Priority.NORMAL),
    dueAtMillis = dueAtMillis,
    recurrence = runCatching { Recurrence.valueOf(recurrence) }.getOrDefault(Recurrence.NONE),
    daysMask = daysMask,
    completed = completed,
    snoozedUntilMillis = snoozedUntilMillis,
    createdAtMillis = createdAtMillis,
    lastFiredDueMillis = lastFiredDueMillis,
)

fun Reminder.toEntity() = ReminderEntity(
    id = id,
    title = title,
    category = category,
    notes = notes,
    priority = priority.name,
    dueAtMillis = dueAtMillis,
    recurrence = recurrence.name,
    daysMask = daysMask,
    completed = completed,
    snoozedUntilMillis = snoozedUntilMillis,
    createdAtMillis = createdAtMillis,
    lastFiredDueMillis = lastFiredDueMillis,
)

fun FocusSessionEntity.toDomain() = FocusSession(
    id = id,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    plannedSeconds = plannedSeconds,
    actualSeconds = actualSeconds,
    mode = runCatching { FocusMode.valueOf(mode) }.getOrDefault(FocusMode.POMODORO),
    completed = completed,
    linkedHabitId = linkedHabitId,
)

fun FocusSession.toEntity() = FocusSessionEntity(
    id = id,
    startedAtMillis = startedAtMillis,
    endedAtMillis = endedAtMillis,
    plannedSeconds = plannedSeconds,
    actualSeconds = actualSeconds,
    mode = mode.name,
    completed = completed,
    linkedHabitId = linkedHabitId,
)
