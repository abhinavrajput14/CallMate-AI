package com.example.utils

import android.content.Context
import com.example.ai.CallMateAiAssistant
import com.example.data.SettingsDataStore
import com.example.database.CallMateDatabase
import com.example.repository.ReminderRepository
import com.example.scheduler.ReminderAlarmScheduler

class CallMateContainer(appContext: Context) {
    val database: CallMateDatabase by lazy {
        CallMateDatabase.getInstance(appContext)
    }

    val alarmScheduler: ReminderAlarmScheduler by lazy {
        ReminderAlarmScheduler(appContext)
    }

    val reminderRepository: ReminderRepository by lazy {
        ReminderRepository(
            reminderDao = database.reminderDao(),
            alarmScheduler = alarmScheduler
        )
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    val aiAssistant: CallMateAiAssistant by lazy {
        CallMateAiAssistant()
    }
}

object CallMateServiceLocator {
    @Volatile
    private var instance: CallMateContainer? = null

    fun get(context: Context): CallMateContainer {
        return instance ?: synchronized(this) {
            instance ?: CallMateContainer(context.applicationContext).also { instance = it }
        }
    }
}
