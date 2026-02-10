package com.example.pesaflow

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.pesaflow.data.database.DatabaseProvider
import com.example.pesaflow.data.repository.*
import com.example.pesaflow.ui.navigation.Screen
import com.example.pesaflow.ui.screen.*
import com.example.pesaflow.ui.theme.PesaFlowTheme
import com.example.pesaflow.ui.viewmodel.*
import com.example.pesaflow.util.NotificationHelper
import com.example.pesaflow.util.WorkManagerHelper

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Handle permission results
        permissions.entries.forEach {
            // Permission granted or denied
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request permissions
        requestPermissions()

        // Initialize notification channel
        NotificationHelper.createNotificationChannel(this)

        // Schedule bill reminder checks
        WorkManagerHelper.scheduleBillReminderCheck(this)

        enableEdgeToEdge()
        setContent {
            PesaFlowTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PesaFlowApp()
                }
            }
        }
    }

    private fun requestPermissions() {
        val permissions = mutableListOf<String>().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_SMS)
                add(Manifest.permission.RECEIVE_SMS)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_SMS)
                add(Manifest.permission.RECEIVE_SMS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.SCHEDULE_EXACT_ALARM)
            }
        }

        val permissionsToRequest = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permissionsToRequest.isNotEmpty()) {
            requestPermissionLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}

