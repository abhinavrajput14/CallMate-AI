package com.example.data

import java.util.TimeZone

enum class AssistantLanguage(
    val displayName: String,
    val localeTag: String,
    val description: String
) {
    HINGLISH("Hinglish (Default)", "en-IN", "Natural Indian English & Hindi conversational mix"),
    HINDI("Hindi", "hi-IN", "Warm conversational Hindi voice"),
    ENGLISH("English", "en-US", "Clear friendly English voice");

    companion object {
        fun fromName(name: String?): AssistantLanguage =
            entries.firstOrNull { it.name == name } ?: HINGLISH
    }
}

enum class AppThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System");

    companion object {
        fun fromName(name: String?): AppThemeMode =
            entries.firstOrNull { it.name == name } ?: DARK
    }
}

enum class TimeZoneOption(val label: String, val zoneId: String) {
    IST("India (IST)", "Asia/Kolkata"),
    DEVICE("Device Auto", "AUTO"),
    DUBAI("Dubai (GST)", "Asia/Dubai"),
    SINGAPORE("Singapore (SGT)", "Asia/Singapore"),
    LONDON("London (UK)", "Europe/London"),
    US_EAST("US Eastern", "America/New_York"),
    US_WEST("US Pacific", "America/Los_Angeles"),
    UTC("UTC / GMT", "UTC");

    fun resolveTimeZone(): TimeZone {
        return if (zoneId == "AUTO") TimeZone.getDefault() else TimeZone.getTimeZone(zoneId)
    }

    companion object {
        fun fromName(name: String?): TimeZoneOption =
            entries.firstOrNull { it.name == name } ?: IST
    }
}

data class UserSettings(
    val assistantLanguage: AssistantLanguage = AssistantLanguage.HINGLISH,
    val selectedVoiceName: String = "",
    val speechSpeed: Float = 1.0f,
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "Default Phone Ringtone",
    val vibrationEnabled: Boolean = true,
    val conversationalAiEnabled: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val timeZoneOption: TimeZoneOption = TimeZoneOption.IST
)
