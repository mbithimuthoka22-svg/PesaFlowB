package com.example.pesaflow.data.repository

import com.example.pesaflow.data.dao.UserDao
import com.example.pesaflow.data.model.User
import com.example.pesaflow.util.PasswordHasher
import kotlinx.coroutines.flow.Flow

class UserRepository(private val userDao: UserDao) {
    fun getUser(): Flow<User?> = userDao.getUser()

    fun getUserByIdFlow(userId: Long): Flow<User?> = userDao.getUserByIdFlow(userId)
    
    suspend fun getAllUsers(): List<User> = userDao.getAllUsers()
    
    fun getAllUsersFlow(): Flow<List<User>> = userDao.getAllUsersFlow()
    
    suspend fun getUserByEmail(email: String): User? = userDao.getUserByEmail(email)
    
    suspend fun getUserByPhoneNumber(phoneNumber: String): User? = userDao.getUserByPhoneNumber(phoneNumber)
    
    suspend fun authenticateUser(email: String, password: String): User? {
        val user = userDao.getUserByEmail(email) ?: return null
        return if (PasswordHasher.verifyPassword(password, user.passwordHash)) {
            user
        } else {
            null
        }
    }
    
    suspend fun insertUser(user: User): Long = userDao.insertUser(user)
    
    suspend fun registerUser(
        name: String,
        email: String,
        password: String,
        phoneNumber: String? = null,
        monthlyBudget: Double = 0.0,
        currency: String = "KES"
    ): User {
        val passwordHash = PasswordHasher.hashPassword(password)
        val userToInsert = User(
            name = name,
            email = email,
            passwordHash = passwordHash,
            phoneNumber = phoneNumber,
            monthlyBudget = monthlyBudget,
            currency = currency
        )
        val newId = userDao.insertUser(userToInsert)
        return userToInsert.copy(id = newId)
    }
    
    suspend fun updateUser(user: User) = userDao.updateUser(user)
    
    suspend fun updatePassword(user: User, newPassword: String) {
        val updatedUser = user.copy(passwordHash = PasswordHasher.hashPassword(newPassword))
        userDao.updateUser(updatedUser)
    }
    
    suspend fun deleteUser() = userDao.deleteUser()
}


