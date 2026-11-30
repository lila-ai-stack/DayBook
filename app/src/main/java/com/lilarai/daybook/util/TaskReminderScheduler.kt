package com.lilarai.daybook.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.data.model.TaskPriority
import java.util.Calendar

object TaskReminderScheduler {

    const val CHANNEL_ID = "task_reminders_channel"
    private const val PREFS_NAME = "task_reminders_prefs"

    /**
     * Calculates the trigger timestamp in epoch millis for a given scheduled string and lead time.
     * The notification fires `leadMinutes` BEFORE the scheduled time.
     */
    fun calculateTriggerMillis(scheduled: String?, leadMinutes: Int = 10): Long? {
        if (scheduled.isNullOrBlank()) return null
        val baseMillis = TaskItem.parseScheduledMillis(scheduled)
        if (baseMillis == Long.MAX_VALUE || baseMillis == Long.MAX_VALUE - 1) return null

        val hasTime = scheduled.contains(":") ||
                scheduled.contains("AM", ignoreCase = true) ||
                scheduled.contains("PM", ignoreCase = true)

        val targetMillis = if (hasTime) {
            baseMillis
        } else {
            val cal = Calendar.getInstance().apply {
                timeInMillis = baseMillis
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            cal.timeInMillis
        }

        return targetMillis - (leadMinutes * 60 * 1000L)
    }

    /**
     * Schedules an alarm reminder for a task if it is uncompleted and its reminder trigger is in the future.
     */
    fun scheduleReminder(context: Context, task: TaskItem) {
        if (task.completed || task.scheduled.isNullOrBlank()) {
            cancelReminder(context, task.id)
            return
        }

        val triggerMillis = calculateTriggerMillis(task.scheduled, task.reminderLeadMinutes)
        val now = System.currentTimeMillis()

        if (triggerMillis == null || triggerMillis <= now) {
            cancelReminder(context, task.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = TaskReminderReceiver.ACTION_TASK_REMINDER
            putExtra(TaskReminderReceiver.EXTRA_TASK_ID, task.id)
            putExtra(TaskReminderReceiver.EXTRA_TASK_TITLE, task.title)
            putExtra(TaskReminderReceiver.EXTRA_TASK_SCHEDULED, task.scheduled)
            putExtra(TaskReminderReceiver.EXTRA_TASK_PRIORITY, task.priority.name)
            putExtra(TaskReminderReceiver.EXTRA_TASK_LEAD_MINS, task.reminderLeadMinutes)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            task.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            }

            saveReminderRecord(context, task.id, task.title, task.scheduled, task.priority.name, task.reminderLeadMinutes)
        } catch (e: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
                saveReminderRecord(context, task.id, task.title, task.scheduled, task.priority.name, task.reminderLeadMinutes)
            } catch (_: Exception) {}
        } catch (_: Exception) {}
    }

    /**
     * Cancels any scheduled alarm and active notification for the given taskId.
     */
    fun cancelReminder(context: Context, taskId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            action = TaskReminderReceiver.ACTION_TASK_REMINDER
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            taskId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

        if (pendingIntent != null && alarmManager != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }

        try {
            NotificationManagerCompat.from(context).cancel(taskId.hashCode())
        } catch (_: Exception) {}

        removeReminderRecord(context, taskId)
    }

    fun rescheduleAll(context: Context, tasks: List<TaskItem>) {
        for (task in tasks) {
            if (!task.completed && !task.scheduled.isNullOrBlank()) {
                val triggerMillis = calculateTriggerMillis(task.scheduled, task.reminderLeadMinutes)
                if (triggerMillis != null && triggerMillis > System.currentTimeMillis()) {
                    scheduleReminder(context, task)
                } else {
                    cancelReminder(context, task.id)
                }
            } else {
                cancelReminder(context, task.id)
            }
        }
    }

    fun rescheduleFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val allEntries = prefs.all
        val now = System.currentTimeMillis()

        for ((taskId, rawValue) in allEntries) {
            if (rawValue !is String) continue
            val parts = rawValue.split("###")
            if (parts.size >= 2) {
                val title = parts[0]
                val scheduled = parts[1]
                val priorityName = parts.getOrNull(2) ?: TaskPriority.MEDIUM.name
                val leadMins = parts.getOrNull(3)?.toIntOrNull() ?: 10

                val trigger = calculateTriggerMillis(scheduled, leadMins)
                if (trigger != null && trigger > now) {
                    val task = TaskItem(
                        id = taskId,
                        title = title,
                        scheduled = scheduled,
                        priority = TaskPriority.fromString(priorityName),
                        completed = false,
                        reminderLeadMinutes = leadMins
                    )
                    scheduleReminder(context, task)
                } else {
                    removeReminderRecord(context, taskId)
                }
            }
        }
    }

    private fun saveReminderRecord(context: Context, taskId: String, title: String, scheduled: String, priorityName: String, leadMins: Int = 10) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(taskId, "$title###$scheduled###$priorityName###$leadMins").apply()
        } catch (_: Exception) {}
    }

    fun removeReminderRecord(context: Context, taskId: String) {
        try {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().remove(taskId).apply()
        } catch (_: Exception) {}
    }
}
