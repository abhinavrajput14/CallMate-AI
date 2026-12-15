package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.RepeatInterval

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val scheduledTimeMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val repeatInterval: RepeatInterval = RepeatInterval.NONE,
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "",
    val voiceAnnouncementEnabled: Boolean = true,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val isTestReminder: Boolean = false
)
