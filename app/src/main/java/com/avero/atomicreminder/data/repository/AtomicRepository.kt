package com.avero.atomicreminder.data.repository

import androidx.room.withTransaction
import com.avero.atomicreminder.data.backup.BackupCheckIn
import com.avero.atomicreminder.data.backup.BackupCodec
import com.avero.atomicreminder.data.backup.BackupFocusSession
import com.avero.atomicreminder.data.backup.BackupHabit
import com.avero.atomicreminder.data.backup.BackupPayload
import com.avero.atomicreminder.data.backup.BackupReminder
import com.avero.atomicreminder.data.local.AtomicDatabase
import com.avero.atomicreminder.data.local.entity.FocusSessionEntity
import com.avero.atomicreminder.data.local.entity.HabitCheckInEntity
import com.avero.atomicreminder.data.local.entity.HabitEntity
import com.avero.atomicreminder.data.local.entity.ReminderEntity
import com.avero.atomicreminder.data.local.toDomain
import com.avero.atomicreminder.data.local.toEntity
import com.avero.atomicreminder.domain.FocusSession
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.HabitCheckIn
import com.avero.atomicreminder.domain.Reminder
import com.avero.atomicreminder.domain.ReminderLogic
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AtomicRepository(private val db: AtomicDatabase) {
    fun observeHabits(): Flow<List<Habit>> = db.habitDao().observeActive().map { list -> list.map { it.toDomain() } }
    fun observeCheckIns(): Flow<List<HabitCheckIn>> = db.checkInDao().observeAll().map { list -> list.map { it.toDomain() } }
    fun observeReminders(): Flow<List<Reminder>> = db.reminderDao().observeAll().map { list -> list.map { it.toDomain() } }
    fun observeFocusSessions(): Flow<List<FocusSession>> =
        db.focusSessionDao().observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun habits(): List<Habit> = db.habitDao().getAll().map { it.toDomain() }
    suspend fun reminders(): List<Reminder> = db.reminderDao().getAll().map { it.toDomain() }
    suspend fun habit(id: Long): Habit? = db.habitDao().getById(id)?.toDomain()
    suspend fun reminder(id: Long): Reminder? = db.reminderDao().getById(id)?.toDomain()

    suspend fun saveHabit(habit: Habit): Long {
        return if (habit.id == 0L) {
            db.habitDao().insert(habit.toEntity())
        } else {
            db.habitDao().update(habit.toEntity())
            habit.id
        }
    }

    suspend fun deleteHabit(id: Long) {
        db.checkInDao().deleteForHabit(id)
        db.habitDao().delete(id)
    }

    suspend fun isHabitCheckedIn(habitId: Long, epochDay: Long): Boolean =
        db.checkInDao().get(habitId, epochDay) != null

    suspend fun toggleCheckIn(habitId: Long, epochDay: Long, nowMillis: Long) {
        val existing = db.checkInDao().get(habitId, epochDay)
        if (existing != null) {
            db.checkInDao().delete(habitId, epochDay)
        } else {
            db.checkInDao().upsert(
                HabitCheckInEntity(
                    habitId = habitId,
                    epochDay = epochDay,
                    completedAtMillis = nowMillis,
                ),
            )
        }
    }

    suspend fun saveReminder(reminder: Reminder): Long {
        return if (reminder.id == 0L) {
            db.reminderDao().insert(reminder.toEntity())
        } else {
            db.reminderDao().update(reminder.toEntity())
            reminder.id
        }
    }

    suspend fun deleteReminder(id: Long) {
        db.reminderDao().delete(id)
    }

    suspend fun completeReminder(id: Long, nowMillis: Long): Reminder? {
        val current = reminder(id) ?: return null
        val updated = ReminderLogic.complete(current, nowMillis)
        db.reminderDao().update(updated.toEntity())
        return updated
    }

    suspend fun snoozeReminder(id: Long, nowMillis: Long, minutes: Int): Reminder? {
        val current = reminder(id) ?: return null
        val updated = current.copy(
            snoozedUntilMillis = ReminderLogic.snooze(nowMillis, minutes),
            completed = false,
            lastFiredDueMillis = null,
        )
        db.reminderDao().update(updated.toEntity())
        return updated
    }

    suspend fun markReminderFired(id: Long, dueMillis: Long) {
        val current = reminder(id) ?: return
        db.reminderDao().update(current.copy(lastFiredDueMillis = dueMillis).toEntity())
    }

    suspend fun rolloverReminders(nowMillis: Long) {
        reminders().forEach { reminder ->
            val rolled = ReminderLogic.rolloverIfNeeded(reminder, nowMillis)
            if (rolled != reminder) {
                db.reminderDao().update(rolled.toEntity())
            }
        }
    }

    suspend fun logFocusSession(session: FocusSession) {
        db.focusSessionDao().insert(session.toEntity())
    }

    suspend fun exportJson(nowMillis: Long): String {
        val payload = BackupPayload(
            exportedAtMillis = nowMillis,
            habits = db.habitDao().getAll().map {
                BackupHabit(it.id, it.title, it.category, it.daysMask, it.reminderMinutes, it.cueNote, it.createdEpochDay, it.archived)
            },
            checkIns = db.checkInDao().getAll().map { BackupCheckIn(it.habitId, it.epochDay, it.completedAtMillis) },
            reminders = db.reminderDao().getAll().map {
                BackupReminder(
                    it.id, it.title, it.category, it.notes, it.priority, it.dueAtMillis, it.recurrence,
                    it.daysMask, it.completed, it.snoozedUntilMillis, it.createdAtMillis, it.lastFiredDueMillis,
                )
            },
            focusSessions = db.focusSessionDao().getAll().map {
                BackupFocusSession(
                    it.startedAtMillis, it.endedAtMillis, it.plannedSeconds, it.actualSeconds,
                    it.mode, it.completed, it.linkedHabitId,
                )
            },
        )
        return BackupCodec.encode(payload)
    }

    suspend fun importJson(raw: String) {
        val payload = BackupCodec.decode(raw)
        db.withTransaction {
            db.habitDao().deleteAll()
            db.checkInDao().deleteAll()
            db.reminderDao().deleteAll()
            db.focusSessionDao().deleteAll()
            payload.habits.forEach {
                db.habitDao().insert(
                    HabitEntity(it.id, it.title, it.category, it.daysMask, it.reminderMinutes, it.cueNote, it.createdEpochDay, it.archived),
                )
            }
            payload.checkIns.forEach {
                db.checkInDao().upsert(HabitCheckInEntity(habitId = it.habitId, epochDay = it.epochDay, completedAtMillis = it.completedAtMillis))
            }
            payload.reminders.forEach {
                db.reminderDao().insert(
                    ReminderEntity(
                        it.id, it.title, it.category, it.notes, it.priority, it.dueAtMillis, it.recurrence,
                        it.daysMask, it.completed, it.snoozedUntilMillis, it.createdAtMillis, it.lastFiredDueMillis,
                    ),
                )
            }
            payload.focusSessions.forEach {
                db.focusSessionDao().insert(
                    FocusSessionEntity(
                        startedAtMillis = it.startedAtMillis,
                        endedAtMillis = it.endedAtMillis,
                        plannedSeconds = it.plannedSeconds,
                        actualSeconds = it.actualSeconds,
                        mode = it.mode,
                        completed = it.completed,
                        linkedHabitId = it.linkedHabitId,
                    ),
                )
            }
        }
    }
}
