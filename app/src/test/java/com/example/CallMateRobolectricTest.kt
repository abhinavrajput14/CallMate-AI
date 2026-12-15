package com.example

import android.app.AlarmManager
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.AssistantLanguage
import com.example.data.RepeatInterval
import com.example.database.CallMateDatabase
import com.example.database.ReminderEntity
import com.example.notifications.NotificationHelper
import com.example.repository.ReminderRepository
import com.example.scheduler.AlarmScheduleResult
import com.example.scheduler.AlarmScheduler
import com.example.scheduler.ReminderAlarmScheduler
import com.example.voice.VoiceScriptGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CallMateRobolectricTest {

    private lateinit var context: Context
    private lateinit var database: CallMateDatabase
    private lateinit var scheduler: ReminderAlarmScheduler
    private lateinit var repository: ReminderRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, CallMateDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        scheduler = ReminderAlarmScheduler(context)
        repository = ReminderRepository(database.reminderDao(), scheduler)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun appName_isCallMateAI() {
        assertEquals("CallMate AI", context.getString(R.string.app_name))
    }

    @Test
    fun createEditDeleteReminder_persistsInRoomAndUpdatesAlarms() = runTest {
        val futureTime = System.currentTimeMillis() + 600_000L
        val (id, result) = repository.createReminder(
            ReminderEntity(
                title = "Complete Physics Assignment",
                description = "Complete the electrostatics assignment and revise the formulas.",
                scheduledTimeMillis = futureTime
            )
        )

        assertTrue(id > 0L)
        assertTrue(
            result is AlarmScheduleResult.ExactScheduled ||
                result is AlarmScheduleResult.FallbackInexactScheduled
        )

        val stored = repository.getReminderById(id)
        assertNotNull(stored)
        assertEquals("Complete Physics Assignment", stored?.title)

        // Edit reminder
        val edited = stored!!.copy(
            title = "Physics & Electrostatics Revision",
            scheduledTimeMillis = futureTime + 300_000L
        )
        repository.updateReminder(edited)
        val afterEdit = repository.getReminderById(id)
        assertEquals("Physics & Electrostatics Revision", afterEdit?.title)

        // Delete reminder
        repository.deleteReminder(id)
        val upcoming = repository.upcomingReminders.first()
        assertTrue(upcoming.isEmpty())
    }

    @Test
    fun exactAlarmDenied_fallsBackHonestInexactSchedule() = runTest {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)

        val futureTime = System.currentTimeMillis() + 120_000L
        val (_, result) = repository.createReminder(
            ReminderEntity(
                title = "Fallback Timing Test",
                scheduledTimeMillis = futureTime
            )
        )

        assertTrue(result is AlarmScheduleResult.FallbackInexactScheduled)
    }

    @Test
    fun exactAlarmGranted_schedulesExactAlarm() = runTest {
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val futureTime = System.currentTimeMillis() + 120_000L
        val (_, result) = repository.createReminder(
            ReminderEntity(
                title = "Exact Timing Test",
                scheduledTimeMillis = futureTime
            )
        )

        assertEquals(AlarmScheduleResult.ExactScheduled, result)
    }

    @Test
    fun recurringReminder_advancesToNextOccurrenceWhenCompleted() = runTest {
        val baseTime = System.currentTimeMillis() + 60_000L
        val (id, _) = repository.createReminder(
            ReminderEntity(
                title = "Daily Chemistry Revision",
                scheduledTimeMillis = baseTime,
                repeatInterval = RepeatInterval.DAILY
            )
        )
        val saved = repository.getReminderById(id)!!
        repository.completeReminder(saved)

        val updated = repository.getReminderById(id)!!
        assertFalse(updated.isCompleted)
        assertTrue(updated.scheduledTimeMillis > baseTime)
    }

    @Test
    fun restoreAllUpcomingAlarms_reSchedulesActiveRemindersAfterReboot() = runTest {
        val recordedIds = mutableListOf<Long>()
        val fakeScheduler = object : AlarmScheduler {
            override fun scheduleReminder(reminder: ReminderEntity): AlarmScheduleResult {
                recordedIds.add(reminder.id)
                return AlarmScheduleResult.ExactScheduled
            }

            override fun cancelReminder(reminderId: Long) = Unit
        }
        val repo = ReminderRepository(database.reminderDao(), fakeScheduler)

        val future1 = System.currentTimeMillis() + 300_000L
        val future2 = System.currentTimeMillis() + 900_000L
        val (id1, _) = repo.createReminder(ReminderEntity(title = "Task 1", scheduledTimeMillis = future1))
        val (id2, _) = repo.createReminder(ReminderEntity(title = "Task 2", scheduledTimeMillis = future2))
        recordedIds.clear()

        val summary = repo.restoreAllUpcomingAlarms()
        assertEquals(2, summary.totalActive)
        assertEquals(2, summary.exactCount)
        assertEquals(listOf(id1, id2), recordedIds)
    }

    @Test
    fun voiceScriptGenerator_dynamicallyInjectsReminderTitleDescriptionAndTime() {
        val scheduled = System.currentTimeMillis() + 3_600_000L
        val reminder = ReminderEntity(
            id = 42L,
            title = "Complete Physics Assignment",
            description = "Revise Gauss law and electrostatics formulas",
            scheduledTimeMillis = scheduled,
            createdAtMillis = System.currentTimeMillis() - 86_400_000L
        )

        val hinglish = VoiceScriptGenerator.generateAnnouncement(reminder, AssistantLanguage.HINGLISH)
        assertTrue(hinglish.contains("Complete Physics Assignment"))
        assertTrue(hinglish.contains("Revise Gauss law and electrostatics formulas"))
        assertTrue(hinglish.contains("kal"))

        val english = VoiceScriptGenerator.generateAnnouncement(reminder, AssistantLanguage.ENGLISH)
        assertTrue(english.contains("Complete Physics Assignment"))
        assertTrue(english.contains("yesterday"))
    }

    @Test
    fun incomingCallNotification_includesFullScreenIntentAndActions() {
        val reminder = ReminderEntity(
            id = 7L,
            title = "30s Test Call",
            scheduledTimeMillis = System.currentTimeMillis() + 30_000L
        )
        val notification = NotificationHelper.buildIncomingCallNotification(context, reminder)
        assertNotNull(notification.fullScreenIntent)
        assertEquals(2, notification.actions?.size)
    }

    @Test
    fun datePickerUtcConversion_preservesExactLocalDayInIST() {
        com.example.utils.DateTimeFormatterUtil.applyTimeZoneOption(com.example.data.TimeZoneOption.IST)
        // 16 Dec 2026 at 00:30 AM IST (which is 15 Dec 2026 19:00 UTC)
        val cal = com.example.utils.DateTimeFormatterUtil.calendarFor().apply {
            set(2026, java.util.Calendar.DECEMBER, 16, 0, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val utcPickerDate = com.example.utils.DateTimeFormatterUtil.localMillisToUtcPickerDate(cal.timeInMillis)
        val merged = com.example.utils.DateTimeFormatterUtil.mergeUtcDateWithLocalTime(utcPickerDate, cal.timeInMillis)

        assertEquals("16 December 2026", com.example.utils.DateTimeFormatterUtil.formatDate(merged))
        assertEquals("12:30 AM", com.example.utils.DateTimeFormatterUtil.formatTime(merged))
    }
}
