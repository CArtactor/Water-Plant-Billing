package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AmanCoolingDatabase
import com.example.data.local.BusinessProfileEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

object ExpenseReminderScheduler {
    const val ACTION_EXPENSE_REMINDER = "com.example.action.DAILY_EXPENSE_REMINDER"
    const val EXTRA_OPEN_EXPENSES = "extra_open_expenses_tab"

    private const val CHANNEL_ID = "aman_cooling_expense_reminder"
    private const val NOTIFICATION_ID = 1007
    private const val ALARM_REQUEST_CODE = 2007

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily Expense Reminder",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Reminds you daily to log plant expenses or confirm No Expense Today."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleOrCancel(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        forceNextDay: Boolean = false
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)
        alarmManager.cancel(pendingIntent)

        if (!enabled) return

        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    trigger.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    trigger.timeInMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Gracefully ignore if restricted by system battery policy
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showReminderNotification(context: Context) {
        ensureNotificationChannel(context)
        if (!canPostNotifications(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_EXPENSES, true)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            ALARM_REQUEST_CODE + 1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Aman Cooling — Daily Expense Reminder")
            .setContentText("You haven't logged today's expenses yet. Tap to add Rent, Staff, Fuel, or mark No Expense Today.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "You haven't logged today's expenses yet. Tap to add Rent, Staff, Fuel, or mark No Expense Today."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked before firing
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ExpenseReminderReceiver::class.java).apply {
            action = ACTION_EXPENSE_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ExpenseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isReminderTick = action == ExpenseReminderScheduler.ACTION_EXPENSE_REMINDER
        val isBootOrUpdate = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        if (!isReminderTick && !isBootOrUpdate) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AmanCoolingDatabase.getInstance(appContext)
                val profile = db.businessProfileDao().getProfileOnce() ?: BusinessProfileEntity()
                if (profile.expenseReminderEnabled) {
                    ExpenseReminderScheduler.scheduleOrCancel(
                        context = appContext,
                        enabled = true,
                        hour = profile.expenseReminderHour,
                        minute = profile.expenseReminderMinute,
                        forceNextDay = isReminderTick
                    )
                }
                if (isReminderTick && profile.expenseReminderEnabled) {
                    val todayKey = AppDate.today().toKey()
                    val entriesCount = db.expenseEntryDao().countEntriesForDate(todayKey)
                    val dailyCheck = db.dailyExpenseCheckDao().getCheckForDate(todayKey)
                    val noExpenseConfirmed = dailyCheck?.noExpenseConfirmed == true
                    if (entriesCount == 0 && !noExpenseConfirmed) {
                        ExpenseReminderScheduler.showReminderNotification(appContext)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
