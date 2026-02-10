package com.example.pesaflow.data.dao

import androidx.room.*
import com.example.pesaflow.data.model.BillReminder
import kotlinx.coroutines.flow.Flow

@Dao
interface BillReminderDao {
    @Query("SELECT * FROM bill_reminders WHERE userId = :userId ORDER BY dueDate ASC")
    fun getAllBillReminders(userId: Long): Flow<List<BillReminder>>
    
    @Query("SELECT * FROM bill_reminders WHERE userId = :userId AND isPaid = 0 ORDER BY dueDate ASC")
    fun getUnpaidBillReminders(userId: Long): Flow<List<BillReminder>>
    
    @Query("SELECT * FROM bill_reminders WHERE userId = :userId AND dueDate BETWEEN :startDate AND :endDate ORDER BY dueDate ASC")
    fun getBillRemindersByDateRange(userId: Long, startDate: Long, endDate: Long): Flow<List<BillReminder>>
    
    @Query("SELECT * FROM bill_reminders WHERE id = :id AND userId = :userId")
    suspend fun getBillReminderById(id: Long, userId: Long): BillReminder?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillReminder(billReminder: BillReminder): Long
    
    @Update
    suspend fun updateBillReminder(billReminder: BillReminder)
    
    @Delete
    suspend fun deleteBillReminder(billReminder: BillReminder)
    
    @Query("DELETE FROM bill_reminders WHERE id = :id AND userId = :userId")
    suspend fun deleteBillReminderById(id: Long, userId: Long)
}


