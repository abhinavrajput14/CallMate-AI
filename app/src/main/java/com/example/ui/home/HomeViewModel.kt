package com.example.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.database.ReminderEntity
import com.example.permissions.PermissionManager
import com.example.permissions.PermissionStatusSnapshot
import com.example.scheduler.AlarmScheduleResult
import com.example.utils.CallMateServiceLocator
import com.example.utils.DateTimeFormatterUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val greeting: String = DateTimeFormatterUtil.getTimeOfDayGreeting(),
    val currentClockHeader: String = DateTimeFormatterUtil.formatFullClockHeader(System.currentTimeMillis()),
    val nowMillis: Long = System.currentTimeMillis(),
    val upcomingReminders: List<ReminderEntity> = emptyList(),
    val completedReminders: List<ReminderEntity> = emptyList(),
    val nextUpcomingReminder: ReminderEntity? = null,
    val todayReminderCount: Int = 0,
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot(
        hasNotifications = true,
        canScheduleExactAlarms = true,
        canUseFullScreenIntent = true,
        isIgnoringBatteryOptimizations = false,
        hasMicrophone = false
    ),
    val bannerMessage: String? = null,
    val isSchedulingTestCall: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = CallMateServiceLocator.get(appContext).reminderRepository

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    private val _permissions = MutableStateFlow(PermissionManager.getStatusSnapshot(appContext))
    private val _bannerMessage = MutableStateFlow<String?>(null)
    private val _isSchedulingTestCall = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.upcomingReminders,
        repository.completedReminders,
        _nowMillis,
        _permissions,
        combine(_bannerMessage, _isSchedulingTestCall) { msg, loading -> msg to loading }
    ) { upcoming, completed, now, perms, (banner, schedulingTest) ->
        val todayCount = upcoming.count { DateTimeFormatterUtil.isSameDay(it.scheduledTimeMillis, now) } +
            completed.count { DateTimeFormatterUtil.isSameDay(it.scheduledTimeMillis, now) }
        val nextUpcoming = upcoming.firstOrNull { it.scheduledTimeMillis >= now - 60_000L }
            ?: upcoming.firstOrNull()

        HomeUiState(
            greeting = DateTimeFormatterUtil.getTimeOfDayGreeting(now),
            currentClockHeader = DateTimeFormatterUtil.formatFullClockHeader(now),
            nowMillis = now,
            upcomingReminders = upcoming,
            completedReminders = completed,
            nextUpcomingReminder = nextUpcoming,
            todayReminderCount = todayCount,
            permissions = perms,
            bannerMessage = banner,
            isSchedulingTestCall = schedulingTest
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState(permissions = PermissionManager.getStatusSnapshot(appContext))
    )

    init {
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    fun refreshPermissions() {
        _permissions.value = PermissionManager.getStatusSnapshot(appContext)
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun deleteReminder(reminderId: Long) {
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
            _bannerMessage.value = "Reminder deleted and its alarm was cancelled."
        }
    }

    fun completeReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val result = repository.completeReminder(reminder)
            _bannerMessage.value = if (result != null) {
                "Completed! Next recurring call scheduled automatically."
            } else {
                "Marked '${reminder.title}' as completed."
            }
        }
    }

    fun snoozeReminder(reminderId: Long, minutes: Int = 10) {
        viewModelScope.launch {
            val result = repository.snoozeReminder(reminderId, minutes)
            _bannerMessage.value = when (result) {
                AlarmScheduleResult.ExactScheduled -> "Rescheduled for $minutes minutes from now."
                is AlarmScheduleResult.FallbackInexactScheduled ->
                    "Rescheduled for +$minutes min (inexact mode: enable Exact Alarms in Settings for pinpoint timing)."
                else -> "Could not reschedule reminder."
            }
        }
    }

    fun rescheduleCompletedForLater(reminder: ReminderEntity, delayMinutes: Int = 60) {
        viewModelScope.launch {
            val newTime = System.currentTimeMillis() + delayMinutes * 60_000L
            repository.rescheduleCompletedReminder(reminder, newTime)
            _bannerMessage.value = "Rescheduled '${reminder.title}' for ${DateTimeFormatterUtil.formatTime(newTime)}."
        }
    }

    fun scheduleTestCallIn30Seconds() {
        if (_isSchedulingTestCall.value) return
        viewModelScope.launch {
            _isSchedulingTestCall.value = true
            try {
                val (_, result) = repository.scheduleTestCallInSeconds(30)
                _bannerMessage.value = when (result) {
                    AlarmScheduleResult.ExactScheduled ->
                        "30-second Test Call scheduled! Lock your phone, switch apps, or stay here to test incoming call delivery."
                    is AlarmScheduleResult.FallbackInexactScheduled ->
                        "Test call scheduled with standard alarm delivery. Enable Exact Alarms in Settings for exact 30s triggering."
                    else -> "Unable to schedule test call."
                }
            } finally {
                _isSchedulingTestCall.value = false
            }
        }
    }
}
