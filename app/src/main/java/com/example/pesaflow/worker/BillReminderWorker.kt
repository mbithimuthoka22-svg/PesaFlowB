package com.example.pesaflow.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.pesaflow.data.database.DatabaseProvider
import com.example.pesaflow.data.repository.BillReminderRepository
import com.example.pesaflow.util.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.Calendar

class BillReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        return try {
            val database = DatabaseProvider.getDatabase(applicationContext)
            val billRepository = BillReminderRepository(database.billReminderDao())
            val userRepository = com.example.pesaflow.data.repository.UserRepository(database.userDao())
            
            // Get all users to check bills for each
            val users = userRepository.getAllUsers()
            
            val currentTime = System.currentTimeMillis()
            val calendar = Calendar.getInstance()
            
            // Check bills for each user
            for (user in users) {
                val unpaidBills = billRepository.getUnpaidBillReminders(user.id).first()
                
                for (bill in unpaidBills) {
                    val daysUntilDue = ((bill.dueDate - currentTime) / (1000 * 60 * 60 * 24)).toInt()
                    
                    // Check if reminder should be shown
                    if (daysUntilDue <= bill.reminderDaysBefore && daysUntilDue >= 0) {
                        val title = "Bill Reminder: ${bill.title}"
                        val message = "Your bill of ${bill.amount} is due in $daysUntilDue day(s)"
                        
                        NotificationHelper.showBillReminderNotification(
                            context = applicationContext,
                            title = title,
                            message = message,
                            notificationId = (bill.id + user.id * 10000).toInt() // Unique ID per user
                        )
                    }
                }
            }
            
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
