package com.example.pesaflow.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pesaflow.data.model.User
import com.example.pesaflow.data.repository.UserRepository
import com.example.pesaflow.util.AuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UserViewModel(
    private val userRepository: UserRepository,
    private val context: Context
) : ViewModel() {
    
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()
    
    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()
    
    private val _passwordRecoveryMessage = MutableStateFlow<String?>(null)
    val passwordRecoveryMessage: StateFlow<String?> = _passwordRecoveryMessage.asStateFlow()
    
    private val _isAuthenticated = MutableStateFlow<Boolean>(AuthManager.isLoggedIn(context))
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()
    
    init {
        // IMPORTANT:
        // Do NOT observe userRepository.getUser() because it returns "SELECT * FROM users LIMIT 1"
        // which is the first user in the DB (causes account mix-ups).
        //
        // Instead, if already logged in, load the logged-in user by id.
        val loggedInUserId = AuthManager.getLoggedInUserId(context)
        if (loggedInUserId != null) {
            viewModelScope.launch {
                userRepository.getUserByIdFlow(loggedInUserId).collect { user ->
                    _user.value = user
                }
            }
        }
    }
    
    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _loginError.value = null
            val user = userRepository.authenticateUser(email, password)
            if (user != null) {
                _user.value = user
                AuthManager.saveLoginState(context, user)
                _isAuthenticated.value = true
                // Small delay to ensure AuthManager state is persisted before reloading ViewModels
                kotlinx.coroutines.delay(100)
                android.util.Log.d("UserViewModel", "Login successful for userId: ${user.id}, email: ${user.email}")
                onSuccess()
            } else {
                _loginError.value = "Invalid email or password"
            }
        }
    }
    
    fun register(
        name: String,
        email: String,
        password: String,
        phoneNumber: String?,
        monthlyBudget: Double,
        currency: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _loginError.value = null
            // Check if user already exists
            val existingUser = userRepository.getUserByEmail(email)
            if (existingUser != null) {
                onError("User with this email already exists")
                return@launch
            }
            
            try {
                val user = userRepository.registerUser(
                    name = name,
                    email = email,
                    password = password,
                    phoneNumber = phoneNumber,
                    monthlyBudget = monthlyBudget,
                    currency = currency
                )
                _user.value = user
                AuthManager.saveLoginState(context, user)
                _isAuthenticated.value = true
                // Small delay to ensure AuthManager state is persisted before reloading ViewModels
                kotlinx.coroutines.delay(100)
                android.util.Log.d("UserViewModel", "Registration successful for userId: ${user.id}, email: ${user.email}")
                onSuccess()
            } catch (e: Exception) {
                onError("Registration failed: ${e.message}")
            }
        }
    }
    
    fun logout() {
        viewModelScope.launch {
            AuthManager.clearLoginState(context)
            _isAuthenticated.value = false
            _user.value = null
        }
    }
    
    fun saveUser(name: String, email: String, phoneNumber: String?, monthlyBudget: Double, currency: String) {
        viewModelScope.launch {
            val currentUser = _user.value
            if (currentUser != null) {
                val updatedUser = currentUser.copy(
                    name = name,
                    email = email,
                    phoneNumber = phoneNumber,
                    monthlyBudget = monthlyBudget,
                    currency = currency
                )
                userRepository.updateUser(updatedUser)
            }
        }
    }
    
    fun updateUser(user: User) {
        viewModelScope.launch {
            userRepository.updateUser(user)
        }
    }
    
    fun recoverPasswordByEmail(email: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _passwordRecoveryMessage.value = null
            val user = userRepository.getUserByEmail(email)
            if (user != null) {
                // In a real app, you would send a password reset link via email
                // For now, we'll show a message with instructions
                val message = "Password recovery instructions have been sent to ${user.email}. " +
                        "Please check your email to reset your password."
                _passwordRecoveryMessage.value = message
                onSuccess(message)
            } else {
                val error = "No account found with this email address."
                _passwordRecoveryMessage.value = error
                onError(error)
            }
        }
    }
    
    fun recoverPasswordByPhone(phoneNumber: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _passwordRecoveryMessage.value = null
            val user = userRepository.getUserByPhoneNumber(phoneNumber)
            if (user != null) {
                // In a real app, you would send an SMS with reset code
                // For now, we'll show a message with instructions
                val message = "Password recovery code has been sent to ${user.phoneNumber}. " +
                        "Please check your SMS to reset your password."
                _passwordRecoveryMessage.value = message
                onSuccess(message)
            } else {
                val error = "No account found with this phone number."
                _passwordRecoveryMessage.value = error
                onError(error)
            }
        }
    }
    
    fun resetPassword(email: String, newPassword: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            _passwordRecoveryMessage.value = null
            val user = userRepository.getUserByEmail(email)
            if (user != null) {
                if (newPassword.length < 6) {
                    val error = "Password must be at least 6 characters"
                    _passwordRecoveryMessage.value = error
                    onError(error)
                    return@launch
                }
                userRepository.updatePassword(user, newPassword)
                _passwordRecoveryMessage.value = "Password has been reset successfully. You can now login."
                onSuccess()
            } else {
                val error = "User not found"
                _passwordRecoveryMessage.value = error
                onError(error)
            }
        }
    }
}

class UserViewModelFactory(
    private val userRepository: UserRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(UserViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return UserViewModel(userRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


