package com.example.pesaflow.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pesaflow.data.model.BillReminder
import com.example.pesaflow.data.model.PrioritySpending
import com.example.pesaflow.data.model.RecurringInterval
import com.example.pesaflow.data.repository.BillReminderRepository
import com.example.pesaflow.data.repository.PrioritySpendingRepository
import com.example.pesaflow.util.AuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BillReminderViewModel(
    private val billReminderRepository: BillReminderRepository,
    private val prioritySpendingRepository: PrioritySpendingRepository,
    private val context: Context
) : ViewModel() {
    
    private val _billReminders = MutableStateFlow<List<BillReminder>>(emptyList())
    val billReminders: StateFlow<List<BillReminder>> = _billReminders.asStateFlow()
    
    private val userId: Long?
        get() = AuthManager.getLoggedInUserId(context)
    
    private var currentJob: kotlinx.coroutines.Job? = null
    private var lastUserId: Long? = null
    
    init {
        // Don't load immediately - wait for user to be logged in
        // loadBillReminders() will be called via reload() after login
        // Initialize lastUserId from AuthManager if user is already logged in
        lastUserId = userId
    }
    
    fun clearData() {
        // Called when user logs out to reset state
        currentJob?.cancel()
        _billReminders.value = emptyList()
        lastUserId = null
        android.util.Log.d("BillReminderViewModel", "Data cleared, lastUserId reset to null")
    }
    
    fun reload() {
        // Always clear data first
        currentJob?.cancel()
        _billReminders.value = emptyList()
        
        val currentUserId = userId
        android.util.Log.d("BillReminderViewModel", "reload() called - currentUserId: $currentUserId, lastUserId: $lastUserId")
        
        // Update last userId BEFORE loading
        lastUserId = currentUserId
        
        // Small delay to ensure AuthManager state is updated and previous Flow collection is cancelled
        viewModelScope.launch {
            kotlinx.coroutines.delay(200) // Increased delay to ensure AuthManager state is saved
            // Double-check userId after delay
            val checkUserId = userId
            android.util.Log.d("BillReminderViewModel", "After delay - checkUserId: $checkUserId")
            if (checkUserId != null && checkUserId == currentUserId) {
                loadBillReminders()
            } else {
                android.util.Log.w("BillReminderViewModel", "UserId mismatch or null after delay, clearing data")
                _billReminders.value = emptyList()
            }
        }
    }
    
    private fun loadBillReminders() {
        val currentUserId = userId ?: run {
            // Clear data if no user is logged in
            _billReminders.value = emptyList()
            return
        }
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            billReminderRepository.getAllBillReminders(currentUserId).collect { reminders ->
                // Double-check userId hasn't changed during collection
                val checkUserId = userId
                if (checkUserId != currentUserId) {
                    android.util.Log.w("BillReminderViewModel", "UserId changed from $currentUserId to $checkUserId during collection, ignoring data")
                    return@collect
                }
                // Defensive filtering: ensure only current user's bill reminders are shown
                val filteredList = reminders.filter { it.userId == currentUserId }
                _billReminders.value = filteredList
            }
        }
    }
    
    fun addBillReminder(
        title: String,
        description: String?,
        amount: Double,
        dueDate: Long,
        isRecurring: Boolean,
        recurringInterval: RecurringInterval?,
        reminderDaysBefore: Int
    ) {
        val currentUserId = userId ?: return
        viewModelScope.launch {
            // Auto-create priority spending from bill
            val prioritySpending = PrioritySpending(
                userId = currentUserId,
                name = title,
                category = "utilities", // Bills are typically utilities
                monthlyBudget = if (isRecurring && recurringInterval == RecurringInterval.MONTHLY) {
                    amount
                } else if (isRecurring && recurringInterval == RecurringInterval.WEEKLY) {
                    amount * 4.33 // Approximate monthly from weekly
                } else if (isRecurring && recurringInterval == RecurringInterval.QUARTERLY) {
                    amount / 3 // Monthly portion of quarterly
                } else if (isRecurring && recurringInterval == RecurringInterval.YEARLY) {
                    amount / 12 // Monthly portion of yearly
                } else {
                    amount // One-time bill, use amount as monthly budget
                },
                description = description ?: "Priority bill: $title"
            )
            val prioritySpendingId = prioritySpendingRepository.insertPrioritySpending(prioritySpending)
            
            // Create bill reminder linked to priority spending
            val billReminder = BillReminder(
                userId = currentUserId,
                title = title,
                description = description,
                amount = amount,
                dueDate = dueDate,
                isRecurring = isRecurring,
                recurringInterval = recurringInterval,
                reminderDaysBefore = reminderDaysBefore,
                prioritySpendingId = prioritySpendingId
            )
            billReminderRepository.insertBillReminder(billReminder)
        }
    }
    
    fun updateBillReminder(billReminder: BillReminder) {
        viewModelScope.launch {
            billReminderRepository.updateBillReminder(billReminder)
        }
    }
    
    fun markAsPaid(billReminder: BillReminder) {
        viewModelScope.launch {
            val updated = billReminder.copy(isPaid = true)
            billReminderRepository.updateBillReminder(updated)
        }
    }
    
    fun deleteBillReminder(billReminder: BillReminder) {
        viewModelScope.launch {
            billReminderRepository.deleteBillReminder(billReminder)
        }
    }
}

class BillReminderViewModelFactory(
    private val billReminderRepository: BillReminderRepository,
    private val prioritySpendingRepository: PrioritySpendingRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BillReminderViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return BillReminderViewModel(billReminderRepository, prioritySpendingRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


