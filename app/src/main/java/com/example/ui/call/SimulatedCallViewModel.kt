package com.example.ui.call

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ConversationTurn
import com.example.data.UserSettings
import com.example.database.ReminderEntity
import com.example.notifications.NotificationHelper
import com.example.utils.CallMateServiceLocator
import com.example.utils.DateTimeFormatterUtil
import com.example.voice.CallMateTtsManager
import com.example.voice.CallSessionCoordinator
import com.example.voice.RingtonePlayer
import com.example.voice.SimulatedCallForegroundService
import com.example.voice.VoiceInputController
import com.example.voice.VoiceScriptGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.ConnectException
import java.net.UnknownHostException

enum class CallPhase {
    LOADING,
    RINGING,
    ACTIVE,
    ENDED
}

sealed interface AiConversationState {
    data object Idle : AiConversationState
    data object Thinking : AiConversationState
    data class Streaming(val partialText: String) : AiConversationState
    data class Error(val message: String) : AiConversationState
}

data class SimulatedCallUiState(
    val phase: CallPhase = CallPhase.LOADING,
    val reminder: ReminderEntity? = null,
    val settings: UserSettings = UserSettings(),
    val announcementScript: String = "",
    val callElapsedSeconds: Long = 0L,
    val currentTimeText: String = DateTimeFormatterUtil.formatTime(System.currentTimeMillis()),
    val isTtsSpeaking: Boolean = false,
    val isTtsReady: Boolean = false,
    val ttsError: String? = null,
    val isMicMuted: Boolean = true,
    val isListening: Boolean = false,
    val micAudioLevel: Float = 0f,
    val partialVoiceTranscript: String = "",
    val micError: String? = null,
    val conversation: List<ConversationTurn> = emptyList(),
    val aiState: AiConversationState = AiConversationState.Idle,
    val statusNotice: String? = null,
    val followUpScheduledMessage: String? = null,
    val isOffline: Boolean = false,
    val isMediaVolumeMuted: Boolean = false
)

class SimulatedCallViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "SimulatedCallViewModel"
    }

    private val appContext = application.applicationContext
    private val container = CallMateServiceLocator.get(appContext)
    private val repository = container.reminderRepository
    private val alarmScheduler = container.alarmScheduler
    private val settingsStore = container.settingsDataStore
    private val aiAssistant = container.aiAssistant

    private val _uiState = MutableStateFlow(SimulatedCallUiState())
    val uiState: StateFlow<SimulatedCallUiState> = _uiState.asStateFlow()

    private var initJob: Job? = null
    private var timerJob: Job? = null
    private var clockJob: Job? = null
    private var aiJob: Job? = null
    private var initializedForId: Long = -1L

    private val ttsManager = CallMateTtsManager(appContext)
    private val voiceInputController = VoiceInputController(appContext) { transcript ->
        _uiState.update { it.copy(isMicMuted = true, partialVoiceTranscript = "") }
        sendUserMessage(transcript)
    }

    init {
        observeVoiceControllers()
        startClockTicker()
    }

    private fun observeVoiceControllers() {
        viewModelScope.launch {
            ttsManager.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isTtsSpeaking = speaking) }
            }
        }
        viewModelScope.launch {
            ttsManager.isReady.collect { ready ->
                _uiState.update { it.copy(isTtsReady = ready) }
            }
        }
        viewModelScope.launch {
            ttsManager.initError.collect { err ->
                _uiState.update { it.copy(ttsError = err) }
            }
        }
        viewModelScope.launch {
            voiceInputController.isListening.collect { listening ->
                _uiState.update {
                    it.copy(
                        isListening = listening,
                        isMicMuted = !listening
                    )
                }
            }
        }
        viewModelScope.launch {
            voiceInputController.partialTranscript.collect { partial ->
                _uiState.update { it.copy(partialVoiceTranscript = partial) }
            }
        }
        viewModelScope.launch {
            voiceInputController.audioLevel.collect { level ->
                _uiState.update { it.copy(micAudioLevel = level) }
            }
        }
        viewModelScope.launch {
            voiceInputController.errorMessage.collect { err ->
                _uiState.update { it.copy(micError = err) }
            }
        }
    }

    private fun startClockTicker() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (true) {
                _uiState.update {
                    it.copy(
                        currentTimeText = DateTimeFormatterUtil.formatTime(System.currentTimeMillis()),
                        isOffline = !DateTimeFormatterUtil.isNetworkAvailable(appContext)
                    )
                }
                delay(1_000L)
            }
        }
    }

    fun initializeCall(reminderId: Long, autoAnswer: Boolean, previewMode: Boolean) {
        val currentPhase = _uiState.value.phase
        if (currentPhase == CallPhase.ACTIVE || currentPhase == CallPhase.ENDED) {
            return
        }
        if (initializedForId == reminderId) {
            if (autoAnswer && currentPhase == CallPhase.RINGING) {
                answerCall()
            }
            return
        }
        initializedForId = reminderId

        initJob?.cancel()
        initJob = viewModelScope.launch {
            val settings = settingsStore.getCurrentSettings()
            DateTimeFormatterUtil.applyTimeZoneOption(settings.timeZoneOption)
            val reminder = repository.getReminderById(reminderId)
            if (reminder == null) {
                CallSessionCoordinator.markCallEnded(reminderId)
                _uiState.update {
                    it.copy(
                        phase = CallPhase.ENDED,
                        statusNotice = "Reminder no longer exists."
                    )
                }
                return@launch
            }

            // Re-check phase in case user answered or dismissed while loading
            val latestPhase = _uiState.value.phase
            if (latestPhase == CallPhase.ACTIVE || latestPhase == CallPhase.ENDED) {
                return@launch
            }

            val script = VoiceScriptGenerator.generateAnnouncement(
                reminder = reminder,
                language = settings.assistantLanguage
            )
            val followUpPrompt = VoiceScriptGenerator.generateFollowUpPrompt(
                reminder = reminder,
                language = settings.assistantLanguage
            )

            if (autoAnswer) {
                CallSessionCoordinator.markCallAnswered(reminder.id)
                alarmScheduler.cancelReminder(reminder.id)
            }

            _uiState.update {
                it.copy(
                    reminder = reminder,
                    settings = settings,
                    announcementScript = script,
                    phase = if (autoAnswer) CallPhase.ACTIVE else CallPhase.RINGING,
                    conversation = listOf(
                        ConversationTurn(isUser = false, text = script),
                        ConversationTurn(isUser = false, text = followUpPrompt)
                    ),
                    isOffline = !DateTimeFormatterUtil.isNetworkAvailable(appContext)
                )
            }

            if (autoAnswer) {
                stopRingingImmediately(reminder.id)
                startActiveCallSession(reminder, settings, script, followUpPrompt)
            } else {
                _uiState.update { it.copy(isMediaVolumeMuted = ttsManager.isMediaVolumeMuted()) }
                if (!RingtonePlayer.isPlaying &&
                    _uiState.value.phase == CallPhase.RINGING &&
                    !CallSessionCoordinator.isAnyCallActive()
                ) {
                    val ringtoneUri = reminder.ringtoneUri.ifBlank { settings.ringtoneUri }
                    RingtonePlayer.start(
                        context = appContext,
                        customRingtoneUri = ringtoneUri,
                        vibrationEnabled = settings.vibrationEnabled,
                        shouldPlay = {
                            _uiState.value.phase == CallPhase.RINGING && !CallSessionCoordinator.isAnyCallActive()
                        }
                    )
                }
            }
        }
    }

    fun answerCall() {
        val state = _uiState.value
        if (state.phase == CallPhase.ACTIVE || state.phase == CallPhase.ENDED) return
        val reminder = state.reminder ?: return

        CallSessionCoordinator.markCallAnswered(reminder.id)
        // Cancel any pending alarm for this same reminder (e.g., if opened early via Ring Now or Test Call)
        alarmScheduler.cancelReminder(reminder.id)
        stopRingingImmediately(reminder.id)
        _uiState.update { it.copy(phase = CallPhase.ACTIVE) }
        val followUpPrompt = VoiceScriptGenerator.generateFollowUpPrompt(
            reminder = reminder,
            language = state.settings.assistantLanguage
        )
        startActiveCallSession(reminder, state.settings, state.announcementScript, followUpPrompt)
    }

    private fun startActiveCallSession(
        reminder: ReminderEntity,
        settings: UserSettings,
        script: String,
        followUpPrompt: String
    ) {
        startCallTimer()
        _uiState.update { it.copy(isMediaVolumeMuted = ttsManager.isMediaVolumeMuted()) }
        if (reminder.voiceAnnouncementEnabled) {
            val combined = "$script $followUpPrompt"
            viewModelScope.launch {
                // Brief audio-pipeline handoff after stopping ringtone so Android never clips TTS
                delay(250L)
                _uiState.update { it.copy(isMediaVolumeMuted = ttsManager.isMediaVolumeMuted()) }
                ttsManager.speak(
                    text = combined,
                    language = settings.assistantLanguage,
                    preferredVoiceName = settings.selectedVoiceName,
                    speechRate = settings.speechSpeed
                )
            }
        }
    }

    fun replayAnnouncement() {
        val state = _uiState.value
        if (state.announcementScript.isBlank()) return
        voiceInputController.stopListening()
        _uiState.update { it.copy(isMediaVolumeMuted = ttsManager.isMediaVolumeMuted()) }
        ttsManager.speak(
            text = state.announcementScript,
            language = state.settings.assistantLanguage,
            preferredVoiceName = state.settings.selectedVoiceName,
            speechRate = state.settings.speechSpeed
        )
    }

    fun declineCall() {
        val reminderId = _uiState.value.reminder?.id ?: initializedForId
        CallSessionCoordinator.markCallEnded(reminderId)
        stopRingingImmediately(reminderId)
        ttsManager.stop()
        voiceInputController.stopListening()
        _uiState.update { it.copy(phase = CallPhase.ENDED) }
    }

    fun snoozeCall(minutes: Int = 5) {
        val reminder = _uiState.value.reminder ?: return
        CallSessionCoordinator.markCallEnded(reminder.id)
        stopRingingImmediately(reminder.id)
        ttsManager.stop()
        voiceInputController.stopListening()
        viewModelScope.launch {
            repository.snoozeReminder(reminder.id, minutes)
            _uiState.update {
                it.copy(
                    phase = CallPhase.ENDED,
                    statusNotice = "Snoozed for $minutes minutes."
                )
            }
        }
    }

    fun endCall(markCompleted: Boolean = true) {
        val reminder = _uiState.value.reminder
        val reminderId = reminder?.id ?: initializedForId
        CallSessionCoordinator.markCallEnded(reminderId)
        stopRingingImmediately(reminderId)
        ttsManager.stop()
        voiceInputController.stopListening()
        aiJob?.cancel()
        timerJob?.cancel()

        viewModelScope.launch {
            if (markCompleted && reminder != null && !reminder.isCompleted) {
                repository.completeReminder(reminder)
            }
            _uiState.update { it.copy(phase = CallPhase.ENDED) }
        }
    }

    fun startVoiceListening() {
        val state = _uiState.value
        ttsManager.stop()
        voiceInputController.clearError()
        voiceInputController.startListening(state.settings.assistantLanguage)
    }

    fun stopVoiceListening() {
        voiceInputController.stopListening()
    }

    fun dismissMicError() {
        voiceInputController.clearError()
    }

    fun sendUserMessage(rawMessage: String) {
        val message = rawMessage.trim()
        if (message.isBlank()) return
        val state = _uiState.value
        val reminder = state.reminder ?: return

        ttsManager.stop()
        voiceInputController.stopListening()

        val priorHistory = state.conversation
        _uiState.update {
            it.copy(
                conversation = it.conversation + ConversationTurn(isUser = true, text = message),
                aiState = AiConversationState.Thinking
            )
        }

        if (!state.settings.conversationalAiEnabled) {
            _uiState.update {
                it.copy(
                    aiState = AiConversationState.Error(
                        "Conversational AI mode is turned off in Settings. Your offline voice announcement remains active."
                    )
                )
            }
            return
        }

        if (!DateTimeFormatterUtil.isNetworkAvailable(appContext)) {
            _uiState.update {
                it.copy(
                    isOffline = true,
                    aiState = AiConversationState.Error(
                        "You are offline. Turn on internet to message CallMate AI. Voice reminders & follow-up buttons still work offline!"
                    )
                )
            }
            return
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            try {
                val reply = aiAssistant.streamReply(
                    reminder = reminder,
                    language = state.settings.assistantLanguage,
                    history = priorHistory,
                    userMessage = message,
                    onPartialResponse = { partial ->
                        _uiState.update { it.copy(aiState = AiConversationState.Streaming(partial)) }
                    }
                )
                if (reply.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            conversation = it.conversation + ConversationTurn(isUser = false, text = reply),
                            aiState = AiConversationState.Idle
                        )
                    }
                    if (reminder.voiceAnnouncementEnabled) {
                        ttsManager.speak(
                            text = reply,
                            language = state.settings.assistantLanguage,
                            preferredVoiceName = state.settings.selectedVoiceName,
                            speechRate = state.settings.speechSpeed
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(aiState = AiConversationState.Error("Assistant returned an empty response. Try again."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini conversation timed out", e)
                _uiState.update {
                    it.copy(
                        aiState = AiConversationState.Error(
                            "Assistant response timed out. You can try again or use the quick follow-up buttons."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini conversation failed", e)
                val rawMessage = e.localizedMessage.orEmpty()
                val lower = rawMessage.lowercase()
                val isNetworkFailure = e is UnknownHostException ||
                    e is ConnectException ||
                    e is IOException ||
                    e.cause is UnknownHostException ||
                    e.cause is ConnectException ||
                    !DateTimeFormatterUtil.isNetworkAvailable(appContext) ||
                    "unable to resolve host" in lower ||
                    "failed to connect" in lower ||
                    "no address associated" in lower ||
                    "network is unreachable" in lower ||
                    "offline" in lower

                val userMessage = when {
                    isNetworkFailure ->
                        "You are offline. Turn on internet to message CallMate AI. Voice reminders & follow-up buttons still work offline!"
                    "app check" in lower || "403" in lower ->
                        "AI chat verification failed (App Check). Follow-up buttons and offline voice reminders still work. Details: $rawMessage"
                    rawMessage.isNotBlank() -> rawMessage
                    else -> "CallMate AI is temporarily unavailable. Offline reminders still work."
                }
                _uiState.update {
                    it.copy(
                        isOffline = it.isOffline || isNetworkFailure,
                        aiState = AiConversationState.Error(userMessage)
                    )
                }
            }
        }
    }

    fun scheduleFollowUp(delayMinutes: Int) {
        val reminder = _uiState.value.reminder ?: return
        viewModelScope.launch {
            repository.scheduleFollowUpReminder(reminder, delayMinutes)
            val label = if (delayMinutes >= 60) "${delayMinutes / 60} hr" else "$delayMinutes min"
            val confirmation = "Done! Maine $label baad aapke liye follow-up reminder schedule kar diya hai."
            _uiState.update {
                it.copy(
                    followUpScheduledMessage = "Follow-up call scheduled in $label.",
                    conversation = it.conversation + ConversationTurn(isUser = false, text = confirmation)
                )
            }
            if (reminder.voiceAnnouncementEnabled) {
                ttsManager.speak(
                    text = confirmation,
                    language = _uiState.value.settings.assistantLanguage,
                    preferredVoiceName = _uiState.value.settings.selectedVoiceName,
                    speechRate = _uiState.value.settings.speechSpeed
                )
            }
        }
    }

    private fun startCallTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var elapsed = 0L
            while (true) {
                _uiState.update { it.copy(callElapsedSeconds = elapsed) }
                delay(1_000L)
                elapsed++
            }
        }
    }

    private fun stopRingingImmediately(reminderId: Long) {
        RingtonePlayer.stop()
        SimulatedCallForegroundService.stopCall(appContext, reminderId)
        if (reminderId > 0L) {
            NotificationHelper.cancelIncomingCallNotification(appContext, reminderId)
        }
    }

    override fun onCleared() {
        initJob?.cancel()
        timerJob?.cancel()
        clockJob?.cancel()
        aiJob?.cancel()
        val reminderId = _uiState.value.reminder?.id ?: initializedForId
        CallSessionCoordinator.markCallEnded(reminderId)
        RingtonePlayer.stop()
        SimulatedCallForegroundService.stopCall(appContext, reminderId)
        ttsManager.shutdown()
        voiceInputController.destroy()
        super.onCleared()
    }
}
