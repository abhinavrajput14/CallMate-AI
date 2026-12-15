package com.example.permissions

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PermissionStatusSnapshot(
    val hasNotifications: Boolean,
    val canScheduleExactAlarms: Boolean,
    val canUseFullScreenIntent: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val hasMicrophone: Boolean
) {
    val allCoreCallPermissionsGranted: Boolean
        get() = hasNotifications && canScheduleExactAlarms && canUseFullScreenIntent

    val missingCoreCount: Int
        get() = listOf(hasNotifications, canScheduleExactAlarms, canUseFullScreenIntent).count { !it }
}

object PermissionManager {

    fun getStatusSnapshot(context: Context): PermissionStatusSnapshot {
        return PermissionStatusSnapshot(
            hasNotifications = hasNotificationPermission(context),
            canScheduleExactAlarms = canScheduleExactAlarms(context),
            canUseFullScreenIntent = canUseFullScreenIntent(context),
            isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(context),
            hasMicrophone = hasMicrophonePermission(context)
        )
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.areNotificationsEnabled() ?: true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val notificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            notificationManager?.canUseFullScreenIntent() ?: false
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }

    fun hasMicrophonePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun createExactAlarmSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            createAppDetailsSettingsIntent(context)
        }
    }

    fun createFullScreenIntentSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            createNotificationSettingsIntent(context)
        }
    }

    fun createNotificationSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createBatteryOptimizationSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createAppDetailsSettingsIntent(context: Context): Intent {
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun getManufacturerBatteryGuidance(): String {
        val brand = (Build.MANUFACTURER ?: "").lowercase()
        return when {
            "xiaomi" in brand || "redmi" in brand || "poco" in brand ->
                "On Xiaomi/MIUI/HyperOS devices: open App Info -> Battery saver -> No restrictions, and enable Autostart + Show on Lock screen."
            "samsung" in brand ->
                "On Samsung One UI devices: open Battery -> Unrestricted and ensure CallMate AI is excluded from Deep Sleeping Apps."
            "oneplus" in brand || "oppo" in brand || "realme" in brand ->
                "On OnePlus/OPPO/Realme devices: open Battery Usage -> Allow background activity and Allow auto-launch."
            "vivo" in brand || "iqoo" in brand ->
                "On Vivo/iQOO devices: enable High background power consumption and Autostart in iManager."
            else ->
                "Set Battery usage to Unrestricted in Android settings so scheduled calls ring reliably during Doze mode."
        }
    }
}
