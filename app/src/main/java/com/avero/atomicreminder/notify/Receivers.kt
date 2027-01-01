package com.avero.atomicreminder.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.domain.ScheduleMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val kind = intent.getStringExtra(NotificationHelper.EXTRA_KIND) ?: NotificationHelper.KIND_REMINDER
        val id = intent.getLongExtra("id", -1L)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                ReminderDispatcher.fire(context, kind, id)
            } finally {
                pending.finish()
            }
        }
    }
}

class FocusAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                FocusCompletion.completeIfDue(context)
            } finally {
                pending.finish()
            }
        }
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val reminderId = intent.getLongExtra(NotificationHelper.EXTRA_REMINDER_ID, -1L)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as AtomicReminderApplication
                val now = System.currentTimeMillis()
                when (intent.action) {
                    NotificationHelper.ACTION_COMPLETE -> {
                        val updated = app.container.repository.completeReminder(reminderId, now)
                        NotificationHelper.cancelReminder(context, reminderId)
                        if (updated != null) app.container.scheduler.scheduleReminder(updated)
                    }
                    NotificationHelper.ACTION_SNOOZE -> {
                        val minutes = app.container.preferences.settings.first().snoozeMinutes
                        val updated = app.container.repository.snoozeReminder(reminderId, now, minutes)
                        NotificationHelper.cancelReminder(context, reminderId)
                        if (updated != null) app.container.scheduler.scheduleReminder(updated)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != "com.htc.intent.action.QUICKBOOT_POWERON" &&
            action != "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ) {
            return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as AtomicReminderApplication
                app.container.scheduler.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}

object ReminderDispatcher {
    suspend fun fire(context: Context, kind: String, id: Long) {
        val app = context.applicationContext as AtomicReminderApplication
        val enabled = app.container.preferences.settings.first().notificationsEnabled
        if (!enabled) return
        when (kind) {
            NotificationHelper.KIND_HABIT -> {
                val habit = app.container.repository.habit(id) ?: return
                val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
                val alreadyDone = app.container.repository.isHabitCheckedIn(habit.id, today)
                if (!alreadyDone && !habit.archived) {
                    NotificationHelper.showHabitReminder(context, habit.id, habit.title, habit.cueNote)
                }
                app.container.scheduler.scheduleHabit(habit)
            }
            else -> {
                val reminder = app.container.repository.reminder(id) ?: return
                val now = System.currentTimeMillis()
                val due = ScheduleMath.effectiveDueMillis(reminder)
                if (reminder.completed && reminder.recurrence.name == "NONE") return
                if (reminder.lastFiredDueMillis == due) return
                if (due > now + 15_000L) return
                NotificationHelper.showReminder(context, reminder)
                app.container.repository.markReminderFired(reminder.id, due)
            }
        }
    }
}
