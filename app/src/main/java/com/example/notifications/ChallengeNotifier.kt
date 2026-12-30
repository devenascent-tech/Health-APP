package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ChallengeStatus
import com.example.data.DinacharyaCatalog
import java.util.Calendar

object ChallengeNotifier {
    const val CHANNEL_ID = "dinacharya_challenges"
    private const val CHANNEL_NAME = "Challenge Reminders"
    private const val CHANNEL_DESCRIPTION = "Updates for completed, skipped, delayed, and not-completed daily challenges."

    const val ACTION_WAKE_REMINDER = "com.example.notifications.ACTION_WAKE_REMINDER"
    const val ACTION_NOT_COMPLETED_CHECK = "com.example.notifications.ACTION_NOT_COMPLETED_CHECK"
    const val ACTION_CHALLENGE_STATUS = "com.example.notifications.ACTION_CHALLENGE_STATUS"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    private const val REQ_WAKE_ALARM = 1001
    private const val REQ_EVENING_CHECK_ALARM = 1002

    const val NOTIF_ID_STATUS = 2001
    const val NOTIF_ID_WAKE = 2002
    const val NOTIF_ID_NOT_COMPLETED = 2003

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postNotification(
        context: Context,
        title: String,
        message: String,
        notificationId: Int = NOTIF_ID_STATUS
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        }.getOrDefault(false)
    }

    fun notifyChallengeStatus(
        context: Context,
        status: ChallengeStatus,
        wakeTime: String,
        goesToGym: Boolean
    ): Boolean {
        val workoutLabel = if (goesToGym) "gym session" else "morning mobility routine"
        val (title, message) = when (status) {
            ChallengeStatus.COMPLETED -> {
                "Challenge Completed" to "Great consistency! Your $workoutLabel is logged for today. Next wake-up reminder is at $wakeTime."
            }
            ChallengeStatus.DELAYED -> {
                "Challenge Delayed 10m" to "Your $workoutLabel has been snoozed by 10 minutes. We'll nudge you shortly to stay on track."
            }
            ChallengeStatus.SKIPPED -> {
                "Challenge Skipped" to "Today's $workoutLabel was marked skipped. Reset gently tomorrow at $wakeTime."
            }
            ChallengeStatus.DUE -> {
                "Challenge Not Completed Yet" to "Your $workoutLabel is still pending for today. Tap to complete or update your status."
            }
        }
        return postNotification(context, title, message, NOTIF_ID_STATUS)
    }

    fun notifyNotCompletedReminder(
        context: Context,
        sleepTime: String,
        goesToGym: Boolean
    ): Boolean {
        val workoutLabel = if (goesToGym) "gym workout" else "daily challenge"
        return postNotification(
            context = context,
            title = "Challenge Not Completed",
            message = "Your $workoutLabel is still not marked completed. Wrap it up or mark it skipped before sleep ($sleepTime).",
            notificationId = NOTIF_ID_NOT_COMPLETED
        )
    }

    fun scheduleDailyReminders(
        context: Context,
        wakeTimeLabel: String,
        sleepTimeLabel: String,
        enabled: Boolean
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val wakeIntent = Intent(context, ChallengeNotificationReceiver::class.java).apply {
            action = ACTION_WAKE_REMINDER
            putExtra(EXTRA_TITLE, "Good morning · Start your day")
            putExtra(EXTRA_MESSAGE, "It's $wakeTimeLabel — time to begin your Dinacharya challenge.")
            putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_WAKE)
        }
        val wakePending = PendingIntent.getBroadcast(
            context,
            REQ_WAKE_ALARM,
            wakeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val checkIntent = Intent(context, ChallengeNotificationReceiver::class.java).apply {
            action = ACTION_NOT_COMPLETED_CHECK
            putExtra(EXTRA_TITLE, "Daily Challenge Check-In")
            putExtra(EXTRA_MESSAGE, "Have you completed today's challenge? Log it as Completed or Skipped before sleep ($sleepTimeLabel).")
            putExtra(EXTRA_NOTIFICATION_ID, NOTIF_ID_NOT_COMPLETED)
        }
        val checkPending = PendingIntent.getBroadcast(
            context,
            REQ_EVENING_CHECK_ALARM,
            checkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled) {
            alarmManager.cancel(wakePending)
            alarmManager.cancel(checkPending)
            return
        }

        val wakeMinutes = DinacharyaCatalog.parseTimeMinutes(wakeTimeLabel, defaultMinutes = 6 * 60 + 30)
        val sleepMinutes = DinacharyaCatalog.parseTimeMinutes(sleepTimeLabel, defaultMinutes = 22 * 60 + 30)
        val checkMinutes = (sleepMinutes - 60 + 24 * 60) % (24 * 60)

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            nextTriggerMillis(wakeMinutes),
            AlarmManager.INTERVAL_DAY,
            wakePending
        )
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            nextTriggerMillis(checkMinutes),
            AlarmManager.INTERVAL_DAY,
            checkPending
        )
    }

    private fun nextTriggerMillis(minutesOfDay: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minutesOfDay / 60)
            set(Calendar.MINUTE, minutesOfDay % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return target.timeInMillis
    }
}
