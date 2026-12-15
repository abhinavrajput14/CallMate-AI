package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.notifications.NotificationHelper
import com.example.utils.CallMateServiceLocator
import com.example.voice.SimulatedCallForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CallActionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallActionReceiver"
        const val ACTION_DECLINE_CALL = "com.example.callmate.ACTION_DECLINE_CALL"
        const val ACTION_SNOOZE_CALL = "com.example.callmate.ACTION_SNOOZE_CALL"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val appContext = context.applicationContext

        when (action) {
            ACTION_DECLINE_CALL -> {
                Log.d(TAG, "Decline action received for reminder=$reminderId")
                SimulatedCallForegroundService.stopCall(appContext, reminderId)
                if (reminderId > 0L) {
                    NotificationHelper.cancelIncomingCallNotification(appContext, reminderId)
                }
            }
            ACTION_SNOOZE_CALL -> {
                Log.d(TAG, "Snooze action received for reminder=$reminderId")
                SimulatedCallForegroundService.stopCall(appContext, reminderId)
                if (reminderId > 0L) {
                    NotificationHelper.cancelIncomingCallNotification(appContext, reminderId)
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            CallMateServiceLocator.get(appContext)
                                .reminderRepository
                                .snoozeReminder(reminderId, minutes = 5)
                        } catch (e: Exception) {
                            Log.e(TAG, "Error snoozing reminder=$reminderId", e)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }
}
