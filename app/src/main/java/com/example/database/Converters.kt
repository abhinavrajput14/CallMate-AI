package com.example.database

import androidx.room.TypeConverter
import com.example.data.RepeatInterval

class Converters {
    @TypeConverter
    fun fromRepeatInterval(value: RepeatInterval): String = value.name

    @TypeConverter
    fun toRepeatInterval(value: String): RepeatInterval = RepeatInterval.fromName(value)
}
