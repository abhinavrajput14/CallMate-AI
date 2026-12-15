package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.data.AssistantLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val isOfflineCapable: Boolean
)

class CallMateTtsManager(
    context: Context,
    private val onUtteranceComplete: ((String) -> Unit)? = null
) {
    companion object {
        private const val TAG = "CallMateTtsManager"
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"
    }

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var tts: TextToSpeech? = null
    private var triedGoogleEngineFallback = false
    private var audioFocusRequest: AudioFocusRequest? = null

    private var pendingText: String? = null
    private var pendingLanguage: AssistantLanguage = AssistantLanguage.HINGLISH
    private var pendingVoiceName: String = ""
    private var pendingSpeed: Float = 1.0f

    private var lastSpokenText: String? = null
    private var lastSpokenSpeed: Float = 1.0f
    private var hasRetriedCurrentUtterance = false

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val speechAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    init {
        initEngine(enginePackage = null)
    }

    private fun initEngine(enginePackage: String?) {
        val listener = TextToSpeech.OnInitListener { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureEngineDefaults()
                _isReady.value = true
                _initError.value = null
                refreshVoices()
                pendingText?.let { queued ->
                    pendingText = null
                    speak(
                        text = queued,
                        language = pendingLanguage,
                        preferredVoiceName = pendingVoiceName,
                        speechRate = pendingSpeed
                    )
                }
            } else {
                Log.e(TAG, "TextToSpeech init failed (status=$status, engine=$enginePackage)")
                if (!triedGoogleEngineFallback && enginePackage == null) {
                    triedGoogleEngineFallback = true
                    runCatching { tts?.shutdown() }
                    tts = null
                    initEngine(GOOGLE_TTS_PACKAGE)
                } else {
                    _isReady.value = false
                    _initError.value =
                        "Text-to-Speech engine could not start. Check Speech Recognition & Synthesis in Android Settings."
                }
            }
        }

        tts = try {
            if (enginePackage != null) {
                TextToSpeech(appContext, listener, enginePackage)
            } else {
                TextToSpeech(appContext, listener)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception creating TextToSpeech", e)
            _initError.value = "Text-to-Speech is unavailable on this device."
            null
        }
    }

    private fun configureEngineDefaults() {
        val engine = tts ?: return
        // Use USAGE_MEDIA so CallMate AI speaks loudly and clearly through the loudspeaker & emulator
        engine.setAudioAttributes(speechAudioAttributes)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                _initError.value = null
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                abandonAudioFocus()
                if (utteranceId != null) {
                    onUtteranceComplete?.invoke(utteranceId)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleUtteranceFailure(utteranceId, -1)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleUtteranceFailure(utteranceId, errorCode)
            }
        })
    }

    private fun handleUtteranceFailure(utteranceId: String?, errorCode: Int) {
        Log.e(TAG, "TTS utterance error code=$errorCode id=$utteranceId")
        _isSpeaking.value = false
        val retryText = lastSpokenText
        if (!hasRetriedCurrentUtterance && !retryText.isNullOrBlank()) {
            hasRetriedCurrentUtterance = true
            Log.w(TAG, "Retrying TTS utterance with default US English fallback voice")
            speakWithDefaultFallback(retryText, lastSpokenSpeed)
        } else {
            abandonAudioFocus()
            _initError.value =
                "Voice playback failed (code $errorCode). Ensure Speech Services voice data is installed in Android Settings."
        }
    }

    fun isMediaVolumeMuted(): Boolean {
        val manager = audioManager ?: return false
        return manager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
    }

    fun refreshVoices() {
        val engine = tts ?: return
        try {
            val voices = engine.voices.orEmpty()
                .filter { voice ->
                    val lang = voice.locale.language.lowercase()
                    lang == "en" || lang == "hi"
                }
                .sortedWith(
                    compareBy<Voice> { it.isNetworkConnectionRequired }
                        .thenByDescending { it.locale.toLanguageTag().equals("en-IN", ignoreCase = true) }
                        .thenByDescending { it.locale.language.equals("hi", ignoreCase = true) }
                        .thenBy { it.name }
                )
                .take(24)
                .mapIndexed { index, voice ->
                    val localeTag = voice.locale.toLanguageTag()
                    val regionLabel = voice.locale.getDisplayName(Locale.US).ifBlank { localeTag }
                    val mode = if (voice.isNetworkConnectionRequired) "Online" else "Offline"
                    VoiceOption(
                        name = voice.name,
                        displayLabel = "$regionLabel • Voice ${index + 1} ($mode)",
                        localeTag = localeTag,
                        isOfflineCapable = !voice.isNetworkConnectionRequired
                    )
                }
            _availableVoices.value = voices
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enumerate TTS voices", e)
        }
    }

    fun speak(
        text: String,
        language: AssistantLanguage,
        preferredVoiceName: String = "",
        speechRate: Float = 1.0f,
        utteranceId: String = UUID.randomUUID().toString()
    ): String {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return utteranceId

        val engine = tts
        if (engine == null || !_isReady.value) {
            pendingText = cleanText
            pendingLanguage = language
            pendingVoiceName = preferredVoiceName
            pendingSpeed = speechRate
            return utteranceId
        }

        lastSpokenText = cleanText
        lastSpokenSpeed = speechRate
        hasRetriedCurrentUtterance = false
        _initError.value = null

        try {
            requestAudioFocus()
            engine.setAudioAttributes(speechAudioAttributes)
            applyBestVoiceAndLanguage(engine, language, preferredVoiceName)

            engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
            engine.setPitch(1.02f)

            val params = buildSpeakParams(utteranceId)
            val result = engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            if (result == TextToSpeech.ERROR) {
                Log.w(TAG, "engine.speak returned ERROR; retrying with default fallback voice")
                hasRetriedCurrentUtterance = true
                speakWithDefaultFallback(cleanText, speechRate)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to speak TTS text", e)
            _isSpeaking.value = false
            abandonAudioFocus()
            _initError.value = "Could not play assistant voice: ${e.localizedMessage ?: "TTS error"}"
        }
        return utteranceId
    }

    private fun applyBestVoiceAndLanguage(
        engine: TextToSpeech,
        language: AssistantLanguage,
        preferredVoiceName: String
    ) {
        val installedVoices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())

        // 1. Honor explicit user-selected voice if present
        if (preferredVoiceName.isNotBlank()) {
            val selected = installedVoices.firstOrNull { it.name == preferredVoiceName }
            if (selected != null) {
                engine.voice = selected
                return
            }
        }

        // 2. Prefer an offline-installed voice matching the requested language (en-IN / hi-IN / en-US)
        val targetLocale = Locale.forLanguageTag(language.localeTag)
        val offlineExactMatch = installedVoices.firstOrNull { voice ->
            !voice.isNetworkConnectionRequired &&
                voice.locale.language.equals(targetLocale.language, ignoreCase = true) &&
                voice.locale.country.equals(targetLocale.country, ignoreCase = true)
        }
        if (offlineExactMatch != null) {
            engine.voice = offlineExactMatch
            return
        }

        val offlineLangMatch = installedVoices.firstOrNull { voice ->
            !voice.isNetworkConnectionRequired &&
                voice.locale.language.equals(targetLocale.language, ignoreCase = true)
        }
        if (offlineLangMatch != null) {
            engine.voice = offlineLangMatch
            return
        }

        // 3. Fallback chain via setLanguage (handles devices where getVoices() is empty)
        val candidateLocales = listOf(
            targetLocale,
            Locale.US,
            Locale.ENGLISH,
            Locale.getDefault()
        )
        for (locale in candidateLocales) {
            val status = engine.setLanguage(locale)
            if (status >= TextToSpeech.LANG_AVAILABLE) {
                return
            }
        }

        // 4. Last resort: any offline installed voice or engine default voice
        val anyOfflineVoice = installedVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: engine.defaultVoice
        if (anyOfflineVoice != null) {
            engine.voice = anyOfflineVoice
        }
    }

    private fun speakWithDefaultFallback(text: String, speechRate: Float) {
        val engine = tts ?: return
        try {
            requestAudioFocus()
            engine.setAudioAttributes(speechAudioAttributes)
            val fallbackLocaleStatus = engine.setLanguage(Locale.US)
            if (fallbackLocaleStatus < TextToSpeech.LANG_AVAILABLE) {
                engine.defaultVoice?.let { engine.voice = it }
            }
            engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
            engine.setPitch(1.0f)
            val fallbackId = "fallback_${UUID.randomUUID()}"
            val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, buildSpeakParams(fallbackId), fallbackId)
            if (result == TextToSpeech.ERROR) {
                _isSpeaking.value = false
                abandonAudioFocus()
                _initError.value = "No installed Text-to-Speech voice found. Open Android TTS settings to install a voice."
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback TTS speak failed", e)
            _isSpeaking.value = false
            abandonAudioFocus()
            _initError.value = "No installed Text-to-Speech voice found on this device."
        }
    }

    private fun buildSpeakParams(utteranceId: String): Bundle {
        return Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        val manager = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(speechAudioAttributes)
                    .build()
                audioFocusRequest = request
                manager.requestAudioFocus(request)
            } else {
                manager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to request audio focus", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        val manager = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                manager.abandonAudioFocus(null)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to abandon audio focus", e)
        }
    }

    fun stop() {
        pendingText = null
        lastSpokenText = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping TTS", e)
        } finally {
            _isSpeaking.value = false
            abandonAudioFocus()
        }
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        } finally {
            tts = null
            _isReady.value = false
        }
    }
}
