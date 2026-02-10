package com.example.pesaflow.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pesaflow.data.model.BillReminder
import com.example.pesaflow.data.model.RecurringInterval
import com.example.pesaflow.ui.viewmodel.BillReminderViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillReminderScreen(
    billReminderViewModel: BillReminderViewModel,
    onNavigateBack: () -> Unit
) {
    val billReminders by billReminderViewModel.billReminders.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bill Reminders") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (billReminders.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No bill reminders added yet")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(billReminders) { reminder ->
                        BillReminderItem(
                            reminder = reminder,
                            onMarkAsPaid = { billReminderViewModel.markAsPaid(reminder) },
                            onDelete = { billReminderViewModel.deleteBillReminder(reminder) }
                        )
                    }
                }
            }
        }
    }
    
    if (showAddDialog) {
        AddBillReminderDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, description, amount, dueDate, isRecurring, recurringInterval, reminderDaysBefore ->
                billReminderViewModel.addBillReminder(
                    title, description, amount, dueDate, isRecurring, recurringInterval, reminderDaysBefore
                )
                showAddDialog = false
            }
        )
    }
}

@Composable
fun BillReminderItem(
    reminder: BillReminder,
    onMarkAsPaid: () -> Unit,
    onDelete: () -> Unit
) {
    val formatter = NumberFormat.getCurrencyInstance(Locale.getDefault())
    val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val dueDate = Date(reminder.dueDate)
    val isOverdue = !reminder.isPaid && reminder.dueDate < System.currentTimeMillis()
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (reminder.isPaid)
                MaterialTheme.colorScheme.surfaceVariant
            else if (isOverdue)
                MaterialTheme.colorScheme.errorContainer
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                reminder.description?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Text(
                    text = "Amount: ${formatter.format(reminder.amount)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Due: ${dateFormatter.format(dueDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                if (reminder.isRecurring) {
                    Text(
                        text = "Recurring: ${reminder.recurringInterval?.name}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (reminder.isPaid) {
                    Text(
                        text = "Paid",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row {
                if (!reminder.isPaid) {
                    IconButton(onClick = onMarkAsPaid) {
                        Icon(Icons.Default.Check, contentDescription = "Mark as Paid")
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete")
                }
            }
        }
    }
}

@Composable
fun AddBillReminderDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String?, Double, Long, Boolean, RecurringInterval?, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDateText by remember { mutableStateOf("") }
    var isRecurring by remember { mutableStateOf(false) }
    var recurringInterval by remember { mutableStateOf<RecurringInterval?>(null) }
    var reminderDaysBefore by remember { mutableStateOf("3") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Bill Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDateText,
                    onValueChange = { dueDateText = it },
                    label = { Text("Due Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it }
                    )
                    Text("Recurring")
                }
                if (isRecurring) {
                    // Simple dropdown for recurring interval
                    Text("Recurring Interval: ${recurringInterval?.name ?: "Select"}")
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        RecurringInterval.values().forEach { interval ->
                            FilterChip(
                                selected = recurringInterval == interval,
                                onClick = { recurringInterval = interval },
                                label = { Text(interval.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reminderDaysBefore,
                    onValueChange = { reminderDaysBefore = it },
                    label = { Text("Remind Days Before") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amountValue = amount.toDoubleOrNull() ?: 0.0
                    val reminderDays = reminderDaysBefore.toIntOrNull() ?: 3
                    // Parse date (simple format: YYYY-MM-DD)
                    val dueDate = try {
                        val parts = dueDateText.split("-")
                        if (parts.size == 3) {
                            Calendar.getInstance().apply {
                                set(Calendar.YEAR, parts[0].toInt())
                                set(Calendar.MONTH, parts[1].toInt() - 1)
                                set(Calendar.DAY_OF_MONTH, parts[2].toInt())
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        } else {
                            System.currentTimeMillis()
                        }
                    } catch (e: Exception) {
                        System.currentTimeMillis()
                    }
                    onAdd(title, description.ifEmpty { null }, amountValue, dueDate, isRecurring, recurringInterval, reminderDays)
                }
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

