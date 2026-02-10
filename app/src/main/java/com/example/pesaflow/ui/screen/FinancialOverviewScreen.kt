package com.example.pesaflow.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pesaflow.data.model.Transaction
import com.example.pesaflow.data.model.TransactionType
import com.example.pesaflow.ui.viewmodel.TransactionViewModel
import com.example.pesaflow.ui.viewmodel.UserViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialOverviewScreen(
    transactionViewModel: TransactionViewModel,
    userViewModel: UserViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToSpendingAnalytics: () -> Unit = {},
    onNavigateToIncomeAnalytics: () -> Unit = {},
    onNavigateToCategoryAnalysis: () -> Unit = {},
    onNavigateToMonthlyReports: () -> Unit = {}
) {
    val transactions by transactionViewModel.transactions.collectAsState()
    val isLoading by transactionViewModel.isLoading.collectAsState()

    // Calculate financial metrics
    val financialMetrics = remember(transactions) {
        calculateFinancialMetrics(transactions)
    }

    // Get top spending categories
    val topCategories = remember(transactions) {
        getTopSpendingCategories(transactions)
    }

    // Get recent transactions - FIXED: Use `date` field instead of `timestamp`
    val recentTransactions = remember(transactions) {
        transactions.sortedByDescending { it.date }.take(5)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Financial Overview") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { transactionViewModel.reload() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (transactions.isEmpty()) {
            EmptyStateView(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                onNavigateBack = onNavigateBack
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                // Welcome Header
                item {
                    WelcomeHeader(userViewModel = userViewModel)
                }

                // Quick Stats Cards
                item {
                    QuickStatsRow(financialMetrics = financialMetrics)
                }

                // Monthly Summary
                item {
                    MonthlySummaryCard(financialMetrics = financialMetrics)
                }

                // Spending by Category
                item {
                    SpendingByCategoryCard(
                        categories = topCategories,
                        onViewAll = onNavigateToCategoryAnalysis
                    )
                }

                // Recent Transactions
                item {
                    RecentTransactionsCard(
                        transactions = recentTransactions,
                        onViewAll = { /* Navigate to transactions */ }
                    )
                }

                // Financial Health Score
                item {
                    FinancialHealthCard(financialMetrics = financialMetrics)
                }

                // Quick Actions
                item {
                    QuickActionsRow(
                        onSpendingAnalytics = onNavigateToSpendingAnalytics,
                        onIncomeAnalytics = onNavigateToIncomeAnalytics,
                        onMonthlyReports = onNavigateToMonthlyReports
                    )
                }
            }
        }
    }
}

@Composable
fun WelcomeHeader(userViewModel: UserViewModel) {
    val currentUser by userViewModel.user.collectAsState()
    val userName = currentUser?.name?.split(" ")?.firstOrNull() ?: "User"

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Hello, $userName!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Here's your financial overview",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun QuickStatsRow(financialMetrics: FinancialMetrics) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Income Card
        StatCard(
            title = "Income",
            value = formatCurrency(financialMetrics.monthlyIncome),
            icon = Icons.Default.TrendingUp,
            iconColor = Color(0xFF4CAF50),
            modifier = Modifier.weight(1f)
        )

        // Expenses Card
        StatCard(
            title = "Expenses",
            value = formatCurrency(financialMetrics.monthlyExpenses),
            icon = Icons.Default.TrendingDown,
            iconColor = Color(0xFFF44336),
            modifier = Modifier.weight(1f)
        )

        // Savings Card
        StatCard(
            title = "Savings",
            value = formatCurrency(financialMetrics.monthlySavings),
            icon = Icons.Default.Savings,
            iconColor = Color(0xFF2196F3),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun MonthlySummaryCard(financialMetrics: FinancialMetrics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "This Month",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = getCurrentMonth(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // Income vs Expenses Progress
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressItem(
                    label = "Income",
                    amount = financialMetrics.monthlyIncome,
                    color = Color(0xFF4CAF50),
                    total = financialMetrics.monthlyIncome + financialMetrics.monthlyExpenses
                )

                ProgressItem(
                    label = "Expenses",
                    amount = financialMetrics.monthlyExpenses,
                    color = Color(0xFFF44336),
                    total = financialMetrics.monthlyIncome + financialMetrics.monthlyExpenses
                )
            }

            Divider()

            // Savings Rate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Savings Rate",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${String.format("%.1f", financialMetrics.savingsRate)}%",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (financialMetrics.savingsRate >= 20) Color(0xFF4CAF50)
                    else if (financialMetrics.savingsRate >= 10) Color(0xFFFF9800)
                    else Color(0xFFF44336)
                )
            }
        }
    }
}

