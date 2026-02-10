package com.example.pesaflow.util

import android.content.Context
import androidx.work.*
import com.example.pesaflow.worker.BillReminderWorker
import java.util.concurrent.TimeUnit

object WorkManagerHelper {
    
    fun scheduleBillReminderCheck(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
            .build()
        
        val periodicWorkRequest = PeriodicWorkRequestBuilder<BillReminderWorker>(
            1, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()
        
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "bill_reminder_check",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicWorkRequest
        )
    }
}


