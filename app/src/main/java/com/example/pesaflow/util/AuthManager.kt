package com.example.pesaflow.util

import android.util.Log
import android.content.Context
import android.content.SharedPreferences
import com.example.pesaflow.data.model.User

object AuthManager {
    private const val PREFS_NAME = "pesaflow_auth"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_USER_EMAIL = "user_email"
    private const val KEY_USER_ID = "user_id"
    
    private fun getSharedPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    fun saveLoginState(context: Context, user: User) {
        val prefs = getSharedPreferences(context)
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_USER_EMAIL, user.email)
            putLong(KEY_USER_ID, user.id)
            commit() // Use commit() instead of apply() for immediate persistence
        }
        Log.d("AuthManager", "Saved login state for userId: ${user.id}, email: ${user.email}")
    }
    
    fun clearLoginState(context: Context) {
        val prefs = getSharedPreferences(context)
        prefs.edit().clear().apply()
    }
    
    fun isLoggedIn(context: Context): Boolean {
        val prefs = getSharedPreferences(context)
        return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }
    
    fun getLoggedInUserId(context: Context): Long? {
        val prefs = getSharedPreferences(context)
        return if (prefs.getBoolean(KEY_IS_LOGGED_IN, false)) {
            prefs.getLong(KEY_USER_ID, -1).takeIf { it != -1L }
        } else {
            null
        }
    }
    
    fun getLoggedInUserEmail(context: Context): String? {
        val prefs = getSharedPreferences(context)
        return if (prefs.getBoolean(KEY_IS_LOGGED_IN, false)) {
            prefs.getString(KEY_USER_EMAIL, null)
        } else {
            null
        }
    }
}