@Composable
fun ProgressItem(
    label: String,
    amount: Double,
    color: Color,
    total: Double
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = formatCurrency(amount),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }

        LinearProgressIndicator(
            progress = if (total > 0) (amount / total).toFloat() else 0f,
            modifier = Modifier.fillMaxWidth(),
            color = color,
            trackColor = color.copy(alpha = 0.2f)
        )
    }
}

@Composable
fun SpendingByCategoryCard(
    categories: List<CategorySpending>,
    onViewAll: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Spending by Category",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onViewAll,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("View All")
                }
            }

            if (categories.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No spending data",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { category ->
                        CategoryItem(category = category)
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryItem(category: CategorySpending) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Category icon based on name
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = getCategoryColor(category.name).copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                getCategoryIcon(category.name),
                contentDescription = category.name,
                tint = getCategoryColor(category.name),
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${String.format("%.0f", category.percentage)}% of spending",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        Text(
            text = formatCurrency(category.amount),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun RecentTransactionsCard(
    transactions: List<Transaction>,
    onViewAll: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onViewAll,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text("View All")
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No recent transactions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    transactions.forEach { transaction ->
                        TransactionItem(transaction = transaction)
                    }
                }
            }
        }
    }
}

@Composable
fun TransactionItem(transaction: Transaction) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Transaction icon
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    // FIXED: Compare with TransactionType enum instead of string
                    color = if (transaction.type == TransactionType.INCOME)
                        Color(0xFF4CAF50).copy(alpha = 0.1f)
                    else
                        Color(0xFFF44336).copy(alpha = 0.1f),
                    shape = MaterialTheme.shapes.small
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (transaction.type == TransactionType.INCOME) Icons.Default.ArrowUpward
                else Icons.Default.ArrowDownward,
                contentDescription = transaction.type.name,
                tint = if (transaction.type == TransactionType.INCOME)
                    Color(0xFF4CAF50)
                else Color(0xFFF44336),
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = transaction.description.ifEmpty { "Transaction" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1
            )
            // FIXED: Use `date` field instead of `timestamp`
            Text(
                text = "${transaction.category} • ${formatDate(transaction.date)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        // FIXED: Compare with TransactionType enum
        Text(
            text = "${if (transaction.type == TransactionType.INCOME) "+" else "-"}${formatCurrency(transaction.amount)}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = if (transaction.type == TransactionType.INCOME)
                Color(0xFF4CAF50)
            else Color(0xFFF44336)
        )
    }
}

@Composable
fun FinancialHealthCard(financialMetrics: FinancialMetrics) {
    val healthScore = calculateHealthScore(financialMetrics)
    val healthStatus = getHealthStatus(healthScore)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = healthStatus.color.copy(alpha = 0.1f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Financial Health",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = healthStatus.color
                )

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .background(
                            color = healthStatus.color.copy(alpha = 0.2f),
                            shape = MaterialTheme.shapes.medium
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$healthScore",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = healthStatus.color
                    )
                }
            }

            Text(
                text = healthStatus.message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )

            // Health indicators
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HealthIndicator(
                    label = "Savings Rate",
                    value = "${String.format("%.1f", financialMetrics.savingsRate)}%",
                    target = "20%",
                    isGood = financialMetrics.savingsRate >= 20
                )

                HealthIndicator(
                    label = "Expense Ratio",
                    value = "${String.format("%.1f", financialMetrics.expenseRatio)}%",
                    target = "<80%",
                    isGood = financialMetrics.expenseRatio < 80
                )
            }
        }
    }
}

