package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ChallengeNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val title = intent.getStringExtra(ChallengeNotifier.EXTRA_TITLE)
        val message = intent.getStringExtra(ChallengeNotifier.EXTRA_MESSAGE)
        val notificationId = intent.getIntExtra(
            ChallengeNotifier.EXTRA_NOTIFICATION_ID,
            ChallengeNotifier.NOTIF_ID_STATUS
        )

        when (action) {
            ChallengeNotifier.ACTION_WAKE_REMINDER -> {
                ChallengeNotifier.postNotification(
                    context = context,
                    title = title ?: "Good morning · Start your day",
                    message = message ?: "Time to begin your daily Dinacharya challenge.",
                    notificationId = notificationId
                )
            }
            ChallengeNotifier.ACTION_NOT_COMPLETED_CHECK -> {
                ChallengeNotifier.postNotification(
                    context = context,
                    title = title ?: "Challenge Not Completed Yet",
                    message = message ?: "Open Dinacharya to mark today's challenge Completed or Skipped.",
                    notificationId = notificationId
                )
            }
            ChallengeNotifier.ACTION_CHALLENGE_STATUS -> {
                if (!title.isNullOrBlank() && !message.isNullOrBlank()) {
                    ChallengeNotifier.postNotification(
                        context = context,
                        title = title,
                        message = message,
                        notificationId = notificationId
                    )
                }
            }
        }
    }
}
