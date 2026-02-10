package com.example.pesaflow.data.database

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseProvider {
    private var database: AppDatabase? = null
    
    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(database: SupportSQLiteDatabase) {
            // SQLite doesn't support adding NOT NULL columns directly, so we:
            // 1. Add column as nullable
            // 2. Set default value
            // 3. Delete orphaned data
            // 4. Make it NOT NULL (by recreating table if needed, but for simplicity we'll keep it nullable in migration)
            
            // Add userId column to transactions table (nullable first)
            database.execSQL("ALTER TABLE transactions ADD COLUMN userId INTEGER DEFAULT -1")
            // Add userId column to bill_reminders table
            database.execSQL("ALTER TABLE bill_reminders ADD COLUMN userId INTEGER DEFAULT -1")
            // Add userId column to priority_spendings table
            database.execSQL("ALTER TABLE priority_spendings ADD COLUMN userId INTEGER DEFAULT -1")
            // Delete orphaned data (data without valid userId)
            database.execSQL("DELETE FROM transactions WHERE userId = -1 OR userId IS NULL")
            database.execSQL("DELETE FROM bill_reminders WHERE userId = -1 OR userId IS NULL")
            database.execSQL("DELETE FROM priority_spendings WHERE userId = -1 OR userId IS NULL")
        }
    }
    
    fun getDatabase(context: Context): AppDatabase {
        return database ?: Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "pesaflow_database"
        )
        .addMigrations(MIGRATION_3_4)
        .fallbackToDestructiveMigration() // For development - remove in production
        .build().also {
            database = it
        }
    }
}


