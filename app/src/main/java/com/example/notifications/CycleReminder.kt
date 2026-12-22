package com.example.notifications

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
import com.example.data.PaperfoldSettings
import com.example.data.cycle.CycleCalculator
import com.example.data.cycle.CycleState
import java.util.Calendar

/**
 * Pure scheduling math for the optional offline "Softer Days Ahead" local reminder.
 * Returns null whenever Cycle Mode is OFF, reminder is OFF, irregular mode is ON, or dates are missing.
 */
object CycleReminderPlanner {
    const val DAYS_BEFORE_LATE_LUTEAL = 2
    private const val REMINDER_HOUR = 9
    private const val REMINDER_MINUTE = 30

    fun computeTriggerMillis(
        settings: PaperfoldSettings,
        cycleState: CycleState,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        if (!settings.cycleModeEnabled || !settings.gentleUpcomingReminder || settings.irregularCycleMode) {
            return null
        }
        val daysUntilPeriod = cycleState.daysUntilNextPeriod ?: return null
        val targetLeadDays = CycleCalculator.LATE_LUTEAL_WINDOW_DAYS + DAYS_BEFORE_LATE_LUTEAL
        // If we are still ahead of the nudge day this cycle, target this cycle; otherwise next cycle.
        val daysFromNow = if (daysUntilPeriod > targetLeadDays) {
            daysUntilPeriod - targetLeadDays
        } else {
            val cycleLen = cycleState.avgCycleLength.coerceIn(
                CycleCalculator.MIN_CYCLE_LENGTH,
                CycleCalculator.MAX_CYCLE_LENGTH
            )
            (daysUntilPeriod + cycleLen - targetLeadDays).coerceAtLeast(1)
        }

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, daysFromNow)
            set(Calendar.HOUR_OF_DAY, REMINDER_HOUR)
            set(Calendar.MINUTE, REMINDER_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis.takeIf { it > nowMillis + 60_000L }
    }
}

/**
 * 100% offline AlarmManager scheduler (uses inexact setAndAllowWhileIdle — no exact alarm permission required).
 */
object CycleReminderScheduler {
    const val CHANNEL_ID = "paperfold_gentle_rhythm"
    const val NOTIFICATION_ID = 4207
    private const val REQUEST_CODE = 4207

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Gentle rhythm reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Optional quiet local nudge before softer days."
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun syncSchedule(context: Context, settings: PaperfoldSettings, cycleState: CycleState) {
        val triggerAt = CycleReminderPlanner.computeTriggerMillis(settings, cycleState)
        if (triggerAt == null) {
            cancel(context)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                cancel(context)
                return
            }
        }
        ensureChannel(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            pendingIntent
        )
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, CycleReminderReceiver::class.java)
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, CycleReminderReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class CycleReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        CycleReminderScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_SKIP_STARTUP_SPLASH, true)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CycleReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Your quiet desk is ready")
            .setContentText("Softer days may be coming up soon — gentle steps and breathing are waiting if you need them.")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "Softer days may be coming up soon — gentle steps and breathing are waiting if you need them."
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(CycleReminderScheduler.NOTIFICATION_ID, notification)
        }
    }
}
