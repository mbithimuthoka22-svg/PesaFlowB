package com.example.pesaflow.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val email: String,
    val passwordHash: String, // Hashed password
    val phoneNumber: String? = null,
    val monthlyBudget: Double = 0.0,
    val currency: String = "KES"
)


