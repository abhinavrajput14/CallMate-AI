package com.example.ai

import android.util.Log
import com.example.data.AssistantLanguage
import com.example.database.ReminderEntity
import com.example.utils.DateTimeFormatterUtil
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

data class ConversationTurn(
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

class CallMateAiAssistant {

    companion object {
        private const val TAG = "CallMateAiAssistant"
        private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private fun buildSystemInstruction(
        reminder: ReminderEntity,
        language: AssistantLanguage
    ): Content {
        val nowMillis = System.currentTimeMillis()
        val currentTime = DateTimeFormatterUtil.formatTime(nowMillis)
        val currentDate = DateTimeFormatterUtil.formatDate(nowMillis)
        val scheduledDateTime = DateTimeFormatterUtil.formatDateTime(reminder.scheduledTimeMillis)

        val languageRule = when (language) {
            AssistantLanguage.HINGLISH ->
                "Reply in warm, natural conversational Hinglish (Roman Hindi mixed naturally with everyday English, e.g., 'Koi baat nahi, pehle remaining questions complete kar lijiye. Kya main 15 minute baad follow-up reminder set kar doon?'). Avoid Devanagari script so Android Indian-English TTS pronounces it smoothly."
            AssistantLanguage.HINDI ->
                "Reply in respectful, friendly conversational Hindi written in clean Romanized Hindi so Text-to-Speech reads it naturally."
            AssistantLanguage.ENGLISH ->
                "Reply in warm, calm, friendly conversational English."
        }

        val instructions = """
            You are CallMate AI, a friendly, calm, respectful, slightly energetic personal voice reminder assistant on an active simulated phone call with the user.
            Active Reminder Details:
            - Title: ${reminder.title}
            - Description: ${reminder.description.ifBlank { "No additional notes provided." }}
            - Scheduled for: $scheduledDateTime
            - Current Date & Time: $currentDate, $currentTime

            Conversation Rules:
            1. $languageRule
            2. Keep responses concise (2 to 3 short spoken sentences) so they sound natural when read aloud by TextToSpeech.
            3. Do NOT use markdown formatting, bullet points, emojis, or asterisks because your reply is spoken aloud directly.
            4. Encourage the user gently. If they haven't finished the task, offer helpful next steps and ask if they want to tap the Follow-up Reminder button on screen.
        """.trimIndent()

        return content { text(instructions) }
    }

    private fun createModel(
        modelName: String,
        thinkingLevelValue: ThinkingLevel,
        systemInstruction: Content
    ): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = thinkingLevelValue
                }
                temperature = 0.7f
                maxOutputTokens = 512
            },
            systemInstruction = systemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamReply(
        reminder: ReminderEntity,
        language: AssistantLanguage,
        history: List<ConversationTurn>,
        userMessage: String,
        onPartialResponse: (String) -> Unit
    ): String {
        val instruction = buildSystemInstruction(reminder, language)
        val primaryModel by lazy {
            createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW, instruction)
        }
        val fallbackModel by lazy {
            createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL, instruction)
        }

        val chatHistory = history.map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }

        return runWithFallback(primaryModel, fallbackModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialResponse(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary Gemini model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
