package com.example.pesaflow.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "priority_spendings")
data class PrioritySpending(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: Long, // Link to user
    val name: String,
    val category: String,
    val monthlyBudget: Double,
    val description: String? = null
)


