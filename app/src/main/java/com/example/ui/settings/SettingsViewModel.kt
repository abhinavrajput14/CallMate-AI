package com.example.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppThemeMode
import com.example.data.AssistantLanguage
import com.example.data.TimeZoneOption
import com.example.data.UserSettings
import com.example.permissions.PermissionManager
import com.example.permissions.PermissionStatusSnapshot
import com.example.scheduler.AlarmScheduleResult
import com.example.utils.CallMateServiceLocator
import com.example.utils.DateTimeFormatterUtil
import com.example.voice.CallMateTtsManager
import com.example.voice.RingtonePlayer
import com.example.voice.VoiceOption
import com.example.voice.VoiceScriptGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val availableVoices: List<VoiceOption> = emptyList(),
    val isTtsSpeaking: Boolean = false,
    val isRingtonePreviewing: Boolean = false,
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot(
        hasNotifications = true,
        canScheduleExactAlarms = true,
        canUseFullScreenIntent = true,
        isIgnoringBatteryOptimizations = false,
        hasMicrophone = false
    ),
    val batteryGuidance: String = PermissionManager.getManufacturerBatteryGuidance(),
    val statusMessage: String? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val container = CallMateServiceLocator.get(appContext)
    private val settingsStore = container.settingsDataStore
    private val repository = container.reminderRepository
    private val ttsManager = CallMateTtsManager(appContext)

    private val _permissions = MutableStateFlow(PermissionManager.getStatusSnapshot(appContext))
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _isRingtonePreviewing = MutableStateFlow(false)
    private var ringtoneStopJob: kotlinx.coroutines.Job? = null

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsStore.settingsFlow,
        ttsManager.availableVoices,
        combine(ttsManager.isSpeaking, _isRingtonePreviewing) { speaking, ringing -> speaking to ringing },
        _permissions,
        _statusMessage
    ) { settings, voices, (speaking, ringing), perms, status ->
        SettingsUiState(
            settings = settings,
            availableVoices = voices,
            isTtsSpeaking = speaking,
            isRingtonePreviewing = ringing,
            permissions = perms,
            batteryGuidance = PermissionManager.getManufacturerBatteryGuidance(),
            statusMessage = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState(
            permissions = PermissionManager.getStatusSnapshot(appContext)
        )
    )

    fun refreshPermissions() {
        _permissions.value = PermissionManager.getStatusSnapshot(appContext)
        ttsManager.refreshVoices()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            settingsStore.setLanguage(language)
        }
    }

    fun setVoice(voiceName: String) {
        viewModelScope.launch {
            settingsStore.setVoiceName(voiceName)
        }
    }

    fun setSpeechSpeed(speed: Float) {
        viewModelScope.launch {
            settingsStore.setSpeechSpeed(speed)
        }
    }

    fun setRingtone(uriString: String?) {
        viewModelScope.launch {
            val cleanUri = uriString.orEmpty()
            val title = RingtonePlayer.getRingtoneDisplayTitle(appContext, cleanUri)
            settingsStore.setRingtone(cleanUri, title)
            _statusMessage.value = "Ringtone updated to $title."
        }
    }

    fun resetRingtoneToDefault() {
        viewModelScope.launch {
            settingsStore.setRingtone("", "Default Phone Ringtone")
            _statusMessage.value = "Reset to your phone's default ringtone."
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setVibrationEnabled(enabled)
        }
    }

    fun setConversationalAiEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setConversationalAiEnabled(enabled)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsStore.setThemeMode(mode)
        }
    }

    fun setTimeZoneOption(option: TimeZoneOption) {
        DateTimeFormatterUtil.applyTimeZoneOption(option)
        viewModelScope.launch {
            settingsStore.setTimeZoneOption(option)
            _statusMessage.value = "Time zone set to ${option.label}."
        }
    }

    fun previewCurrentVoice() {
        stopRingtonePreview()
        val current = uiState.value.settings
        if (uiState.value.isTtsSpeaking) {
            ttsManager.stop()
            return
        }
        if (ttsManager.isMediaVolumeMuted()) {
            _statusMessage.value = "Media volume is muted. Turn up volume to hear CallMate AI."
        }
        val ttsError = ttsManager.initError.value
        if (ttsError != null) {
            _statusMessage.value = ttsError
            return
        }
        val sample = VoiceScriptGenerator.generateSamplePreview(current.assistantLanguage)
        ttsManager.speak(
            text = sample,
            language = current.assistantLanguage,
            preferredVoiceName = current.selectedVoiceName,
            speechRate = current.speechSpeed
        )
    }

    fun toggleRingtonePreview() {
        if (_isRingtonePreviewing.value) {
            stopRingtonePreview()
            return
        }
        ttsManager.stop()
        if (ttsManager.isMediaVolumeMuted()) {
            _statusMessage.value = "Media volume is muted. Turn up volume to hear the ringtone."
        }
        val current = uiState.value.settings
        _isRingtonePreviewing.value = true
        RingtonePlayer.start(
            context = appContext,
            customRingtoneUri = current.ringtoneUri,
            vibrationEnabled = current.vibrationEnabled
        )
        ringtoneStopJob?.cancel()
        ringtoneStopJob = viewModelScope.launch {
            kotlinx.coroutines.delay(5_500L)
            stopRingtonePreview()
        }
    }

    private fun stopRingtonePreview() {
        ringtoneStopJob?.cancel()
        ringtoneStopJob = null
        if (_isRingtonePreviewing.value) {
            RingtonePlayer.stop()
            _isRingtonePreviewing.value = false
        }
    }

    fun trigger30SecondTestCall() {
        stopRingtonePreview()
        viewModelScope.launch {
            val (_, result) = repository.scheduleTestCallInSeconds(30)
            _statusMessage.value = when (result) {
                AlarmScheduleResult.ExactScheduled ->
                    "30-second Test Call scheduled! You can stay in app, background it, or lock your screen."
                is AlarmScheduleResult.FallbackInexactScheduled ->
                    "Test call scheduled with standard timing (Exact Alarm permission is currently off)."
                else -> "Failed to schedule 30-second test call."
            }
        }
    }

    override fun onCleared() {
        stopRingtonePreview()
        ttsManager.shutdown()
        super.onCleared()
    }
}