@Composable
fun PesaFlowApp() {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current

    // Initialize database and repositories
    val database = DatabaseProvider.getDatabase(context)
    val userRepository = UserRepository(database.userDao())
    val transactionRepository = TransactionRepository(database.transactionDao())
    val prioritySpendingRepository = PrioritySpendingRepository(database.prioritySpendingDao())
    val billReminderRepository = BillReminderRepository(database.billReminderDao())

    // Initialize ViewModels
    val userViewModel = UserViewModel(userRepository, context)
    val transactionViewModel = TransactionViewModel(transactionRepository, context)
    val prioritySpendingViewModel = PrioritySpendingViewModel(prioritySpendingRepository, context)
    val billReminderViewModel = BillReminderViewModel(billReminderRepository, prioritySpendingRepository, context)

    // Check authentication state
    val isAuthenticated by userViewModel.isAuthenticated.collectAsState()
    val startDestination = if (isAuthenticated) Screen.Dashboard.route else Screen.Login.route

    // Reload ViewModels when user is authenticated (on app start or after login)
    androidx.compose.runtime.LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            // User is logged in, reload all ViewModels to ensure correct data
            transactionViewModel.reload()
            prioritySpendingViewModel.reload()
            billReminderViewModel.reload()
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                userViewModel = userViewModel,
                onLoginSuccess = {
                    // Reload all ViewModels with new user data
                    transactionViewModel.reload()
                    prioritySpendingViewModel.reload()
                    billReminderViewModel.reload()
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToSignup = {
                    navController.navigate(Screen.Signup.route)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(Screen.ForgotPassword.route)
                }
            )
        }

        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(
                userViewModel = userViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Signup.route) {
            SignupScreen(
                userViewModel = userViewModel,
                onSignupSuccess = {
                    // Reload all ViewModels with new user data
                    transactionViewModel.reload()
                    prioritySpendingViewModel.reload()
                    billReminderViewModel.reload()
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Signup.route) { inclusive = true }
                    }
                },
                onNavigateToLogin = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                userViewModel = userViewModel,
                transactionViewModel = transactionViewModel,
                onNavigateToProfile = { navController.navigate(Screen.UserProfile.route) },
                onNavigateToTransactions = { navController.navigate(Screen.Transactions.route) },
                onNavigateToPrioritySpending = { navController.navigate(Screen.PrioritySpending.route) },
                onNavigateToBillReminders = { navController.navigate(Screen.BillReminders.route) },
                onNavigateToSpendingHistory = { navController.navigate(Screen.SpendingHistory.route) },
                // ADD THESE NEW NAVIGATION FUNCTIONS:
                onNavigateToFinancialOverview = { navController.navigate(Screen.FinancialOverview.route) },
                onNavigateToSavingsGoals = { navController.navigate(Screen.SavingsGoals.route) },
                onNavigateToBudgetPlanner = { navController.navigate(Screen.BudgetPlanner.route) },
                onNavigateToFinancialHealth = { navController.navigate(Screen.FinancialHealth.route) }
            )
        }

        composable(Screen.UserProfile.route) {
            UserProfileScreen(
                userViewModel = userViewModel,
                onNavigateBack = { navController.popBackStack() },
                onLogout = {
                    userViewModel.logout()
                    // Clear all ViewModels data when logging out
                    transactionViewModel.clearData()
                    prioritySpendingViewModel.clearData()
                    billReminderViewModel.clearData()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.PrioritySpending.route) {
            PrioritySpendingScreen(
                prioritySpendingViewModel = prioritySpendingViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Transactions.route) {
            TransactionScreen(
                transactionViewModel = transactionViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.BillReminders.route) {
            BillReminderScreen(
                billReminderViewModel = billReminderViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.SpendingHistory.route) {
            SpendingHistoryScreen(
                transactionViewModel = transactionViewModel,
                userViewModel = userViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ============================================
        // NEW: FINANCIAL ANALYTICS SCREENS
        // ============================================

        composable(Screen.FinancialOverview.route) {
            FinancialOverviewScreen(
                transactionViewModel = transactionViewModel,
                userViewModel = userViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSpendingAnalytics = { navController.navigate(Screen.SpendingAnalytics.route) },
                onNavigateToIncomeAnalytics = { navController.navigate(Screen.IncomeAnalytics.route) },
                onNavigateToCategoryAnalysis = { navController.navigate(Screen.CategoryAnalysis.route) },
                onNavigateToMonthlyReports = { navController.navigate(Screen.MonthlyReports.route) }
            )
        }

        composable(Screen.SpendingAnalytics.route) {
            PlaceholderAnalyticsScreen(
                title = "Spending Analytics",
                description = "Detailed analysis of your spending patterns over time",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.IncomeAnalytics.route) {
            PlaceholderAnalyticsScreen(
                title = "Income Analytics",
                description = "Track and analyze your income sources and trends",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.CategoryAnalysis.route) {
            PlaceholderAnalyticsScreen(
                title = "Category Analysis",
                description = "Detailed breakdown of spending by category",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.MonthlyReports.route) {
            PlaceholderAnalyticsScreen(
                title = "Monthly Reports",
                description = "Generate and download monthly financial reports",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.SavingsGoals.route) {
            PlaceholderAnalyticsScreen(
                title = "Savings Goals",
                description = "Set, track, and achieve your savings targets",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.BudgetPlanner.route) {
            PlaceholderAnalyticsScreen(
                title = "Budget Planner",
                description = "Create and manage personalized monthly budgets",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.FinancialHealth.route) {
            PlaceholderAnalyticsScreen(
                title = "Financial Health",
                description = "Your financial wellness score and improvement recommendations",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Trends.route) {
            PlaceholderAnalyticsScreen(
                title = "Financial Trends",
                description = "Long-term financial patterns and forecasting",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ============================================
        // OPTIONAL: ADMIN SCREENS (For PesaFlowB)
        // ============================================

        composable(Screen.AdminLogin.route) {
            PlaceholderAnalyticsScreen(
                title = "Admin Portal",
                description = "Administrator access for PesaFlow management",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AdminDashboard.route) {
            PlaceholderAnalyticsScreen(
                title = "Admin Dashboard",
                description = "User management and platform analytics",
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

// Placeholder screen for unimplemented analytics features
@Composable
fun PlaceholderAnalyticsScreen(
    title: String,
    description: String,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier.padding(24.dp)
            ) {
                Icon(
                    Icons.Default.Analytics,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Construction,
                            contentDescription = "Under Development",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Coming Soon",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "This feature is under active development",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }

                Button(
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Go Back to Dashboard")
                }
            }
        }
    }
}