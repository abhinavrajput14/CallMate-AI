package com.example.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.database.ReminderEntity
import com.example.permissions.PermissionManager
import com.example.receiver.ReminderAlarmReceiver

sealed interface AlarmScheduleResult {
    data object ExactScheduled : AlarmScheduleResult
    data class FallbackInexactScheduled(val reason: String) : AlarmScheduleResult
    data object SkippedPastTime : AlarmScheduleResult
    data class Failed(val message: String) : AlarmScheduleResult
}

interface AlarmScheduler {
    fun scheduleReminder(reminder: ReminderEntity): AlarmScheduleResult
    fun cancelReminder(reminderId: Long)
}

class ReminderAlarmScheduler(private val context: Context) : AlarmScheduler {

    companion object {
        private const val TAG = "ReminderAlarmScheduler"
        const val ACTION_TRIGGER_REMINDER_CALL = "com.example.callmate.ACTION_TRIGGER_REMINDER_CALL"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"

        fun requestCodeForReminder(reminderId: Long): Int {
            // Stable, deterministic non-negative request code unique per reminder ID
            return ((reminderId xor (reminderId ushr 32)).toInt() and 0x7FFFFFFF).coerceAtLeast(1)
        }
    }

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun scheduleReminder(reminder: ReminderEntity): AlarmScheduleResult {
        if (reminder.id <= 0L) {
            return AlarmScheduleResult.Failed("Reminder must be persisted before scheduling.")
        }
        val now = System.currentTimeMillis()
        if (reminder.scheduledTimeMillis <= now - 5_000L) {
            return AlarmScheduleResult.SkippedPastTime
        }
        val triggerAtMillis = reminder.scheduledTimeMillis.coerceAtLeast(now + 1_000L)
        val manager = alarmManager
            ?: return AlarmScheduleResult.Failed("AlarmManager service is unavailable on this device.")

        // Cancel any previous PendingIntent for this reminder to prevent duplicate alarms
        cancelReminder(reminder.id)

        val pendingIntent = buildAlarmPendingIntent(reminder.id)
        val canExact = PermissionManager.canScheduleExactAlarms(context)

        return try {
            if (canExact) {
                manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                Log.d(TAG, "Scheduled exact alarm for reminder=${reminder.id} at $triggerAtMillis")
                AlarmScheduleResult.ExactScheduled
            } else {
                // Honest fallback when Android 12+ exact alarm permission is denied
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                Log.w(TAG, "Exact alarm permission unavailable; scheduled inexact fallback for reminder=${reminder.id}")
                AlarmScheduleResult.FallbackInexactScheduled(
                    reason = "Exact alarm permission is off. Android may delay this call slightly until exact alarms are enabled in Settings."
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "SecurityException scheduling exact alarm; falling back to inexact alarm", se)
            try {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                AlarmScheduleResult.FallbackInexactScheduled(
                    reason = "Exact alarm access was revoked by Android. Scheduled with standard delivery."
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule fallback alarm for reminder=${reminder.id}", e)
                AlarmScheduleResult.Failed(e.localizedMessage ?: "Unable to schedule reminder alarm.")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error scheduling alarm for reminder=${reminder.id}", e)
            AlarmScheduleResult.Failed(e.localizedMessage ?: "Unable to schedule reminder alarm.")
        }
    }

    override fun cancelReminder(reminderId: Long) {
        if (reminderId <= 0L) return
        val manager = alarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(reminderId)
        try {
            manager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled alarm for reminder=$reminderId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed cancelling alarm for reminder=$reminderId", e)
        }
    }

    private fun buildAlarmPendingIntent(reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_REMINDER_CALL
            putExtra(EXTRA_REMINDER_ID, reminderId)
            // Unique data URI ensures Android never collapses distinct reminders
            data = android.net.Uri.parse("callmate://reminder/$reminderId")
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
        return PendingIntent.getBroadcast(
            context,
            requestCodeForReminder(reminderId),
            intent,
            flags
        )
    }
}
