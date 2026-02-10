package com.example.pesaflow.data.database

import androidx.room.TypeConverter
import com.example.pesaflow.data.model.RecurringInterval

class RecurringIntervalConverter {
    @TypeConverter
    fun fromRecurringInterval(value: RecurringInterval?): String? {
        return value?.name
    }

    @TypeConverter
    fun toRecurringInterval(value: String?): RecurringInterval? {
        return value?.let { RecurringInterval.valueOf(it) }
    }
}