@Composable
fun HealthIndicator(
    label: String,
    value: String,
    target: String,
    isGood: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (isGood) Color(0xFF4CAF50) else Color(0xFFF44336)
            )

            Text(
                text = "Target: $target",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun QuickActionsRow(
    onSpendingAnalytics: () -> Unit,
    onIncomeAnalytics: () -> Unit,
    onMonthlyReports: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionButton(
                    title = "Spending",
                    icon = Icons.Default.PieChart,
                    onClick = onSpendingAnalytics,
                    modifier = Modifier.weight(1f)
                )

                QuickActionButton(
                    title = "Income",
                    icon = Icons.Default.TrendingUp,
                    onClick = onIncomeAnalytics,
                    modifier = Modifier.weight(1f)
                )

                QuickActionButton(
                    title = "Reports",
                    icon = Icons.Default.Description,
                    onClick = onMonthlyReports,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun QuickActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EmptyStateView(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Analytics,
            contentDescription = "No data",
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "No Financial Data",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Start tracking your transactions to see your financial overview here",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onNavigateBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Go Back")
        }
    }
}

// Data Classes and Helper Functions

data class FinancialMetrics(
    val monthlyIncome: Double = 0.0,
    val monthlyExpenses: Double = 0.0,
    val monthlySavings: Double = 0.0,
    val savingsRate: Double = 0.0,
    val expenseRatio: Double = 0.0,
    val avgDailySpending: Double = 0.0,
    val largestExpense: Double = 0.0,
    val incomeSources: Int = 0
)

data class CategorySpending(
    val name: String,
    val amount: Double,
    val percentage: Double
)

data class HealthStatus(
    val score: Int,
    val color: Color,
    val message: String
)

private fun calculateFinancialMetrics(transactions: List<Transaction>): FinancialMetrics {
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)

    val monthlyTransactions = transactions.filter { transaction ->
        val cal = Calendar.getInstance().apply { timeInMillis = transaction.date }
        cal.get(Calendar.MONTH) == currentMonth &&
                cal.get(Calendar.YEAR) == currentYear
    }

    // FIXED: Compare with TransactionType enum
    val monthlyIncome = monthlyTransactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }

    // FIXED: Compare with TransactionType enum
    val monthlyExpenses = monthlyTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }

    val monthlySavings = monthlyIncome - monthlyExpenses
    val savingsRate = if (monthlyIncome > 0) (monthlySavings / monthlyIncome) * 100 else 0.0
    val expenseRatio = if (monthlyIncome > 0) (monthlyExpenses / monthlyIncome) * 100 else 0.0

    return FinancialMetrics(
        monthlyIncome = monthlyIncome,
        monthlyExpenses = monthlyExpenses,
        monthlySavings = monthlySavings,
        savingsRate = savingsRate,
        expenseRatio = expenseRatio,
        avgDailySpending = if (monthlyExpenses > 0) monthlyExpenses / 30 else 0.0,
        // FIXED: Compare with TransactionType enum
        largestExpense = monthlyTransactions
            .filter { it.type == TransactionType.EXPENSE }
            .maxOfOrNull { it.amount } ?: 0.0,
        // FIXED: Compare with TransactionType enum
        incomeSources = monthlyTransactions
            .filter { it.type == TransactionType.INCOME }
            .distinctBy { it.description }
            .size
    )
}

