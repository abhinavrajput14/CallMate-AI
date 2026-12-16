package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.notifications.NotificationHelper
import com.example.scheduler.ReminderAlarmScheduler
import com.example.utils.CallMateServiceLocator
import com.example.voice.CallSessionCoordinator
import com.example.voice.SimulatedCallForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "ReminderAlarmReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val reminderId = intent?.getLongExtra(ReminderAlarmScheduler.EXTRA_REMINDER_ID, -1L) ?: -1L
        if (reminderId <= 0L) {
            Log.w(TAG, "Received alarm broadcast with invalid reminderId=$reminderId")
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val container = CallMateServiceLocator.get(appContext)
                val reminder = container.reminderRepository.getReminderById(reminderId)
                if (reminder == null || reminder.isCompleted) {
                    Log.d(TAG, "Skipping alarm for missing or completed reminder=$reminderId")
                    return@launch
                }

                if (CallSessionCoordinator.isAnyCallActive()) {
                    if (CallSessionCoordinator.isReminderActive(reminderId)) {
                        Log.d(TAG, "Skipping duplicate alarm for currently active call reminder=$reminderId")
                    } else {
                        Log.d(TAG, "Active call in progress; posting non-intrusive reminder alert for reminder=$reminderId")
                        NotificationHelper.showMissedCallNotification(appContext, reminder)
                    }
                    return@launch
                }

                try {
                    SimulatedCallForegroundService.startIncomingCall(appContext, reminderId)
                } catch (e: Exception) {
                    Log.e(TAG, "Foreground service start restricted; posting fallback notification", e)
                    NotificationHelper.showIncomingCallNotification(appContext, reminder)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling reminder alarm for id=$reminderId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
