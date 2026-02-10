package com.example.pesaflow.data.repository

import com.example.pesaflow.data.dao.BillReminderDao
import com.example.pesaflow.data.model.BillReminder
import kotlinx.coroutines.flow.Flow

class BillReminderRepository(private val billReminderDao: BillReminderDao) {
    fun getAllBillReminders(userId: Long): Flow<List<BillReminder>> = 
        billReminderDao.getAllBillReminders(userId)
    
    fun getUnpaidBillReminders(userId: Long): Flow<List<BillReminder>> = 
        billReminderDao.getUnpaidBillReminders(userId)
    
    fun getBillRemindersByDateRange(userId: Long, startDate: Long, endDate: Long): Flow<List<BillReminder>> = 
        billReminderDao.getBillRemindersByDateRange(userId, startDate, endDate)
    
    suspend fun getBillReminderById(id: Long, userId: Long): BillReminder? = 
        billReminderDao.getBillReminderById(id, userId)
    
    suspend fun insertBillReminder(billReminder: BillReminder): Long = 
        billReminderDao.insertBillReminder(billReminder)
    
    suspend fun updateBillReminder(billReminder: BillReminder) = 
        billReminderDao.updateBillReminder(billReminder)
    
    suspend fun deleteBillReminder(billReminder: BillReminder) = 
        billReminderDao.deleteBillReminder(billReminder)
}


