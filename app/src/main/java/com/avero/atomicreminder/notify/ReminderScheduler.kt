package com.avero.atomicreminder.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.Habit
import com.avero.atomicreminder.domain.Reminder
import com.avero.atomicreminder.domain.ScheduleMath
import java.util.concurrent.TimeUnit

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun scheduleReminder(reminder: Reminder) {
        cancelReminder(reminder.id)
        if (reminder.completed && reminder.recurrence.name == "NONE") return
        val triggerAt = ScheduleMath.effectiveDueMillis(reminder)
        if (triggerAt <= System.currentTimeMillis()) {
            enqueueImmediate(NotificationHelper.KIND_REMINDER, reminder.id)
            return
        }
        scheduleAlarm(
            requestCode = reminderRequest(reminder.id),
            triggerAt = triggerAt,
            kind = NotificationHelper.KIND_REMINDER,
            id = reminder.id,
        )
    }

    fun scheduleHabit(habit: Habit) {
        cancelHabit(habit.id)
        val triggerAt = ScheduleMath.nextHabitReminderMillis(habit, System.currentTimeMillis()) ?: return
        scheduleAlarm(
            requestCode = habitRequest(habit.id),
            triggerAt = triggerAt,
            kind = NotificationHelper.KIND_HABIT,
            id = habit.id,
        )
    }

    fun cancelReminder(id: Long) {
        alarmManager.cancel(pending(reminderRequest(id), NotificationHelper.KIND_REMINDER, id))
        WorkManager.getInstance(context).cancelUniqueWork(workName(NotificationHelper.KIND_REMINDER, id))
        NotificationHelper.cancelReminder(context, id)
    }

    fun cancelHabit(id: Long) {
        alarmManager.cancel(pending(habitRequest(id), NotificationHelper.KIND_HABIT, id))
        WorkManager.getInstance(context).cancelUniqueWork(workName(NotificationHelper.KIND_HABIT, id))
    }

    suspend fun rescheduleAll() {
        val app = context.applicationContext as AtomicReminderApplication
        app.container.repository.rolloverReminders(System.currentTimeMillis())
        app.container.repository.reminders().forEach { scheduleReminder(it) }
        app.container.repository.habits().forEach { scheduleHabit(it) }
        enqueueWatchdog()
    }

    fun enqueueWatchdog() {
        val periodic = PeriodicWorkRequestBuilder<ReminderWatchdogWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "reminder-watchdog",
            ExistingPeriodicWorkPolicy.KEEP,
            periodic,
        )
    }

    private fun scheduleAlarm(requestCode: Int, triggerAt: Long, kind: String, id: Long) {
        val pending = pending(requestCode, kind, id)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                enqueueDelayed(kind, id, triggerAt)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            enqueueDelayed(kind, id, triggerAt)
        }
    }

    private fun enqueueDelayed(kind: String, id: Long, triggerAt: Long) {
        val delay = (triggerAt - System.currentTimeMillis()).coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ReminderFireWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(NotificationHelper.EXTRA_KIND to kind, "id" to id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(kind, id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun enqueueImmediate(kind: String, id: Long) {
        val request = OneTimeWorkRequestBuilder<ReminderFireWorker>()
            .setInputData(workDataOf(NotificationHelper.EXTRA_KIND to kind, "id" to id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            workName(kind, id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun pending(requestCode: Int, kind: String, id: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(NotificationHelper.EXTRA_KIND, kind)
            putExtra("id", id)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun reminderRequest(id: Long) = (30_000 + id).toInt()
    private fun habitRequest(id: Long) = (40_000 + id).toInt()
    private fun workName(kind: String, id: Long) = "fire-$kind-$id"
}
