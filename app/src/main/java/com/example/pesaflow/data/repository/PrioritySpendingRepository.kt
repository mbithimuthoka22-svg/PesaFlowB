package com.example.pesaflow.data.repository

import com.example.pesaflow.data.dao.PrioritySpendingDao
import com.example.pesaflow.data.model.PrioritySpending
import kotlinx.coroutines.flow.Flow

class PrioritySpendingRepository(private val prioritySpendingDao: PrioritySpendingDao) {
    fun getAllPrioritySpendings(userId: Long): Flow<List<PrioritySpending>> = 
        prioritySpendingDao.getAllPrioritySpendings(userId)
    
    suspend fun getPrioritySpendingById(id: Long, userId: Long): PrioritySpending? = 
        prioritySpendingDao.getPrioritySpendingById(id, userId)
    
    suspend fun insertPrioritySpending(prioritySpending: PrioritySpending): Long = 
        prioritySpendingDao.insertPrioritySpending(prioritySpending)
    
    suspend fun updatePrioritySpending(prioritySpending: PrioritySpending) = 
        prioritySpendingDao.updatePrioritySpending(prioritySpending)
    
    suspend fun deletePrioritySpending(prioritySpending: PrioritySpending) = 
        prioritySpendingDao.deletePrioritySpending(prioritySpending)
}


