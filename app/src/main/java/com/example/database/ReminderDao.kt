package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminders ORDER BY scheduledTimeMillis ASC")
    fun observeAllReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isCompleted = 0 ORDER BY scheduledTimeMillis ASC")
    fun observeUpcomingReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE isCompleted = 1 ORDER BY COALESCE(completedAtMillis, scheduledTimeMillis) DESC")
    fun observeCompletedReminders(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders WHERE isCompleted = 0 ORDER BY scheduledTimeMillis ASC")
    suspend fun getActiveUpcomingReminders(): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: Long)

    @Query("UPDATE reminders SET isCompleted = 1, completedAtMillis = :completedAt WHERE id = :id")
    suspend fun markReminderCompleted(id: Long, completedAt: Long)

    @Query("UPDATE reminders SET isCompleted = 0, completedAtMillis = NULL, scheduledTimeMillis = :newTimeMillis WHERE id = :id")
    suspend fun rescheduleReminder(id: Long, newTimeMillis: Long)
}
