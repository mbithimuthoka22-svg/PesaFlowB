package com.example.pesaflow.data.repository

import com.example.pesaflow.data.dao.TransactionDao
import com.example.pesaflow.data.model.Transaction
import com.example.pesaflow.data.model.TransactionType
import kotlinx.coroutines.flow.Flow

class TransactionRepository(private val transactionDao: TransactionDao) {
    fun getAllTransactions(userId: Long): Flow<List<Transaction>> = transactionDao.getAllTransactions(userId)
    
    fun getTransactionsByType(userId: Long, type: TransactionType): Flow<List<Transaction>> = 
        transactionDao.getTransactionsByType(userId, type)
    
    fun getTransactionsByDateRange(userId: Long, startDate: Long, endDate: Long): Flow<List<Transaction>> = 
        transactionDao.getTransactionsByDateRange(userId, startDate, endDate)
    
    fun getTransactionsByCategory(userId: Long, category: String): Flow<List<Transaction>> = 
        transactionDao.getTransactionsByCategory(userId, category)
    
    suspend fun getTotalByTypeAndDateRange(userId: Long, type: TransactionType, startDate: Long, endDate: Long): Double = 
        transactionDao.getTotalByTypeAndDateRange(userId, type, startDate, endDate) ?: 0.0
    
    fun getUnprocessedTransactions(userId: Long): Flow<List<Transaction>> = 
        transactionDao.getUnprocessedTransactions(userId)
    
    suspend fun insertTransaction(transaction: Transaction): Long = 
        transactionDao.insertTransaction(transaction)
    
    suspend fun updateTransaction(transaction: Transaction) = 
        transactionDao.updateTransaction(transaction)
    
    suspend fun deleteTransaction(transaction: Transaction) = 
        transactionDao.deleteTransaction(transaction)
}