private fun getTopSpendingCategories(transactions: List<Transaction>): List<CategorySpending> {
    val currentMonth = Calendar.getInstance().get(Calendar.MONTH)
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)

    // FIXED: Compare with TransactionType enum
    val monthlyExpenses = transactions.filter { transaction ->
        val cal = Calendar.getInstance().apply { timeInMillis = transaction.date }
        cal.get(Calendar.MONTH) == currentMonth &&
                cal.get(Calendar.YEAR) == currentYear &&
                transaction.type == TransactionType.EXPENSE
    }

    val categoryMap = mutableMapOf<String, Double>()

    monthlyExpenses.forEach { transaction ->
        val category = transaction.category
        categoryMap[category] = categoryMap.getOrDefault(category, 0.0) + transaction.amount
    }

    val totalExpenses = categoryMap.values.sum()

    return categoryMap.entries
        .sortedByDescending { it.value }
        .take(5)
        .map { (category, amount) ->
            CategorySpending(
                name = category,
                amount = amount,
                percentage = if (totalExpenses > 0) (amount / totalExpenses * 100) else 0.0
            )
        }
}

private fun calculateHealthScore(metrics: FinancialMetrics): Int {
    var score = 50 // Base score

    // Savings rate contributes up to 30 points
    score += (metrics.savingsRate / 20 * 30).toInt().coerceIn(0, 30)

    // Expense ratio contributes up to 20 points
    score += ((100 - metrics.expenseRatio) / 100 * 20).toInt().coerceIn(0, 20)

    // Multiple income sources adds 10 points
    if (metrics.incomeSources > 1) score += 10

    return score.coerceIn(0, 100)
}

private fun getHealthStatus(score: Int): HealthStatus {
    return when {
        score >= 80 -> HealthStatus(
            score = score,
            color = Color(0xFF4CAF50),
            message = "Excellent! Your finances are in great shape."
        )
        score >= 60 -> HealthStatus(
            score = score,
            color = Color(0xFFFF9800),
            message = "Good! You're on the right track with room for improvement."
        )
        else -> HealthStatus(
            score = score,
            color = Color(0xFFF44336),
            message = "Needs attention. Consider reviewing your spending habits."
        )
    }
}

private fun formatCurrency(amount: Double): String {
    return if (amount >= 1000) {
        "Ksh ${String.format("%,.1fK", amount / 1000)}"
    } else {
        "Ksh ${String.format("%,.0f", amount)}"
    }
}

private fun formatDate(timestamp: Long): String {
    val date = Date(timestamp)
    val now = Calendar.getInstance().time
    val diff = now.time - date.time

    return when {
        diff < 24 * 60 * 60 * 1000 -> "Today"
        diff < 48 * 60 * 60 * 1000 -> "Yesterday"
        else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(date)
    }
}

private fun getCurrentMonth(): String {
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(Date())
}

private fun getCategoryIcon(category: String): androidx.compose.ui.graphics.vector.ImageVector {
    return when (category.lowercase()) {
        "food", "groceries", "restaurant" -> Icons.Default.Restaurant
        "transport", "fuel", "uber" -> Icons.Default.DirectionsCar
        "shopping", "clothing" -> Icons.Default.ShoppingCart
        "bills", "utilities", "electricity", "water" -> Icons.Default.Receipt
        "entertainment", "movies", "netflix" -> Icons.Default.Movie
        "health", "medical" -> Icons.Default.MedicalServices
        "education", "school" -> Icons.Default.School
        "income", "salary" -> Icons.Default.AccountBalance
        "savings" -> Icons.Default.Savings
        "housing", "rent" -> Icons.Default.Home
        else -> Icons.Default.AttachMoney
    }
}

private fun getCategoryColor(category: String): Color {
    return when (category.lowercase()) {
        "food" -> Color(0xFF4CAF50)
        "transport" -> Color(0xFF2196F3)
        "shopping" -> Color(0xFFFF9800)
        "bills" -> Color(0xFF9C27B0)
        "entertainment" -> Color(0xFFF44336)
        "health" -> Color(0xFF00BCD4)
        "education" -> Color(0xFF795548)
        "income" -> Color(0xFF4CAF50)
        "savings" -> Color(0xFF2196F3)
        "housing" -> Color(0xFF607D8B)
        else -> Color(0xFF9E9E9E)
    }
}