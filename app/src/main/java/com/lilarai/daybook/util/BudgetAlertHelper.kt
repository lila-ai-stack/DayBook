package com.lilarai.daybook.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.lilarai.daybook.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BudgetAlertHelper {

    private const val CHANNEL_ID = "budget_alerts_channel"
    private const val PREFS_NAME = "budget_alert_notifications_prefs"

    fun checkAndTriggerBudgetAlerts(
        context: Context,
        categoryName: String,
        categoryLimit: Double,
        categorySpent: Double
    ) {
        if (categoryLimit <= 0 || categoryName.isBlank()) return

        val currentMonthStr = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val ratio = categorySpent / categoryLimit

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val key100 = "alert_100_${currentMonthStr}_${categoryName.lowercase(Locale.ROOT)}"
        val key80 = "alert_80_${currentMonthStr}_${categoryName.lowercase(Locale.ROOT)}"

        createNotificationChannel(context)

        if (ratio >= 1.0) {
            val alreadySent = prefs.getBoolean(key100, false)
            if (!alreadySent) {
                sendNotification(
                    context,
                    notificationId = (categoryName + "100").hashCode(),
                    title = "⚠️ Budget Limit Reached!",
                    message = "You have reached 100% of your $categoryName budget (Spent Rs. ${categorySpent.toInt()} of Rs. ${categoryLimit.toInt()})."
                )
                prefs.edit().putBoolean(key100, true).apply()
            }
        } else if (ratio >= 0.80) {
            val alreadySent = prefs.getBoolean(key80, false)
            if (!alreadySent) {
                sendNotification(
                    context,
                    notificationId = (categoryName + "80").hashCode(),
                    title = "⚠️ Budget Warning (80% Used)",
                    message = "You have used 80% of your $categoryName budget (Spent Rs. ${categorySpent.toInt()} of Rs. ${categoryLimit.toInt()})."
                )
                prefs.edit().putBoolean(key80, true).apply()
            }
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Budget Over-Limit Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifies when category expense budget reaches 80% or 100%"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    private fun sendNotification(context: Context, notificationId: Int, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_task_reminder)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: Exception) {}
    }
}
