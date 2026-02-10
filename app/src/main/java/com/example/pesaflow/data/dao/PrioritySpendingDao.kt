package com.example.pesaflow.data.dao

import androidx.room.*
import com.example.pesaflow.data.model.PrioritySpending
import kotlinx.coroutines.flow.Flow

@Dao
interface PrioritySpendingDao {
    @Query("SELECT * FROM priority_spendings WHERE userId = :userId ORDER BY monthlyBudget DESC")
    fun getAllPrioritySpendings(userId: Long): Flow<List<PrioritySpending>>
    
    @Query("SELECT * FROM priority_spendings WHERE id = :id AND userId = :userId")
    suspend fun getPrioritySpendingById(id: Long, userId: Long): PrioritySpending?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrioritySpending(prioritySpending: PrioritySpending): Long
    
    @Update
    suspend fun updatePrioritySpending(prioritySpending: PrioritySpending)
    
    @Delete
    suspend fun deletePrioritySpending(prioritySpending: PrioritySpending)
    
    @Query("DELETE FROM priority_spendings WHERE id = :id AND userId = :userId")
    suspend fun deletePrioritySpendingById(id: Long, userId: Long)
}


