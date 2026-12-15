package com.example.voice

import com.example.data.AssistantLanguage
import com.example.database.ReminderEntity
import com.example.utils.DateTimeFormatterUtil
import java.util.Locale

object VoiceScriptGenerator {

    fun generateAnnouncement(
        reminder: ReminderEntity,
        language: AssistantLanguage,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val greeting = DateTimeFormatterUtil.getTimeOfDayGreeting(nowMillis)
        val currentTime = DateTimeFormatterUtil.formatTime(nowMillis, Locale.US)
        val currentDate = DateTimeFormatterUtil.formatDate(nowMillis, Locale.US)
        val scheduledTime = DateTimeFormatterUtil.formatTime(reminder.scheduledTimeMillis, Locale.US)
        val scheduledDate = DateTimeFormatterUtil.formatDate(reminder.scheduledTimeMillis, Locale.US)
        val cleanTitle = reminder.title.trim()
        val cleanDescription = reminder.description.trim()

        val createdRelativeHinglish = when {
            DateTimeFormatterUtil.isSameDay(reminder.createdAtMillis, nowMillis) -> "aaj"
            DateTimeFormatterUtil.isYesterday(reminder.createdAtMillis, nowMillis) -> "kal"
            else -> DateTimeFormatterUtil.formatShortDate(reminder.createdAtMillis, Locale.US) + " ko"
        }

        val createdRelativeEnglish = when {
            DateTimeFormatterUtil.isSameDay(reminder.createdAtMillis, nowMillis) -> "earlier today"
            DateTimeFormatterUtil.isYesterday(reminder.createdAtMillis, nowMillis) -> "yesterday"
            else -> "on ${DateTimeFormatterUtil.formatShortDate(reminder.createdAtMillis, Locale.US)}"
        }

        return when (language) {
            AssistantLanguage.HINGLISH -> buildString {
                append("$greeting! Abhi $currentTime baj rahe hain, aur aaj $currentDate hai. ")
                append("This reminder was set by you. ")
                append("Aapne ye reminder $createdRelativeHinglish set kiya tha, ")
                append("$scheduledDate ko $scheduledTime ke liye. ")
                append("Aaj aapko $cleanTitle complete karna hai. ")
                if (cleanDescription.isNotBlank()) {
                    append("Aapne specifically ye details add ki thi: $cleanDescription. ")
                }
                append("Chaliye, ab is task ko shuru karte hain!")
            }

            AssistantLanguage.HINDI -> buildString {
                append("Namaste! Abhi samay $currentTime ho raha hai, aur aaj tarikh $currentDate hai. ")
                append("Ye aapka khud ka set kiya hua reminder hai, jo aapne $createdRelativeHinglish, ")
                append("$scheduledDate ko $scheduledTime ke liye banaya tha. ")
                append("Aapka mukhya kaam hai: $cleanTitle. ")
                if (cleanDescription.isNotBlank()) {
                    append("Iske liye aapne likha tha: $cleanDescription. ")
                }
                append("Kripya ab is kaam ko poora karne ke liye taiyar ho jaiye!")
            }

            AssistantLanguage.ENGLISH -> buildString {
                append("$greeting! It is currently $currentTime on $currentDate. ")
                append("This is your CallMate AI reminder that you set $createdRelativeEnglish for $scheduledDate at $scheduledTime. ")
                append("It is time for: $cleanTitle. ")
                if (cleanDescription.isNotBlank()) {
                    append("Here are the notes you added: $cleanDescription. ")
                }
                append("Let's get started and knock this out!")
            }
        }
    }

    fun generateFollowUpPrompt(
        reminder: ReminderEntity,
        language: AssistantLanguage
    ): String {
        val cleanTitle = reminder.title.trim()
        return when (language) {
            AssistantLanguage.HINGLISH ->
                "Kya aapka $cleanTitle complete hua, ya main aapke liye ek follow-up reminder set kar doon?"
            AssistantLanguage.HINDI ->
                "Kya aapka $cleanTitle poora hua, ya kya main thodi der baad phir se yaad dilaoon?"
            AssistantLanguage.ENGLISH ->
                "Have you finished $cleanTitle, or would you like me to schedule a quick follow-up reminder?"
        }
    }

    fun generateSamplePreview(language: AssistantLanguage): String {
        return when (language) {
            AssistantLanguage.HINGLISH ->
                "Hello! Main CallMate AI hoon, aapka personal voice reminder assistant. Jab bhi aapka reminder due hoga, main aapko isi friendly voice mein call karke yaad dilaoonga!"
            AssistantLanguage.HINDI ->
                "Namaste! Main CallMate AI hoon. Aapke sabhi zaroori kaam samay par yaad dilane ke liye main hamesha taiyar hoon."
            AssistantLanguage.ENGLISH ->
                "Hello! I am CallMate AI, your personal voice reminder assistant. Whenever a reminder is due, I will call and brief you clearly."
        }
    }
}
