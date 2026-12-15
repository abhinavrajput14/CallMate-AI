package com.example.repository

import android.util.Log
import com.example.data.RepeatInterval
import com.example.database.ReminderDao
import com.example.database.ReminderEntity
import com.example.scheduler.AlarmScheduleResult
import com.example.scheduler.AlarmScheduler
import kotlinx.coroutines.flow.Flow

data class ReminderRestoreSummary(
    val totalActive: Int,
    val exactCount: Int,
    val fallbackCount: Int,
    val skippedPastCount: Int
)

class ReminderRepository(
    private val reminderDao: ReminderDao,
    private val alarmScheduler: AlarmScheduler
) {
    companion object {
        private const val TAG = "ReminderRepository"
    }

    val allReminders: Flow<List<ReminderEntity>> = reminderDao.observeAllReminders()
    val upcomingReminders: Flow<List<ReminderEntity>> = reminderDao.observeUpcomingReminders()
    val completedReminders: Flow<List<ReminderEntity>> = reminderDao.observeCompletedReminders()

    suspend fun getReminderById(id: Long): ReminderEntity? = reminderDao.getReminderById(id)

    suspend fun createReminder(reminder: ReminderEntity): Pair<Long, AlarmScheduleResult> {
        val newId = reminderDao.insertReminder(reminder.copy(id = 0L, isCompleted = false))
        val persisted = reminder.copy(id = newId, isCompleted = false)
        val result = alarmScheduler.scheduleReminder(persisted)
        return newId to result
    }

    suspend fun updateReminder(reminder: ReminderEntity): AlarmScheduleResult {
        alarmScheduler.cancelReminder(reminder.id)
        reminderDao.updateReminder(reminder)
        return if (!reminder.isCompleted) {
            alarmScheduler.scheduleReminder(reminder)
        } else {
            AlarmScheduleResult.ExactScheduled
        }
    }

    suspend fun deleteReminder(reminderId: Long) {
        alarmScheduler.cancelReminder(reminderId)
        reminderDao.deleteReminderById(reminderId)
    }

    suspend fun completeReminder(reminder: ReminderEntity): AlarmScheduleResult? {
        alarmScheduler.cancelReminder(reminder.id)
        val now = System.currentTimeMillis()
        if (reminder.repeatInterval != RepeatInterval.NONE) {
            val nextTime = reminder.repeatInterval.nextOccurrenceMillis(
                currentScheduledMillis = reminder.scheduledTimeMillis,
                referenceNowMillis = now
            )
            if (nextTime != null) {
                val updatedRecurring = reminder.copy(
                    scheduledTimeMillis = nextTime,
                    isCompleted = false,
                    completedAtMillis = null
                )
                reminderDao.updateReminder(updatedRecurring)
                return alarmScheduler.scheduleReminder(updatedRecurring)
            }
        }
        reminderDao.markReminderCompleted(reminder.id, now)
        return null
    }

    suspend fun snoozeReminder(reminderId: Long, minutes: Int = 5): AlarmScheduleResult {
        val existing = reminderDao.getReminderById(reminderId)
            ?: return AlarmScheduleResult.Failed("Reminder not found.")
        val snoozedTime = System.currentTimeMillis() + minutes * 60_000L
        reminderDao.rescheduleReminder(reminderId, snoozedTime)
        val updated = existing.copy(
            scheduledTimeMillis = snoozedTime,
            isCompleted = false,
            completedAtMillis = null
        )
        return alarmScheduler.scheduleReminder(updated)
    }

    suspend fun rescheduleCompletedReminder(reminder: ReminderEntity, newTimeMillis: Long): AlarmScheduleResult {
        val updated = reminder.copy(
            scheduledTimeMillis = newTimeMillis,
            isCompleted = false,
            completedAtMillis = null
        )
        reminderDao.updateReminder(updated)
        return alarmScheduler.scheduleReminder(updated)
    }

    suspend fun scheduleFollowUpReminder(
        sourceReminder: ReminderEntity,
        delayMinutes: Int
    ): Pair<Long, AlarmScheduleResult> {
        val followUpTime = System.currentTimeMillis() + delayMinutes * 60_000L
        val followUp = ReminderEntity(
            title = "Follow-up: ${sourceReminder.title}",
            description = sourceReminder.description.ifBlank {
                "Follow-up voice reminder scheduled during your CallMate AI call."
            },
            scheduledTimeMillis = followUpTime,
            createdAtMillis = System.currentTimeMillis(),
            repeatInterval = RepeatInterval.NONE,
            ringtoneUri = sourceReminder.ringtoneUri,
            ringtoneTitle = sourceReminder.ringtoneTitle,
            voiceAnnouncementEnabled = true,
            isCompleted = false
        )
        return createReminder(followUp)
    }

    suspend fun scheduleTestCallInSeconds(seconds: Int = 30): Pair<Long, AlarmScheduleResult> {
        val triggerTime = System.currentTimeMillis() + seconds * 1_000L
        val testReminder = ReminderEntity(
            title = "Physics Assignment Check-in",
            description = "Complete the electrostatics assignment and revise the key formulas before tonight.",
            scheduledTimeMillis = triggerTime,
            createdAtMillis = System.currentTimeMillis(),
            repeatInterval = RepeatInterval.NONE,
            voiceAnnouncementEnabled = true,
            isCompleted = false,
            isTestReminder = true
        )
        return createReminder(testReminder)
    }

    suspend fun restoreAllUpcomingAlarms(nowMillis: Long = System.currentTimeMillis()): ReminderRestoreSummary {
        val active = reminderDao.getActiveUpcomingReminders()
        var exact = 0
        var fallback = 0
        var skipped = 0

        for (reminder in active) {
            val targetReminder = if (reminder.scheduledTimeMillis <= nowMillis && reminder.repeatInterval != RepeatInterval.NONE) {
                val nextTime = reminder.repeatInterval.nextOccurrenceMillis(reminder.scheduledTimeMillis, nowMillis)
                if (nextTime != null) {
                    val advanced = reminder.copy(scheduledTimeMillis = nextTime)
                    reminderDao.updateReminder(advanced)
                    advanced
                } else {
                    reminder
                }
            } else {
                reminder
            }

            when (alarmScheduler.scheduleReminder(targetReminder)) {
                is AlarmScheduleResult.ExactScheduled -> exact++
                is AlarmScheduleResult.FallbackInexactScheduled -> fallback++
                is AlarmScheduleResult.SkippedPastTime -> skipped++
                is AlarmScheduleResult.Failed -> skipped++
            }
        }
        Log.d(TAG, "Restored alarms: active=${active.size}, exact=$exact, fallback=$fallback, skipped=$skipped")
        return ReminderRestoreSummary(
            totalActive = active.size,
            exactCount = exact,
            fallbackCount = fallback,
            skippedPastCount = skipped
        )
    }
}
