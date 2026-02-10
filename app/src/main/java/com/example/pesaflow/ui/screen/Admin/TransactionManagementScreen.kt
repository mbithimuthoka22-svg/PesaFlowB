@Composable
fun TransactionManagementScreen(
    transactions: List<Transaction>,
    onFilterChange: (Filter) -> Unit,
    onExport: () -> Unit,
    onViewDetails: (Transaction) -> Unit
) {
    // Similar structure to UserManagementScreen
    // Add filters for date range, transaction type, amount range
    // Add bulk actions (export, delete, categorize)
    // Add search functionality
    // Show transaction statistics
}