package com.avero.atomicreminder.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.ScheduleMath

class ReminderFireWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kind = inputData.getString(NotificationHelper.EXTRA_KIND) ?: return Result.success()
        val id = inputData.getLong("id", -1L)
        if (id < 0) return Result.success()
        ReminderDispatcher.fire(applicationContext, kind, id)
        return Result.success()
    }
}

class ReminderWatchdogWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as AtomicReminderApplication
        val now = System.currentTimeMillis()
        app.container.repository.rolloverReminders(now)
        app.container.repository.reminders().forEach { reminder ->
            val due = ScheduleMath.effectiveDueMillis(reminder)
            if (!reminder.completed && due <= now) {
                ReminderDispatcher.fire(applicationContext, NotificationHelper.KIND_REMINDER, reminder.id)
            } else {
                app.container.scheduler.scheduleReminder(reminder)
            }
        }
        app.container.repository.habits().forEach { app.container.scheduler.scheduleHabit(it) }
        return Result.success()
    }
}
