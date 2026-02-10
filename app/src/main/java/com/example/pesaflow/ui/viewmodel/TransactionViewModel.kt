package com.example.pesaflow.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pesaflow.data.model.Transaction
import com.example.pesaflow.data.model.TransactionType
import com.example.pesaflow.data.repository.TransactionRepository
import com.example.pesaflow.util.AuthManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar

class TransactionViewModel(
    private val transactionRepository: TransactionRepository,
    private val context: Context
) : ViewModel() {

    private val _transactions = MutableStateFlow<List<Transaction>>(emptyList())
    val transactions: StateFlow<List<Transaction>> = _transactions.asStateFlow()

    private val _totalIncome = MutableStateFlow(0.0)
    val totalIncome: StateFlow<Double> = _totalIncome.asStateFlow()

    private val _totalExpense = MutableStateFlow(0.0)
    val totalExpense: StateFlow<Double> = _totalExpense.asStateFlow()

    // NEW: For analytics
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val userId: Long?
        get() = AuthManager.getLoggedInUserId(context)

    private var currentJob: kotlinx.coroutines.Job? = null
    private var lastUserId: Long? = null

    init {
        // Don't load immediately - wait for user to be logged in
        // loadTransactions() will be called via reload() after login
        // Initialize lastUserId from AuthManager if user is already logged in
        lastUserId = userId
    }

    // NEW: Recent transactions for dashboard
    val recentTransactions: StateFlow<List<Transaction>> = _transactions.map { transactions ->
        transactions.sortedByDescending { it.date }.take(10)
    }.asStateFlow()

    // NEW: Monthly summary for current month
    val monthlySummary: StateFlow<List<Transaction>> = _transactions.map { transactions ->
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val monthlyTransactions = transactions.filter { transaction ->
            val transactionCalendar = Calendar.getInstance().apply {
                timeInMillis = transaction.date
            }
            transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                    transactionCalendar.get(Calendar.YEAR) == currentYear
        }

        val income = monthlyTransactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amount }

        val expenses = monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }

        val savings = income - expenses
        val savingsRate = if (income > 0) (savings / income) * 100 else 0.0

        MonthlySummary(
            income = income,
            expenses = expenses,
            savings = savings,
            savingsRate = savingsRate
        )
    }.asStateFlow()

    // NEW: Spending by category for current month
    val spendingByCategory: StateFlow<Map<String, Double>> = _transactions.map { transactions ->
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val monthlyExpenses = transactions.filter { transaction ->
            val transactionCalendar = Calendar.getInstance().apply {
                timeInMillis = transaction.date
            }
            transactionCalendar.get(Calendar.MONTH) == currentMonth &&
                    transactionCalendar.get(Calendar.YEAR) == currentYear &&
                    transaction.type == TransactionType.EXPENSE
        }

        val categoryMap = mutableMapOf<String, Double>()

        monthlyExpenses.forEach { transaction ->
            val category = transaction.category ?: "Uncategorized"
            categoryMap[category] = categoryMap.getOrDefault(category, 0.0) + transaction.amount
        }

        categoryMap
    }.asStateFlow() as StateFlow<Map<String, Double>>

    // NEW: Monthly trend data (last 6 months)
    val monthlyTrend: StateFlow<List<Transaction>> = _transactions.map { transactions ->
        val calendar = Calendar.getInstance()
        val currentMonth = calendar.get(Calendar.MONTH)
        val currentYear = calendar.get(Calendar.YEAR)

        val lastSixMonths = mutableListOf<MonthlyTrendData>()

        for (i in 5 downTo 0) {
            val targetMonth = (currentMonth - i).let {
                if (it < 0) it + 12 else it
            }
            val targetYear = if (currentMonth - i < 0) currentYear - 1 else currentYear

            val monthTransactions = transactions.filter { transaction ->
                val transactionCalendar = Calendar.getInstance().apply {
                    timeInMillis = transaction.date
                }
                transactionCalendar.get(Calendar.MONTH) == targetMonth &&
                        transactionCalendar.get(Calendar.YEAR) == targetYear
            }

            val income = monthTransactions
                .filter { it.type == TransactionType.INCOME }
                .sumOf { it.amount }

            val expenses = monthTransactions
                .filter { it.type == TransactionType.EXPENSE }
                .sumOf { it.amount }

            val monthName = getMonthName(targetMonth)

            lastSixMonths.add(
                MonthlyTrendData(
                    month = monthName,
                    income = income,
                    expenses = expenses,
                    savings = income - expenses
                )
            )
        }

        lastSixMonths
    }.asStateFlow()

    fun clearData() {
        // Called when user logs out to reset state
        currentJob?.cancel()
        _transactions.value = emptyList()
        _totalIncome.value = 0.0
        _totalExpense.value = 0.0
        lastUserId = null
        _isLoading.value = false
        android.util.Log.d("TransactionViewModel", "Data cleared, lastUserId reset to null")
    }

    fun reload() {
        _isLoading.value = true
        // Always clear data first
        currentJob?.cancel()
        _transactions.value = emptyList()
        _totalIncome.value = 0.0
        _totalExpense.value = 0.0

        val currentUserId = userId
        android.util.Log.d("TransactionViewModel", "reload() called - currentUserId: $currentUserId, lastUserId: $lastUserId")

        // Update last userId BEFORE loading
        lastUserId = currentUserId

        // Small delay to ensure AuthManager state is updated and previous Flow collection is cancelled
        viewModelScope.launch {
            kotlinx.coroutines.delay(200) // Increased delay to ensure AuthManager state is saved
            // Double-check userId after delay
            val checkUserId = userId
            android.util.Log.d("TransactionViewModel", "After delay - checkUserId: $checkUserId")
            if (checkUserId != null && checkUserId == currentUserId) {
                loadTransactions()
            } else {
                android.util.Log.w("TransactionViewModel", "UserId mismatch or null after delay, clearing data")
                _transactions.value = emptyList()
                _totalIncome.value = 0.0
                _totalExpense.value = 0.0
            }
            _isLoading.value = false
        }
    }

    private fun loadTransactions() {
        val currentUserId = userId ?: run {
            // Clear data if no user is logged in
            _transactions.value = emptyList()
            _totalIncome.value = 0.0
            _totalExpense.value = 0.0
            return
        }
        currentJob?.cancel()
        currentJob = viewModelScope.launch {
            _isLoading.value = true
            try {
                transactionRepository.getAllTransactions(currentUserId).collect { transactionList ->
                    // Double-check userId hasn't changed during collection
                    val checkUserId = userId
                    if (checkUserId != currentUserId) {
                        android.util.Log.w("TransactionViewModel", "UserId changed from $currentUserId to $checkUserId during collection, ignoring data")
                        return@collect
                    }
                    // Defensive filtering: ensure only current user's transactions are shown
                    val filteredList = transactionList.filter { it.userId == currentUserId }
                    android.util.Log.d("TransactionViewModel", "Loaded ${filteredList.size} transactions for userId $currentUserId")
                    _transactions.value = filteredList
                    calculateTotals(filteredList)
                }
            } catch (e: Exception) {
                android.util.Log.e("TransactionViewModel", "Error loading transactions", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun calculateTotals(transactionList: List<Transaction>) {
        val currentUserId = userId ?: return

        // Defensive filtering: ensure only current user's transactions are included
        val userTransactions = transactionList.filter { it.userId == currentUserId }

        val calendar = Calendar.getInstance()
        val startOfMonth = calendar.apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val endOfMonth = System.currentTimeMillis()

        // Calculate from database for accuracy
        val income = transactionRepository.getTotalByTypeAndDateRange(
            currentUserId, TransactionType.INCOME, startOfMonth, endOfMonth
        )
        val expense = transactionRepository.getTotalByTypeAndDateRange(
            currentUserId, TransactionType.EXPENSE, startOfMonth, endOfMonth
        )

        // Also calculate from current list as a sanity check (with userId filter)
        val incomeFromList = userTransactions
            .filter { it.userId == currentUserId && it.type == TransactionType.INCOME && it.date >= startOfMonth && it.date <= endOfMonth }
            .sumOf { it.amount }
        val expenseFromList = userTransactions
            .filter { it.userId == currentUserId && it.type == TransactionType.EXPENSE && it.date >= startOfMonth && it.date <= endOfMonth }
            .sumOf { it.amount }

        // Use database values (more reliable)
        _totalIncome.value = income
        _totalExpense.value = expense

        // Debug logging
        android.util.Log.d("TransactionViewModel",
            "Totals for userId $currentUserId - Income: $income, Expense: $expense, Balance: ${income - expense}")
        android.util.Log.d("TransactionViewModel",
            "Transaction counts - Total: ${userTransactions.size}, Income: ${userTransactions.count { it.type == TransactionType.INCOME }}, " +
                    "Expense: ${userTransactions.count { it.type == TransactionType.EXPENSE }}")
    }

    // NEW: Methods for analytics

    fun getTransactionsForMonth(month: Int, year: Int): List<Transaction> {
        val currentUserId = userId ?: return emptyList()
        val allTransactions = _transactions.value
        return allTransactions.filter { transaction ->
            val calendar = Calendar.getInstance().apply {
                timeInMillis = transaction.date
            }
            calendar.get(Calendar.MONTH) == month &&
                    calendar.get(Calendar.YEAR) == year &&
                    transaction.userId == currentUserId
        }
    }

    fun getTopCategories(limit: Int = 5): List<CategorySpending> {
        val categoryMap = spendingByCategory.value
        val totalExpenses = categoryMap.values.sum()

        return categoryMap.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { (category, amount) ->
                CategorySpending(
                    category = category,
                    amount = amount,
                    percentage = if (totalExpenses > 0) (amount / totalExpenses * 100) else 0.0
                )
            }
    }

    fun getFinancialHealthScore(): Int {
        val summary = monthlySummary.value
        var score = 50 // Base score

        // Savings rate contributes up to 30 points
        score += (summary.savingsRate / 20 * 30).toInt().coerceIn(0, 30)

        // Expense ratio contributes up to 20 points
        val expenseRatio = if (summary.income > 0) (summary.expenses / summary.income * 100) else 0.0
        score += ((100 - expenseRatio) / 100 * 20).toInt().coerceIn(0, 20)

        return score.coerceIn(0, 100)
    }

    // NEW: Add transaction method
    fun addTransaction(amount: Double, type: TransactionType, category: String, description: String) {
        val currentUserId = userId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val transaction = Transaction(
                    userId = currentUserId,
                    amount = amount,
                    type = type,
                    category = category,
                    description = description
                )
                transactionRepository.insertTransaction(transaction)
                // Reload to update all flows
                reload()
            } catch (e: Exception) {
                android.util.Log.e("TransactionViewModel", "Error adding transaction", e)
            } finally {
                _isLoading.value = false
            }
        }
        // Add this method to TransactionViewModel class

        fun addTestDataForAnalytics() {
            val currentUserId = userId ?: return
            viewModelScope.launch {
                _isLoading.value = true
                try {
                    val calendar = Calendar.getInstance()
                    val currentTime = System.currentTimeMillis()

                    android.util.Log.d("TransactionViewModel", "Adding test data for userId: $currentUserId")

                    // Add test transactions for the last 3 months
                    for (monthOffset in 0..2) { // Current month and previous 2 months
                        // Calculate date for this month
                        val transactionCalendar = Calendar.getInstance().apply {
                            timeInMillis = currentTime
                            add(Calendar.MONTH, -monthOffset)
                            set(Calendar.DAY_OF_MONTH, 15) // Middle of month
                            set(Calendar.HOUR_OF_DAY, 12)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }

                        val transactionDate = transactionCalendar.timeInMillis
                        val monthName = getMonthName(transactionCalendar.get(Calendar.MONTH))
                        val year = transactionCalendar.get(Calendar.YEAR)

                        // Add income transaction (Salary)
                        transactionRepository.insertTransaction(
                            Transaction(
                                userId = currentUserId,
                                amount = 50000.0 + (monthOffset * 5000.0), // Increasing salary
                                type = TransactionType.INCOME,
                                category = "Salary",
                                description = "Monthly Salary $monthName $year",
                                date = transactionDate
                            )
                        )

                        android.util.Log.d("TransactionViewModel", "Added income for $monthName")

                        // Add expense transactions in different categories
                        val categories = listOf(
                            "Food & Dining" to 8000.0,
                            "Transport" to 5000.0,
                            "Shopping" to 12000.0,
                            "Bills & Utilities" to 7000.0,
                            "Entertainment" to 4000.0
                        )

                        categories.forEachIndexed { dayOffset, (category, baseAmount) ->
                            // Create date variation for each category (spread across days)
                            val expenseDate = Calendar.getInstance().apply {
                                timeInMillis = transactionDate
                                add(Calendar.DAY_OF_MONTH, -dayOffset) // Different days
                            }.timeInMillis

                            // Add some variation to amounts
                            val variedAmount = baseAmount + (dayOffset * 500.0) - (monthOffset * 1000.0)

                            transactionRepository.insertTransaction(
                                Transaction(
                                    userId = currentUserId,
                                    amount = variedAmount,
                                    type = TransactionType.EXPENSE,
                                    category = category,
                                    description = "$category expense - $monthName",
                                    date = expenseDate
                                )
                            )
                        }

                        android.util.Log.d("TransactionViewModel", "Added expenses for $monthName")

                        // Add some additional income for current month only
                        if (monthOffset == 0) {
                            transactionRepository.insertTransaction(
                                Transaction(
                                    userId = currentUserId,
                                    amount = 15000.0,
                                    type = TransactionType.INCOME,
                                    category = "Freelance",
                                    description = "Freelance project income",
                                    date = transactionDate - 86400000L, // Previous day
                                )
                            )
                            android.util.Log.d("TransactionViewModel", "Added freelance income")
                        }
                    }

                    // Small delay to ensure all inserts complete
                    kotlinx.coroutines.delay(500)

                    // Reload to show test data
                    reload()

                    android.util.Log.d("TransactionViewModel", "Test data added successfully")

                } catch (e: Exception) {
                    android.util.Log.e("TransactionViewModel", "Error adding test data", e)
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                transactionRepository.deleteTransaction(transaction)
                // Reload to update all flows
                reload()
            } catch (e: Exception) {
                android.util.Log.e("TransactionViewModel", "Error deleting transaction", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun getTransactionsByCategory(category: String) {
        val currentUserId = userId ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                transactionRepository.getTransactionsByCategory(currentUserId, category).collect { transactionList ->
                    // Defensive filtering: ensure only current user's transactions are shown
                    val filteredList = transactionList.filter { it.userId == currentUserId }
                    _transactions.value = filteredList
                }
            } catch (e: Exception) {
                android.util.Log.e("TransactionViewModel", "Error getting transactions by category", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Helper function to get month name
    private fun getMonthName(month: Int): String {
        return when (month) {
            0 -> "Jan"
            1 -> "Feb"
            2 -> "Mar"
            3 -> "Apr"
            4 -> "May"
            5 -> "Jun"
            6 -> "Jul"
            7 -> "Aug"
            8 -> "Sep"
            9 -> "Oct"
            10 -> "Nov"
            11 -> "Dec"
            else -> "Unknown"
        }
    }
}

private fun Flow<List<Transaction>>.asStateFlow(): StateFlow<List<Transaction>> {}

// NEW: Data classes for analytics
data class MonthlySummary(
    val income: Double = 0.0,
    val expenses: Double = 0.0,
    val savings: Double = 0.0,
    val savingsRate: Double = 0.0
)

data class MonthlyTrendData(
    val month: String,
    val income: Double,
    val expenses: Double,
    val savings: Double
)

data class CategorySpending(
    val category: String,
    val amount: Double,
    val percentage: Double
)

class TransactionViewModelFactory(
    private val transactionRepository: TransactionRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TransactionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TransactionViewModel(transactionRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}