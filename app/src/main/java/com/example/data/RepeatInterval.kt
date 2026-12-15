package com.example.data

import com.example.utils.DateTimeFormatterUtil
import java.util.Calendar

enum class RepeatInterval(val label: String, val shortLabel: String) {
    NONE("Does not repeat", "Once"),
    DAILY("Every day", "Daily"),
    WEEKDAYS("Weekdays (Mon–Fri)", "Weekdays"),
    WEEKLY("Every week", "Weekly"),
    MONTHLY("Every month", "Monthly");

    fun nextOccurrenceMillis(currentScheduledMillis: Long, referenceNowMillis: Long = System.currentTimeMillis()): Long? {
        if (this == NONE) return null
        val calendar = DateTimeFormatterUtil.calendarFor(currentScheduledMillis)
        var guard = 0
        do {
            when (this) {
                DAILY -> calendar.add(Calendar.DAY_OF_YEAR, 1)
                WEEKDAYS -> {
                    do {
                        calendar.add(Calendar.DAY_OF_YEAR, 1)
                        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
                    } while (dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY)
                }
                WEEKLY -> calendar.add(Calendar.WEEK_OF_YEAR, 1)
                MONTHLY -> calendar.add(Calendar.MONTH, 1)
                NONE -> return null
            }
            guard++
        } while (calendar.timeInMillis <= referenceNowMillis && guard < 1000)
        return calendar.timeInMillis
    }

    companion object {
        fun fromName(name: String?): RepeatInterval =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}
