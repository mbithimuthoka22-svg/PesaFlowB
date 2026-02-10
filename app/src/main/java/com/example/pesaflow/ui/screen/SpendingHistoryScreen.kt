package com.example.pesaflow.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pesaflow.data.model.Transaction
import com.example.pesaflow.data.model.TransactionType
import com.example.pesaflow.ui.viewmodel.TransactionViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpendingHistoryScreen(
    transactionViewModel: TransactionViewModel,
    userViewModel: com.example.pesaflow.ui.viewmodel.UserViewModel,
    onNavigateBack: () -> Unit
) {
    val transactions by transactionViewModel.transactions.collectAsState()
    val user by userViewModel.user.collectAsState()
    val currencyCode = user?.currency ?: "KES"
    val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        this.currency = Currency.getInstance(currencyCode)
    }
    
    // Group transactions by category
    val transactionsByCategory = transactions.groupBy { it.category }
    
    // Calculate totals by category
    val categoryTotals = transactionsByCategory.mapValues { (_, trans) ->
        trans.groupBy { it.type }.mapValues { (_, typeTrans) ->
            typeTrans.sumOf { it.amount }
        }
    }
    
    // Calculate monthly spending
    val calendar = Calendar.getInstance()
    val startOfMonth = calendar.apply {
        set(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    
    val monthlyTransactions = transactions.filter { it.date >= startOfMonth }
    val monthlyExpenses = monthlyTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }
    val monthlyIncome = monthlyTransactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Spending History") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Monthly Summary Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "Monthly Summary",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Income",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = formatter.format(monthlyIncome),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = "Expenses",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = formatter.format(monthlyExpenses),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Column {
                            Text(
                                text = "Balance",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = formatter.format(monthlyIncome - monthlyExpenses),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (monthlyIncome - monthlyExpenses >= 0)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
            
            // Category Breakdown
            Text(
                text = "Category Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            
            if (categoryTotals.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No spending data available")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categoryTotals.toList()) { (category, totals) ->
                        CategorySummaryCard(
                            category = category,
                            income = totals[TransactionType.INCOME] ?: 0.0,
                            expense = totals[TransactionType.EXPENSE] ?: 0.0,
                            formatter = formatter
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CategorySummaryCard(
    category: String,
    income: Double,
    expense: Double,
    formatter: NumberFormat
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = category,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (income > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Income:")
                    Text(
                        text = formatter.format(income),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (expense > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Expense:")
                    Text(
                        text = formatter.format(expense),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (income > 0 && expense > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Divider()
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Net:")
                    Text(
                        text = formatter.format(income - expense),
                        fontWeight = FontWeight.Bold,
                        color = if (income - expense >= 0)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

