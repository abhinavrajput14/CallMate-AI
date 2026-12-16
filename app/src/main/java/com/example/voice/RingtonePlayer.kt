package com.example.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlin.math.PI
import kotlin.math.sin

object RingtonePlayer {

    private const val TAG = "RingtonePlayer"
    private val lock = Any()

    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var synthesizedTrack: AudioTrack? = null
    private var activeVibrator: Vibrator? = null
    private var audioManagerRef: AudioManager? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    @Volatile
    private var isPlayingState: Boolean = false

    val isPlaying: Boolean
        get() = isPlayingState

    private val ringtoneAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        // Use USAGE_MEDIA + CONTENT_TYPE_SONIFICATION so simulated in-app call ringtones
        // play reliably through the loudspeaker on all phones and emulators.
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun resolveRingtoneUri(context: Context, customUriString: String?): Uri? {
        if (!customUriString.isNullOrBlank()) {
            val parsed = runCatching { Uri.parse(customUriString) }.getOrNull()
            if (parsed != null) return parsed
        }
        val actualRingtone = runCatching {
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
        }.getOrNull()
        if (actualRingtone != null) return actualRingtone

        val actualAlarm = runCatching {
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_ALARM)
        }.getOrNull()
        if (actualAlarm != null) return actualAlarm

        val actualNotif = runCatching {
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull()
        if (actualNotif != null) return actualNotif

        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    fun getRingtoneDisplayTitle(context: Context, uriString: String?): String {
        if (uriString.isNullOrBlank()) return "Default Phone Ringtone"
        return try {
            val uri = Uri.parse(uriString)
            val ringtone = RingtoneManager.getRingtone(context, uri)
            ringtone?.getTitle(context)?.takeIf { it.isNotBlank() } ?: "Custom Ringtone"
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read ringtone title", e)
            "Custom Ringtone"
        }
    }

    fun start(
        context: Context,
        customRingtoneUri: String?,
        vibrationEnabled: Boolean,
        shouldPlay: (() -> Boolean)? = null
    ) {
        synchronized(lock) {
            stopInternal()
            if (shouldPlay != null && !shouldPlay()) {
                return
            }
            val appContext = context.applicationContext
            audioManagerRef = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            requestAudioFocus()
            isPlayingState = true

            val uri = resolveRingtoneUri(appContext, customRingtoneUri)
            var audioStarted = false

            if (uri != null) {
                audioStarted = tryStartMediaPlayer(appContext, uri)
                if (!audioStarted) {
                    audioStarted = tryStartFallbackRingtone(appContext, uri)
                }
            }

            // Guarantee audible incoming-call ringing even on devices/emulators with no system ringtone files
            if (!audioStarted) {
                Log.w(TAG, "System ringtone unavailable; starting built-in synthesized call chime")
                tryStartSynthesizedRingtone()
            }

            if (vibrationEnabled) {
                startVibration(appContext)
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            stopInternal()
        }
    }

    private fun tryStartMediaPlayer(context: Context, uri: Uri): Boolean {
        var player: MediaPlayer? = null
        return try {
            player = MediaPlayer().apply {
                setAudioAttributes(ringtoneAudioAttributes)
                setDataSource(context, uri)
                isLooping = true
                setVolume(1.0f, 1.0f)
                prepare()
            }
            if (player.duration <= 0) {
                runCatching { player.reset() }
                runCatching { player.release() }
                false
            } else {
                player.start()
                mediaPlayer = player
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaPlayer failed for ringtone URI=$uri, trying fallback", e)
            runCatching { player?.stop() }
            runCatching { player?.reset() }
            runCatching { player?.release() }
            false
        }
    }

    private fun tryStartFallbackRingtone(context: Context, uri: Uri): Boolean {
        return try {
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ringtone.isLooping = true
                ringtone.volume = 1.0f
            }
            ringtone.audioAttributes = ringtoneAudioAttributes
            ringtone.play()
            fallbackRingtone = ringtone
            true
        } catch (e: Exception) {
            Log.e(TAG, "Fallback Ringtone playback failed", e)
            false
        }
    }

    /**
     * Generates a clean, original, pleasant dual-tone incoming call chime (2.6s loop) using native AudioTrack.
     * Used strictly as a fallback when no system ringtone asset can be opened (e.g., stripped emulator images).
     */
    private fun tryStartSynthesizedRingtone() {
        try {
            val sampleRate = 22050
            val totalSamples = (sampleRate * 2.6).toInt()
            val pcm = ShortArray(totalSamples)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                // Classic modern double-chime cadence: 0.0–0.42s, pause, 0.55–1.05s, silent rest until 2.6s
                val sample = when {
                    t in 0.0..0.42 -> {
                        val env = envelope(t, 0.0, 0.42)
                        env * (0.55 * sin(2.0 * PI * 523.25 * t) + 0.45 * sin(2.0 * PI * 659.25 * t))
                    }
                    t in 0.55..1.05 -> {
                        val env = envelope(t, 0.55, 1.05)
                        env * (0.5 * sin(2.0 * PI * 659.25 * t) + 0.5 * sin(2.0 * PI * 783.99 * t))
                    }
                    else -> 0.0
                }
                pcm[i] = (sample * Short.MAX_VALUE * 0.72).toInt().toShort()
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(ringtoneAudioAttributes)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.setLoopPoints(0, pcm.size, -1)
            track.setVolume(1.0f)
            track.play()
            synthesizedTrack = track
        } catch (e: Exception) {
            Log.e(TAG, "Synthesized ringtone fallback failed", e)
        }
    }

    private fun envelope(t: Double, start: Double, end: Double): Double {
        val attack = 0.035
        val release = 0.09
        val elapsed = t - start
        val remaining = end - t
        return when {
            elapsed < attack -> (elapsed / attack).coerceIn(0.0, 1.0)
            remaining < release -> (remaining / release).coerceIn(0.0, 1.0)
            else -> 1.0
        }
    }

    @Suppress("DEPRECATION")
    private fun startVibration(context: Context) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            activeVibrator = vibrator

            val pattern = longArrayOf(0L, 700L, 800L, 700L, 1200L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createWaveform(pattern, 0)
                vibrator.vibrate(effect)
            } else {
                vibrator.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to start haptic call vibration", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        val manager = audioManagerRef ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(ringtoneAudioAttributes)
                    .build()
                audioFocusRequest = req
                manager.requestAudioFocus(req)
            } else {
                manager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to request ringtone audio focus", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        val manager = audioManagerRef ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { manager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                manager.abandonAudioFocus(null)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to abandon ringtone audio focus", e)
        }
    }

    private fun stopInternal() {
        isPlayingState = false
        try {
            mediaPlayer?.let { player ->
                runCatching { player.isLooping = false }
                runCatching { player.stop() }
                runCatching { player.reset() }
                runCatching { player.release() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping MediaPlayer", e)
        } finally {
            mediaPlayer = null
        }

        try {
            fallbackRingtone?.let { ringtone ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    runCatching { ringtone.isLooping = false }
                }
                // Always call stop() unconditionally; Ringtone.isPlaying can return false between loop gaps
                runCatching { ringtone.stop() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping fallback Ringtone", e)
        } finally {
            fallbackRingtone = null
        }

        try {
            synthesizedTrack?.let { track ->
                runCatching { track.pause() }
                runCatching { track.flush() }
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping synthesized AudioTrack", e)
        } finally {
            synthesizedTrack = null
        }

        try {
            activeVibrator?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping Vibrator", e)
        } finally {
            activeVibrator = null
        }

        abandonAudioFocus()
    }
}
