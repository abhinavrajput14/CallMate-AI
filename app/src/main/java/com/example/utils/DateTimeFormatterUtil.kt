package com.example.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.TimeZoneOption
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object DateTimeFormatterUtil {

    @Volatile
    var activeTimeZone: TimeZone = TimeZoneOption.IST.resolveTimeZone()
        private set

    fun applyTimeZoneOption(option: TimeZoneOption) {
        activeTimeZone = option.resolveTimeZone()
    }

    fun calendarFor(millis: Long = System.currentTimeMillis()): Calendar {
        return Calendar.getInstance(activeTimeZone).apply {
            timeInMillis = millis
        }
    }

    /**
     * Converts local epoch millis (in [activeTimeZone]) to UTC midnight epoch millis
     * required by Material 3 DatePicker's initialSelectedDateMillis so the selected
     * calendar day is never shifted by a day.
     */
    fun localMillisToUtcPickerDate(localMillis: Long): Long {
        val localCal = calendarFor(localMillis)
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Merges a UTC midnight date returned by Material 3 DatePicker with the existing
     * hour & minute in [activeTimeZone].
     */
    fun mergeUtcDateWithLocalTime(utcDateMillis: Long, existingLocalMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcDateMillis
        }
        val localCal = calendarFor(existingLocalMillis)
        localCal.set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
        localCal.set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
        localCal.set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
        localCal.set(Calendar.SECOND, 0)
        localCal.set(Calendar.MILLISECOND, 0)
        return localCal.timeInMillis
    }

    private fun createFormatter(pattern: String, locale: Locale): SimpleDateFormat {
        return SimpleDateFormat(pattern, locale).apply {
            timeZone = activeTimeZone
        }
    }

    fun formatTime(millis: Long, locale: Locale = Locale.US): String {
        return createFormatter("h:mm a", locale).format(Date(millis))
    }

    fun formatTime24OrShort(millis: Long, locale: Locale = Locale.US): String {
        return createFormatter("h:mm", locale).format(Date(millis))
    }

    fun formatDate(millis: Long, locale: Locale = Locale.US): String {
        return createFormatter("d MMMM yyyy", locale).format(Date(millis))
    }

    fun formatShortDate(millis: Long, locale: Locale = Locale.US): String {
        return createFormatter("EEE, d MMM", locale).format(Date(millis))
    }

    fun formatFullClockHeader(millis: Long, locale: Locale = Locale.US): String {
        val tzShort = activeTimeZone.getDisplayName(
            activeTimeZone.inDaylightTime(Date(millis)),
            TimeZone.SHORT,
            Locale.US
        )
        val dateTime = createFormatter("EEE, d MMM yyyy • h:mm:ss a", locale).format(Date(millis))
        return "$dateTime $tzShort"
    }

    fun formatDateTime(millis: Long, locale: Locale = Locale.US): String {
        return createFormatter("d MMM yyyy, h:mm a", locale).format(Date(millis))
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        val calA = calendarFor(millisA)
        val calB = calendarFor(millisB)
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun isYesterday(targetMillis: Long, referenceNowMillis: Long = System.currentTimeMillis()): Boolean {
        val yesterday = calendarFor(referenceNowMillis).apply {
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return isSameDay(targetMillis, yesterday.timeInMillis)
    }

    fun isTomorrow(targetMillis: Long, referenceNowMillis: Long = System.currentTimeMillis()): Boolean {
        val tomorrow = calendarFor(referenceNowMillis).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }
        return isSameDay(targetMillis, tomorrow.timeInMillis)
    }

    fun getRelativeDayLabel(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        return when {
            isSameDay(targetMillis, nowMillis) -> "Today"
            isTomorrow(targetMillis, nowMillis) -> "Tomorrow"
            isYesterday(targetMillis, nowMillis) -> "Yesterday"
            else -> formatShortDate(targetMillis)
        }
    }

    fun getTimeOfDayGreeting(nowMillis: Long = System.currentTimeMillis()): String {
        val hour = calendarFor(nowMillis).get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Hello"
        }
    }

    fun formatCountdown(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) return "Due now"
        val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(diff)
        val days = TimeUnit.SECONDS.toDays(totalSeconds)
        val hours = TimeUnit.SECONDS.toHours(totalSeconds) % 24
        val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds) % 60
        val seconds = totalSeconds % 60
        return when {
            days > 0 -> "in ${days}d ${hours}h"
            hours > 0 -> "in ${hours}h ${minutes}m"
            minutes > 0 -> "in ${minutes}m ${seconds}s"
            else -> "in ${seconds}s"
        }
    }

    fun formatCallDuration(elapsedSeconds: Long): String {
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
