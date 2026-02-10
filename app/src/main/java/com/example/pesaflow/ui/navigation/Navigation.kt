package com.example.pesaflow.ui.navigation

sealed class Screen(val route: String) {
    // Authentication Screens
    object Login : Screen("login")
    object Signup : Screen("signup")
    object ForgotPassword : Screen("forgot_password")

    // Main Navigation
    object Dashboard : Screen("dashboard")
    object UserProfile : Screen("user_profile")

    // Transaction Management
    object Transactions : Screen("transactions")
    object AddTransaction : Screen("add_transaction")

    // Financial Planning
    object PrioritySpending : Screen("priority_spending")
    object BillReminders : Screen("bill_reminders")
    object AddBillReminder : Screen("add_bill_reminder")

    // NEW: FINANCIAL ANALYTICS & INSIGHTS (Core of Financial Literacy)
    object FinancialOverview : Screen("financial_overview")
    object SpendingAnalytics : Screen("spending_analytics")
    object IncomeAnalytics : Screen("income_analytics")
    object CategoryAnalysis : Screen("category_analysis")
    object MonthlyReports : Screen("monthly_reports")
    object SavingsGoals : Screen("savings_goals")
    object BudgetPlanner : Screen("budget_planner")
    object FinancialHealth : Screen("financial_health")
    object Trends : Screen("trends")

    // History & Tracking
    object SpendingHistory : Screen("spending_history")

    // Optional: Admin Access (For PesaFlowB)
    object AdminLogin : Screen("admin_login")
    object AdminDashboard : Screen("admin_dashboard")
}