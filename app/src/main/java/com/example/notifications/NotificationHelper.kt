package com.example.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.R
import com.example.database.ReminderEntity
import com.example.permissions.PermissionManager
import com.example.receiver.CallActionReceiver
import com.example.ui.call.IncomingCallActivity
import com.example.utils.DateTimeFormatterUtil

object NotificationHelper {

    const val CHANNEL_INCOMING_CALL = "callmate_incoming_call_channel_v1"
    const val CHANNEL_REMINDER_FALLBACK = "callmate_reminder_fallback_channel_v1"

    fun notificationIdForReminder(reminderId: Long): Int {
        return 10_000 + ((reminderId.toInt() and 0x7FFF))
    }

    fun missedNotificationIdForReminder(reminderId: Long): Int {
        return 20_000 + ((reminderId.toInt() and 0x7FFF))
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val incomingChannel = NotificationChannel(
            CHANNEL_INCOMING_CALL,
            context.getString(R.string.notification_channel_call_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_call_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            // RingtonePlayer manages sound & vibration so they stop immediately on answer/decline
            setSound(null, null)
            enableVibration(false)
            setBypassDnd(true)
        }

        val fallbackChannel = NotificationChannel(
            CHANNEL_REMINDER_FALLBACK,
            context.getString(R.string.notification_channel_fallback_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_fallback_desc)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        manager.createNotificationChannel(incomingChannel)
        manager.createNotificationChannel(fallbackChannel)
    }

    fun buildIncomingCallNotification(
        context: Context,
        reminder: ReminderEntity
    ): Notification {
        ensureChannels(context)

        val fullScreenIntent = IncomingCallActivity.createIntent(
            context = context,
            reminderId = reminder.id,
            autoAnswer = false
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationIdForReminder(reminder.id),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerIntent = IncomingCallActivity.createIntent(
            context = context,
            reminderId = reminder.id,
            autoAnswer = true
        )
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            notificationIdForReminder(reminder.id) + 1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = CallActionReceiver.ACTION_DECLINE_CALL
            putExtra(CallActionReceiver.EXTRA_REMINDER_ID, reminder.id)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            notificationIdForReminder(reminder.id) + 2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = DateTimeFormatterUtil.formatTime(System.currentTimeMillis())
        val contentTitle = "CallMate AI • Incoming Reminder Call"
        val contentText = "${reminder.title} ($timeText)"

        val builder = NotificationCompat.Builder(context, CHANNEL_INCOMING_CALL)
            .setSmallIcon(android.R.drawable.sym_action_call)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setSubText(context.getString(R.string.simulated_call_badge))
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(
                android.R.drawable.ic_menu_call,
                context.getString(R.string.action_answer),
                answerPendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                context.getString(R.string.action_decline),
                declinePendingIntent
            )

        if (!PermissionManager.canUseFullScreenIntent(context)) {
            builder.setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "${reminder.title}\nTap Answer to hear your CallMate AI reminder. Enable Full-Screen Call Alerts in Settings for lock-screen popups."
                )
            )
        }

        return builder.build()
    }

    fun showIncomingCallNotification(context: Context, reminder: ReminderEntity) {
        if (!PermissionManager.hasNotificationPermission(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        manager.notify(
            notificationIdForReminder(reminder.id),
            buildIncomingCallNotification(context, reminder)
        )
    }

    fun showMissedCallNotification(context: Context, reminder: ReminderEntity) {
        if (!PermissionManager.hasNotificationPermission(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val openIntent = IncomingCallActivity.createIntent(
            context = context,
            reminderId = reminder.id,
            autoAnswer = true
        )
        val openPendingIntent = PendingIntent.getActivity(
            context,
            missedNotificationIdForReminder(reminder.id),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDER_FALLBACK)
            .setSmallIcon(android.R.drawable.stat_notify_missed_call)
            .setContentTitle("Missed CallMate AI Reminder")
            .setContentText("${reminder.title} — Tap to listen now")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .build()

        manager.notify(missedNotificationIdForReminder(reminder.id), notification)
    }

    fun cancelIncomingCallNotification(context: Context, reminderId: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        manager.cancel(notificationIdForReminder(reminderId))
    }
}
