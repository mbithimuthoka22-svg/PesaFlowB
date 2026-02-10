package com.example.pesaflow.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pesaflow.ui.viewmodel.TransactionViewModel
import com.example.pesaflow.ui.viewmodel.UserViewModel
import java.text.NumberFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    userViewModel: UserViewModel,
    transactionViewModel: TransactionViewModel,
    onNavigateToProfile: () -> Unit,
    onNavigateToTransactions: () -> Unit,
    onNavigateToPrioritySpending: () -> Unit,
    onNavigateToBillReminders: () -> Unit,
    onNavigateToSpendingHistory: () -> Unit,
    // ADD THESE NEW PARAMETERS:
    onNavigateToFinancialOverview: () -> Unit,
    onNavigateToSavingsGoals: () -> Unit,
    onNavigateToBudgetPlanner: () -> Unit,
    onNavigateToFinancialHealth: () -> Unit
) {
    val user by userViewModel.user.collectAsState()
    val totalIncome by transactionViewModel.totalIncome.collectAsState()
    val totalExpense by transactionViewModel.totalExpense.collectAsState()

    val currencyCode = user?.currency ?: "KES"
    val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        this.currency = Currency.getInstance(currencyCode)
    }

    val balance = totalIncome - totalExpense
    val savingsRate = if (totalIncome > 0) ((balance) / totalIncome * 100) else 0.0

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Welcome, ${user?.name?.split(" ")?.firstOrNull() ?: "User"}!",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Profile")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Balance Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Current Balance",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (balance >= 0) {
                            formatter.format(balance)
                        } else {
                            "-${formatter.format(-balance)}"
                        },
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (balance >= 0)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.error
                    )

                    // Savings Rate
                    Spacer(modifier = Modifier.height(12.dp))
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
                            text = "${String.format("%.1f", savingsRate)}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (savingsRate >= 20) Color(0xFF4CAF50)
                            else if (savingsRate >= 10) Color(0xFFFF9800)
                            else Color(0xFFF44336)
                        )
                    }
                }
            }

            // Test Mode Analytics Card (Debug Only) - ADDED HERE
            TestModeAnalyticsCard(
                onNavigateToFinancialOverview = onNavigateToFinancialOverview,
                onAddTestData = {
                    // We'll implement this in TransactionViewModel
                    // For now, just navigate to test
                    onNavigateToFinancialOverview()
                }
            )

            // NEW: Analytics Quick Access Card
            AnalyticsQuickAccessCard(
                onFinancialOverview = onNavigateToFinancialOverview,
                onSavingsGoals = onNavigateToSavingsGoals,
                onBudgetPlanner = onNavigateToBudgetPlanner,
                onFinancialHealth = onNavigateToFinancialHealth
            )

            // Income and Expense Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.ArrowUpward,
                                contentDescription = "Income",
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFF4CAF50)
                            )
                            Text(
                                text = "Income",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatter.format(totalIncome),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.ArrowDownward,
                                contentDescription = "Expenses",
                                modifier = Modifier.size(16.dp),
                                tint = Color(0xFFF44336)
                            )
                            Text(
                                text = "Expenses",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "-${formatter.format(totalExpense)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Quick Actions Section
            Text(
                text = "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionButton(
                    title = "Transactions",
                    icon = Icons.Default.Receipt,
                    onClick = onNavigateToTransactions,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    title = "Priority",
                    icon = Icons.Default.PriorityHigh,
                    onClick = onNavigateToPrioritySpending,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionButton(
                    title = "Bills",
                    icon = Icons.Default.CalendarToday,
                    onClick = onNavigateToBillReminders,
                    modifier = Modifier.weight(1f)
                )
                QuickActionButton(
                    title = "History",
                    icon = Icons.Default.History,
                    onClick = onNavigateToSpendingHistory,
                    modifier = Modifier.weight(1f)
                )
            }

            // Financial Tools Section
            Text(
                text = "Financial Tools",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FinancialToolButton(
                    title = "Profile",
                    icon = Icons.Default.AccountCircle,
                    onClick = onNavigateToProfile,
                    modifier = Modifier.weight(1f)
                )

                FinancialToolButton(
                    title = "Analytics",
                    icon = Icons.Default.Analytics,
                    onClick = onNavigateToFinancialOverview,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ADD THIS FUNCTION AT THE END OF THE FILE (OUTSIDE DashboardScreen)
@Composable
fun TestModeAnalyticsCard(
    onNavigateToFinancialOverview: () -> Unit,
    onAddTestData: () -> Unit
) {
    // Simple debug check without BuildConfig
    val isDebug = true // Change to false when releasing

    if (isDebug) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Test Mode Warning Card
            Card(
                onClick = onNavigateToFinancialOverview,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFFFF9800).copy(alpha = 0.1f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.BugReport,
                        contentDescription = "Test Analytics",
                        tint = Color(0xFFFF9800)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "TEST MODE: Analytics Preview",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFF9800)
                        )
                        Text(
                            "Click to test Financial Overview",
                            fontSize = 12.sp,
                            color = Color(0xFFFF9800).copy(alpha = 0.7f)
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "Go",
                        tint = Color(0xFFFF9800)
                    )
                }
            }

            // Add Test Data Button
            OutlinedButton(
                onClick = onAddTestData,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color(0xFF4CAF50)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.DataUsage, contentDescription = "Add Test Data")
                    Text("Add Test Data for Analytics")
                }
            }
        }
    }
}

@Composable
fun AnalyticsQuickAccessCard(
    onFinancialOverview: () -> Unit,
    onSavingsGoals: () -> Unit,
    onBudgetPlanner: () -> Unit,
    onFinancialHealth: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        onClick = onFinancialOverview
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                Icons.Default.Analytics,
                contentDescription = "Financial Insights",
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "Financial Insights",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "View detailed analytics & reports",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Analytics Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnalyticsChip(
                        title = "Savings",
                        icon = Icons.Default.Savings,
                        onClick = onSavingsGoals
                    )

                    AnalyticsChip(
                        title = "Budget",
                        icon = Icons.Default.PieChart,
                        onClick = onBudgetPlanner
                    )

                    AnalyticsChip(
                        title = "Health",
                        icon = Icons.Default.MonitorHeart,
                        onClick = onFinancialHealth
                    )
                }
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = "Go to analytics",
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun AnalyticsChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(title, style = MaterialTheme.typography.labelSmall) },
        leadingIcon = {
            Icon(
                icon,
                contentDescription = title,
                modifier = Modifier.size(16.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    )
}

@Composable
fun QuickActionButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = title, modifier = Modifier.size(18.dp))
            Text(title)
        }
    }
}

@Composable
fun FinancialToolButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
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
                title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}