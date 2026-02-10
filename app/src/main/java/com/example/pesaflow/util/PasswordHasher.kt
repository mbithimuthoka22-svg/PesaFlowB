package com.example.pesaflow.util

import java.security.MessageDigest
import java.util.*

object PasswordHasher {
    
    /**
     * Hash a password using SHA-256 with salt
     * In production, consider using bcrypt or Argon2 for better security
     */
    fun hashPassword(password: String, salt: String? = null): String {
        val actualSalt = salt ?: generateSalt()
        val saltedPassword = password + actualSalt
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(saltedPassword.toByteArray())
        return Base64.getEncoder().encodeToString(hashBytes) + ":" + actualSalt
    }
    
    /**
     * Verify a password against a stored hash
     */
    fun verifyPassword(password: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        
        val salt = parts[1]
        val hashToVerify = hashPassword(password, salt)
        return hashToVerify == storedHash
    }
    
    private fun generateSalt(): String {
        val random = Random()
        val saltBytes = ByteArray(16)
        random.nextBytes(saltBytes)
        return Base64.getEncoder().encodeToString(saltBytes)
    }
}

