package com.avero.atomicreminder.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.avero.atomicreminder.MainActivity
import com.avero.atomicreminder.R
import com.avero.atomicreminder.domain.Priority
import com.avero.atomicreminder.domain.Reminder

object NotificationHelper {
    const val CHANNEL_REMINDERS = "atomic_reminders"
    const val CHANNEL_FOCUS = "atomic_focus"
    const val ACTION_COMPLETE = "com.avero.atomicreminder.COMPLETE"
    const val ACTION_SNOOZE = "com.avero.atomicreminder.SNOOZE"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_HABIT_ID = "habit_id"
    const val EXTRA_KIND = "kind"
    const val KIND_REMINDER = "reminder"
    const val KIND_HABIT = "habit"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_REMINDERS,
                context.getString(R.string.channel_reminders),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.channel_reminders_desc)
                enableVibration(true)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FOCUS,
                context.getString(R.string.channel_focus),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.channel_focus_desc)
            },
        )
    }

    fun showReminder(context: Context, reminder: Reminder) {
        ensureChannels(context)
        val launch = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val complete = actionIntent(context, ACTION_COMPLETE, reminder.id, 100_000)
        val snooze = actionIntent(context, ACTION_SNOOZE, reminder.id, 200_000)
        val priority = when (reminder.priority) {
            Priority.HIGH -> NotificationCompat.PRIORITY_HIGH
            Priority.LOW -> NotificationCompat.PRIORITY_LOW
            Priority.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(reminder.title)
            .setContentText(reminder.notes.ifBlank { reminder.category })
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.notes.ifBlank { reminder.category }))
            .setContentIntent(launch)
            .setAutoCancel(true)
            .setPriority(priority)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, context.getString(R.string.action_complete), complete)
            .addAction(0, context.getString(R.string.action_snooze), snooze)
            .build()
        notifySafely(context, reminderNotificationId(reminder.id), notification)
    }

    fun showHabitReminder(context: Context, habitId: Long, title: String, cue: String) {
        ensureChannels(context)
        val launch = PendingIntent.getActivity(
            context,
            habitId.toInt(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(cue.ifBlank { context.getString(R.string.habit_due_now) })
            .setContentIntent(launch)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        notifySafely(context, habitNotificationId(habitId), notification)
    }

    fun showFocusComplete(context: Context, title: String, body: String) {
        ensureChannels(context)
        val launch = PendingIntent.getActivity(
            context,
            9,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_FOCUS, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(launch)
            .setAutoCancel(true)
            .build()
        notifySafely(context, 42, notification)
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        NotificationManagerCompat.from(context).cancel(reminderNotificationId(reminderId))
    }

    private fun actionIntent(context: Context, action: String, reminderId: Long, requestBase: Int): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestBase + reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun notifySafely(context: Context, id: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted; skip without crashing.
        }
    }

    fun reminderNotificationId(id: Long) = (10_000 + id).toInt()
    fun habitNotificationId(id: Long) = (20_000 + id).toInt()
}
