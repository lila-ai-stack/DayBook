package com.lilarai.daybook.util

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.ui.AccountSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object WidgetDataHelper {

    private const val PREFS_NAME = "daybook_widget_data_prefs"

    fun updateWidgets(context: Context, tasks: List<TaskItem>, accountSummary: AccountSummary) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis

        cal.add(Calendar.DAY_OF_YEAR, 1)
        val tomorrowStart = cal.timeInMillis

        val todayTasks = tasks.filter { !it.completed }.filter { task ->
            if (task.scheduled.isNullOrBlank()) false
            else {
                val millis = TaskItem.parseScheduledMillis(task.scheduled)
                millis in todayStart until tomorrowStart
            }
        }.sortedWith(TaskItem.SCHEDULED_DATE_TIME_COMPARATOR)

        val taskCount = todayTasks.size
        val summaryText = if (todayTasks.isEmpty()) {
            "No pending tasks for today 🎉"
        } else {
            todayTasks.take(4).joinToString("\n") { t ->
                val timePart = if (t.scheduled?.contains(":") == true) {
                    val m = TaskItem.parseScheduledMillis(t.scheduled)
                    " (" + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(m)) + ")"
                } else ""
                "• ${t.title}$timePart"
            } + if (todayTasks.size > 4) "\n...and ${todayTasks.size - 4} more" else ""
        }

        prefs.edit()
            .putInt("today_task_count", taskCount)
            .putString("today_task_summary", summaryText)
            .putString("total_balance_str", AmountFormatter.formatCurrency(accountSummary.totalBalance))
            .apply()

        val appWidgetManager = AppWidgetManager.getInstance(context)

        // Refresh Today Tasks Widget
        val todayWidgetComponent = ComponentName(context, TodayTasksWidgetProvider::class.java)
        val todayWidgetIds = appWidgetManager.getAppWidgetIds(todayWidgetComponent)
        if (todayWidgetIds.isNotEmpty()) {
            val intent = Intent(context, TodayTasksWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, todayWidgetIds)
            }
            context.sendBroadcast(intent)
        }

        // Refresh Quick Cash Book Widget
        val cashWidgetComponent = ComponentName(context, QuickCashBookWidgetProvider::class.java)
        val cashWidgetIds = appWidgetManager.getAppWidgetIds(cashWidgetComponent)
        if (cashWidgetIds.isNotEmpty()) {
            val intent = Intent(context, QuickCashBookWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, cashWidgetIds)
            }
            context.sendBroadcast(intent)
        }
    }

    fun getWidgetData(context: Context): Pair<Int, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt("today_task_count", 0)
        val summary = prefs.getString("today_task_summary", "Tap to open To-Do List") ?: "Tap to open To-Do List"
        return Pair(count, summary)
    }

    fun getCashBalanceStr(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString("total_balance_str", "Rs. 0.00") ?: "Rs. 0.00"
    }
}
