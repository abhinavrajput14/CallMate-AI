package com.example.voice

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.notifications.NotificationHelper
import com.example.ui.call.IncomingCallActivity
import com.example.utils.CallMateServiceLocator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SimulatedCallForegroundService : Service() {

    companion object {
        private const val TAG = "SimulatedCallService"
        const val ACTION_START_INCOMING_CALL = "com.example.callmate.ACTION_START_INCOMING_CALL"
        const val ACTION_STOP_CALL = "com.example.callmate.ACTION_STOP_CALL"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        private const val RING_TIMEOUT_MS = 60_000L

        fun startIncomingCall(context: Context, reminderId: Long) {
            val intent = Intent(context, SimulatedCallForegroundService::class.java).apply {
                action = ACTION_START_INCOMING_CALL
                putExtra(EXTRA_REMINDER_ID, reminderId)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stopCall(context: Context, reminderId: Long = -1L) {
            RingtonePlayer.stop()
            val intent = Intent(context, SimulatedCallForegroundService::class.java).apply {
                action = ACTION_STOP_CALL
                putExtra(EXTRA_REMINDER_ID, reminderId)
            }
            try {
                context.stopService(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping SimulatedCallForegroundService", e)
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ringTimeoutJob: Job? = null
    private var currentReminderId: Long = -1L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_CALL -> {
                val id = intent.getLongExtra(EXTRA_REMINDER_ID, currentReminderId)
                stopRingingAndCleanup(id)
                return START_NOT_STICKY
            }
            ACTION_START_INCOMING_CALL -> {
                val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
                if (reminderId <= 0L) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                currentReminderId = reminderId
                handleIncomingCall(reminderId)
            }
            else -> {
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun handleIncomingCall(reminderId: Long) {
        serviceScope.launch(Dispatchers.IO) {
            val container = CallMateServiceLocator.get(applicationContext)
            val reminder = container.reminderRepository.getReminderById(reminderId)
            if (reminder == null) {
                stopSelf()
                return@launch
            }
            val settings = container.settingsDataStore.getCurrentSettings()
            com.example.utils.DateTimeFormatterUtil.applyTimeZoneOption(settings.timeZoneOption)
            val ringtoneUri = reminder.ringtoneUri.ifBlank { settings.ringtoneUri }
            val notification = NotificationHelper.buildIncomingCallNotification(applicationContext, reminder)
            val notificationId = NotificationHelper.notificationIdForReminder(reminderId)

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceCompat.startForeground(
                        this@SimulatedCallForegroundService,
                        notificationId,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(notificationId, notification)
                }
            } catch (e: Exception) {
                Log.e(TAG, "startForeground failed; showing notification directly", e)
                NotificationHelper.showIncomingCallNotification(applicationContext, reminder)
            }

            RingtonePlayer.start(
                context = applicationContext,
                customRingtoneUri = ringtoneUri,
                vibrationEnabled = settings.vibrationEnabled
            )

            // Launch IncomingCallActivity directly when permitted (e.g., foreground / awake device).
            // When locked or backgrounded, Android's fullScreenIntent handles full-screen delivery.
            try {
                val callIntent = IncomingCallActivity.createIntent(
                    context = applicationContext,
                    reminderId = reminderId,
                    autoAnswer = false
                )
                startActivity(callIntent)
            } catch (e: Exception) {
                Log.d(TAG, "Direct activity launch deferred to fullScreenIntent notification", e)
            }

            ringTimeoutJob?.cancel()
            ringTimeoutJob = serviceScope.launch {
                delay(RING_TIMEOUT_MS)
                Log.d(TAG, "Incoming call timed out after 60s for reminder=$reminderId")
                RingtonePlayer.stop()
                NotificationHelper.cancelIncomingCallNotification(applicationContext, reminderId)
                NotificationHelper.showMissedCallNotification(applicationContext, reminder)
                stopSelf()
            }
        }
    }

    private fun stopRingingAndCleanup(reminderId: Long) {
        ringTimeoutJob?.cancel()
        RingtonePlayer.stop()
        if (reminderId > 0L) {
            NotificationHelper.cancelIncomingCallNotification(applicationContext, reminderId)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        ringTimeoutJob?.cancel()
        RingtonePlayer.stop()
        serviceScope.cancel()
        super.onDestroy()
    }
}
