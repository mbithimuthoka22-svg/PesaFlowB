package com.example.pesaflow.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bill_reminders")
data class BillReminder(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long, // Link to user
    val title: String,
    val description: String? = null,
    val amount: Double,
    val dueDate: Long,
    val isRecurring: Boolean = false,
    val recurringInterval: RecurringInterval? = null,
    val isPaid: Boolean = false,
    val reminderDaysBefore: Int = 3,
    val prioritySpendingId: Long? = null // Link to priority spending
)

enum class RecurringInterval {
    WEEKLY,
    MONTHLY,
    QUARTERLY,
    YEARLY
}


