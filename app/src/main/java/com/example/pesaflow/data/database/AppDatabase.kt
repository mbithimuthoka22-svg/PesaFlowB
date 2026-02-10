package com.example.pesaflow.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.pesaflow.data.dao.*
import com.example.pesaflow.data.model.*

@Database(
    entities = [User::class, Transaction::class, PrioritySpending::class, BillReminder::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun transactionDao(): TransactionDao
    abstract fun prioritySpendingDao(): PrioritySpendingDao
    abstract fun billReminderDao(): BillReminderDao
}


