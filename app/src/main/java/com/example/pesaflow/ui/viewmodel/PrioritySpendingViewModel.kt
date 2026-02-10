package com.example.pesaflow.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pesaflow.data.model.PrioritySpending
import com.example.pesaflow.data.repository.PrioritySpendingRepository
import com.example.pesaflow.util.AuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PrioritySpendingViewModel(
    private val prioritySpendingRepository: PrioritySpendingRepository,
    private val context: Context
) : ViewModel() {
    
    private val _prioritySpendings = MutableStateFlow<List<PrioritySpending>>(emptyList())
    val prioritySpendings: StateFlow<List<PrioritySpending>> = _prioritySpendings.asStateFlow()
    
    private val userId: Long?
        get() = AuthManager.getLoggedInUserId(context)
    
    private var currentJob: kotlinx.coroutines.Job? = null
    private var lastUserId: Long? = null
    
    init {
        // Don't load immediately - wait for user to be logged in
        // loadPrioritySpendings() will be called via reload() after login
        // Initialize lastUserId from AuthManager if user is already logged in
        lastUserId = userId
    }
    
    fun clearData() {
        // Called when user logs out to reset state
        currentJob?.cancel()
        _prioritySpendings.value = emptyList()
        lastUserId = null
        android.util.Log.d("PrioritySpendingViewModel", "Data cleared, lastUserId reset to null")
    }
    
    fun reload() {
        // Always clear data first
        currentJob?.cancel()
        _prioritySpendings.value = emptyList()
        
        val currentUserId = userId
        android.util.Log.d("PrioritySpendingViewModel", "reload() called - currentUserId: $currentUserId, lastUserId: $lastUserId")
        
        // Update last userId BEFORE loading
        lastUserId = currentUserId
        
        // Small delay to ensure AuthManager state is updated and previous Flow collection is cancelled
        viewModelScope.launch {
            kotlinx.coroutines.delay(200) // Increased delay to ensure AuthManager state is saved
            // Double-check userId after delay
            val checkUserId = userId
            android.util.Log.d("PrioritySpendingViewModel", "After delay - checkUserId: $checkUserId")
            if (checkUserId != null && checkUserId == currentUserId) {
                loadPrioritySpendings()
            } else {
                android.util.Log.w("PrioritySpendingViewModel", "UserId mismatch or null after delay, clearing data")
                _prioritySpendings.value = emptyList()
            }
        }
    }
    
    private fun loadPrioritySpendings() {
        val currentUserId = userId ?: run {
            // Clear data if no user is logged in
            _prioritySpendings.value = emptyList()
            return
        }
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            prioritySpendingRepository.getAllPrioritySpendings(currentUserId).collect { spendings ->
                // Double-check userId hasn't changed during collection
                val checkUserId = userId
                if (checkUserId != currentUserId) {
                    android.util.Log.w("PrioritySpendingViewModel", "UserId changed from $currentUserId to $checkUserId during collection, ignoring data")
                    return@collect
                }
                // Defensive filtering: ensure only current user's priority spendings are shown
                val filteredList = spendings.filter { it.userId == currentUserId }
                _prioritySpendings.value = filteredList
            }
        }
    }
    
    fun addPrioritySpending(name: String, category: String, monthlyBudget: Double, description: String?) {
        val currentUserId = userId ?: return
        viewModelScope.launch {
            val prioritySpending = PrioritySpending(
                userId = currentUserId,
                name = name,
                category = category,
                monthlyBudget = monthlyBudget,
                description = description
            )
            prioritySpendingRepository.insertPrioritySpending(prioritySpending)
        }
    }
    
    fun updatePrioritySpending(prioritySpending: PrioritySpending) {
        viewModelScope.launch {
            prioritySpendingRepository.updatePrioritySpending(prioritySpending)
        }
    }
    
    fun deletePrioritySpending(prioritySpending: PrioritySpending) {
        viewModelScope.launch {
            prioritySpendingRepository.deletePrioritySpending(prioritySpending)
        }
    }
}

class PrioritySpendingViewModelFactory(
    private val prioritySpendingRepository: PrioritySpendingRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PrioritySpendingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PrioritySpendingViewModel(prioritySpendingRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


