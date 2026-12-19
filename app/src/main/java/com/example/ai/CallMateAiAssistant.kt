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
        private const val PRIMARY_MODEL_NAME = "gemini-3.5-flash-lite"
        private const val FALLBACK_MODEL_NAME = "gemini-4-hydrogen"
        private const val PRIMARY_TIMEOUT_MS = 10_000L
        private const val FALLBACK_TIMEOUT_MS = 25_000L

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

        /**
         * Normalizes UI conversation turns into a valid Gemini multi-turn history:
         * 1. Extracts any leading assistant/model turns into [SanitizedChatHistory.openingContext]
         *    because Gemini requires chat history to start with a "user" turn.
         * 2. Merges consecutive turns of the same role so roles strictly alternate.
         * 3. Removes trailing "user" turns so the upcoming sendMessageStream(userMessage)
         *    never produces two back-to-back "user" turns.
         */
        internal fun sanitizeChatHistory(
            history: List<ConversationTurn>
        ): SanitizedChatHistory {
            val cleaned = history
                .map { it.copy(text = it.text.trim()) }
                .filter { it.text.isNotBlank() }

            val leadingModelTexts = mutableListOf<String>()
            var index = 0
            while (index < cleaned.size && !cleaned[index].isUser) {
                leadingModelTexts.add(cleaned[index].text)
                index++
            }

            val merged = mutableListOf<SanitizedTurn>()
            for (i in index until cleaned.size) {
                val turn = cleaned[i]
                val role = if (turn.isUser) "user" else "model"
                val last = merged.lastOrNull()
                if (last != null && last.role == role) {
                    merged[merged.lastIndex] = last.copy(text = "${last.text}\n${turn.text}")
                } else {
                    merged.add(SanitizedTurn(role = role, text = turn.text))
                }
            }

            while (merged.isNotEmpty() && merged.last().role == "user") {
                merged.removeAt(merged.lastIndex)
            }

            return SanitizedChatHistory(
                openingContext = leadingModelTexts.joinToString("\n"),
                turns = merged
            )
        }
    }

    internal data class SanitizedTurn(
        val role: String,
        val text: String
    )

    internal data class SanitizedChatHistory(
        val openingContext: String,
        val turns: List<SanitizedTurn>
    )

    private fun buildSystemInstruction(
        reminder: ReminderEntity,
        language: AssistantLanguage,
        openingContext: String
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

        val openingSection = if (openingContext.isNotBlank()) {
            "\n            What you already said when the user answered this call:\n            $openingContext\n"
        } else {
            ""
        }

        val instructions = """
            You are CallMate AI, a sharp, warm, encouraging personal voice reminder assistant on a live simulated phone call with the user.
            Active Reminder Context:
            - Title: ${reminder.title}
            - Notes: ${reminder.description.ifBlank { "None" }}
            - Repeat: ${reminder.repeatInterval.label}
            - Scheduled for: $scheduledDateTime
            - Current time: $currentDate, $currentTime
$openingSection
            How to think & respond:
            1. $languageRule
            2. Be fast, crisp, and natural: reply in 1 to 2 short spoken sentences (under 35 words total).
            3. Plain spoken text ONLY. Never use markdown, asterisks, bullet points, hashtags, or emojis.
            4. Match the user's situation smartly:
               - If they finished the task: appreciate them briefly, mention consistency if recurring, and give a quick motivating sign-off.
               - If it is half done, hard, or they feel stuck/distracted: suggest one tiny concrete next step (like 5 minutes or 2 small items) so starting feels easy.
               - If they are busy, tired, or running late: be calm and supportive, never guilt-trip, and invite them to tap the +15m Follow-up or +30m Follow-up chip on screen. Never claim you already scheduled a reminder yourself.
               - If they ask a quick question related to the task: give a direct, practical answer right away.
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
                temperature = 0.6f
                // Shared with internal thinking tokens; 1024 keeps replies fast and prevents truncation on fallback.
                maxOutputTokens = 1024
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
        val sanitized = sanitizeChatHistory(history)
        val instruction = buildSystemInstruction(
            reminder = reminder,
            language = language,
            openingContext = sanitized.openingContext
        )
        val primaryModel by lazy {
            createModel(PRIMARY_MODEL_NAME, ThinkingLevel.MINIMAL, instruction)
        }
        val fallbackModel by lazy {
            createModel(FALLBACK_MODEL_NAME, ThinkingLevel.LOW, instruction)
        }

        val chatHistory = sanitized.turns.map { turn ->
            content(role = turn.role) {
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
