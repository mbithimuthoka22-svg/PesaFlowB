package com.example.pesaflow.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long, // Link to user
    val amount: Double,
    val type: TransactionType,
    val category: String,
    val description: String,
    val date: Long = System.currentTimeMillis(),
    val source: TransactionSource = TransactionSource.MANUAL,
    val smsBody: String? = null,
    val isProcessed: Boolean = false
)

enum class TransactionType {
    INCOME,
    EXPENSE
}

enum class TransactionSource {
    MANUAL,
    SMS,
    SPECIAL_CODE
}


