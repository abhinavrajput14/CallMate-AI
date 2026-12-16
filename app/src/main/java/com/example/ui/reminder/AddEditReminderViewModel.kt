package com.example.ui.reminder

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RepeatInterval
import com.example.database.ReminderEntity
import com.example.permissions.PermissionManager
import com.example.scheduler.AlarmScheduleResult
import com.example.utils.CallMateServiceLocator
import com.example.utils.DateTimeFormatterUtil
import com.example.voice.RingtonePlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class AddEditReminderUiState(
    val editingReminderId: Long? = null,
    val title: String = "",
    val description: String = "",
    val scheduledTimeMillis: Long = defaultInitialTimeMillis(),
    val repeatInterval: RepeatInterval = RepeatInterval.NONE,
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "Default Phone Ringtone",
    val vibrationEnabled: Boolean = true,
    val voiceAnnouncementEnabled: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val validationError: String? = null,
    val saveSuccessNotice: String? = null
)

private fun defaultInitialTimeMillis(): Long {
    return DateTimeFormatterUtil.calendarFor().apply {
        add(Calendar.MINUTE, 10)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

class AddEditReminderViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val container = CallMateServiceLocator.get(appContext)
    private val repository = container.reminderRepository
    private val settingsStore = container.settingsDataStore

    private val _uiState = MutableStateFlow(
        AddEditReminderUiState(
            canScheduleExactAlarms = PermissionManager.canScheduleExactAlarms(appContext)
        )
    )
    val uiState: StateFlow<AddEditReminderUiState> = _uiState.asStateFlow()

    private var loadedId: Long? = null

    fun initialize(reminderId: Long?) {
        if (loadedId == reminderId && reminderId != null) return
        loadedId = reminderId

        viewModelScope.launch {
            val defaultSettings = settingsStore.getCurrentSettings()
            DateTimeFormatterUtil.applyTimeZoneOption(defaultSettings.timeZoneOption)
            if (reminderId == null || reminderId <= 0L) {
                _uiState.update {
                    it.copy(
                        editingReminderId = null,
                        scheduledTimeMillis = defaultInitialTimeMillis(),
                        ringtoneUri = defaultSettings.ringtoneUri,
                        ringtoneTitle = defaultSettings.ringtoneTitle,
                        vibrationEnabled = defaultSettings.vibrationEnabled,
                        canScheduleExactAlarms = PermissionManager.canScheduleExactAlarms(appContext)
                    )
                }
                return@launch
            }

            _uiState.update { it.copy(isLoading = true) }
            val existing = repository.getReminderById(reminderId)
            if (existing != null) {
                val resolvedTitle = existing.ringtoneTitle.ifBlank {
                    RingtonePlayer.getRingtoneDisplayTitle(appContext, existing.ringtoneUri)
                }
                _uiState.update {
                    it.copy(
                        editingReminderId = existing.id,
                        title = existing.title,
                        description = existing.description,
                        scheduledTimeMillis = existing.scheduledTimeMillis,
                        repeatInterval = existing.repeatInterval,
                        ringtoneUri = existing.ringtoneUri,
                        ringtoneTitle = resolvedTitle,
                        vibrationEnabled = defaultSettings.vibrationEnabled,
                        voiceAnnouncementEnabled = existing.voiceAnnouncementEnabled,
                        canScheduleExactAlarms = PermissionManager.canScheduleExactAlarms(appContext),
                        isLoading = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        validationError = "Reminder could not be found."
                    )
                }
            }
        }
    }

    fun refreshExactAlarmStatus() {
        _uiState.update {
            it.copy(canScheduleExactAlarms = PermissionManager.canScheduleExactAlarms(appContext))
        }
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, validationError = null) }
    }

    fun updateDescription(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun updateDateFromUtcPicker(utcDateMillis: Long) {
        val merged = DateTimeFormatterUtil.mergeUtcDateWithLocalTime(
            utcDateMillis = utcDateMillis,
            existingLocalMillis = _uiState.value.scheduledTimeMillis
        )
        _uiState.update { it.copy(scheduledTimeMillis = merged, validationError = null) }
    }

    fun updateTime(hourOfDay: Int, minute: Int) {
        val current = DateTimeFormatterUtil.calendarFor(_uiState.value.scheduledTimeMillis).apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        _uiState.update { it.copy(scheduledTimeMillis = current.timeInMillis, validationError = null) }
    }

    fun applyQuickOffsetMinutes(minutesFromNow: Int) {
        val target = DateTimeFormatterUtil.calendarFor().apply {
            add(Calendar.MINUTE, minutesFromNow)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        _uiState.update { it.copy(scheduledTimeMillis = target, validationError = null) }
    }

    fun updateRepeatInterval(interval: RepeatInterval) {
        _uiState.update { it.copy(repeatInterval = interval) }
    }

    fun updateRingtone(uriString: String?) {
        val cleanUri = uriString.orEmpty()
        val title = RingtonePlayer.getRingtoneDisplayTitle(appContext, cleanUri)
        _uiState.update { it.copy(ringtoneUri = cleanUri, ringtoneTitle = title) }
    }

    fun updateVoiceAnnouncementEnabled(enabled: Boolean) {
        _uiState.update { it.copy(voiceAnnouncementEnabled = enabled) }
    }

    fun updateVibrationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(vibrationEnabled = enabled) }
        viewModelScope.launch {
            settingsStore.setVibrationEnabled(enabled)
        }
    }

    fun saveReminder() {
        val state = _uiState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isBlank()) {
            _uiState.update { it.copy(validationError = "Please enter a reminder title.") }
            return
        }

        val now = System.currentTimeMillis()
        if (state.scheduledTimeMillis <= now) {
            _uiState.update {
                it.copy(validationError = "Please pick a date and time in the future.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, validationError = null) }
            try {
                val editingId = state.editingReminderId
                val scheduleResult = if (editingId != null && editingId > 0L) {
                    val existing = repository.getReminderById(editingId)
                    val updated = ReminderEntity(
                        id = editingId,
                        title = trimmedTitle,
                        description = state.description.trim(),
                        scheduledTimeMillis = state.scheduledTimeMillis,
                        createdAtMillis = existing?.createdAtMillis ?: now,
                        repeatInterval = state.repeatInterval,
                        ringtoneUri = state.ringtoneUri,
                        ringtoneTitle = state.ringtoneTitle,
                        voiceAnnouncementEnabled = state.voiceAnnouncementEnabled,
                        isCompleted = false,
                        completedAtMillis = null
                    )
                    repository.updateReminder(updated)
                } else {
                    val newEntity = ReminderEntity(
                        title = trimmedTitle,
                        description = state.description.trim(),
                        scheduledTimeMillis = state.scheduledTimeMillis,
                        createdAtMillis = now,
                        repeatInterval = state.repeatInterval,
                        ringtoneUri = state.ringtoneUri,
                        ringtoneTitle = state.ringtoneTitle,
                        voiceAnnouncementEnabled = state.voiceAnnouncementEnabled,
                        isCompleted = false
                    )
                    repository.createReminder(newEntity).second
                }

                val notice = when (scheduleResult) {
                    AlarmScheduleResult.ExactScheduled ->
                        "Reminder saved with exact call scheduling."
                    is AlarmScheduleResult.FallbackInexactScheduled ->
                        "Reminder saved using fallback timing. Enable Exact Alarms in Settings for exact delivery."
                    AlarmScheduleResult.SkippedPastTime ->
                        "Reminder saved, but its time has already passed."
                    is AlarmScheduleResult.Failed ->
                        "Saved in database, but scheduling returned: ${scheduleResult.message}"
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        saveSuccessNotice = notice
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        validationError = e.localizedMessage ?: "Failed to save reminder."
                    )
                }
            }
        }
    }
}
