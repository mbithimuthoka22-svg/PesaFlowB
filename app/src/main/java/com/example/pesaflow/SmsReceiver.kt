package com.example.pesaflow

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.pesaflow.data.database.DatabaseProvider
import com.example.pesaflow.data.repository.TransactionRepository
import com.example.pesaflow.util.SmsTransactionParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        Log.d("SmsReceiver", "onReceive called with action: ${intent.action}")
        
        if (Telephony.Sms.Intents.SMS_RECEIVED_ACTION == intent.action) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            Log.d("SmsReceiver", "Received ${messages.size} SMS message(s)")
            
            if (messages.isEmpty()) {
                Log.w("SmsReceiver", "No messages extracted from intent")
                return
            }
            
            for (message in messages) {
                val smsBody = message.messageBody
                val sender = message.originatingAddress
                
                if (smsBody.isNullOrBlank()) {
                    Log.w("SmsReceiver", "SMS body is null or blank, sender: $sender")
                    continue
                }
                
                Log.d("SmsReceiver", "Processing SMS from: $sender")
                Log.d("SmsReceiver", "SMS body (first 200 chars): ${smsBody.take(200)}")
                
                // Save transaction to database
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        // Get current user ID first
                        val userId = com.example.pesaflow.util.AuthManager.getLoggedInUserId(context)
                        Log.d("SmsReceiver", "Current user ID: $userId")
                        
                        if (userId != null) {
                            // Parse transaction from SMS with userId
                            val transaction = SmsTransactionParser.parseTransaction(smsBody, userId)
                            
                            if (transaction != null) {
                                val database = DatabaseProvider.getDatabase(context)
                                val repository = TransactionRepository(database.transactionDao())
                                repository.insertTransaction(transaction)
                                Log.d("SmsReceiver", "✓ Transaction saved successfully: ${transaction.type.name} - ${transaction.description} - KES ${transaction.amount}")
                            } else {
                                Log.d("SmsReceiver", "✗ SMS ignored (not M-Pesa or parsing failed)")
                                Log.d("SmsReceiver", "Full SMS body: $smsBody")
                            }
                        } else {
                            Log.w("SmsReceiver", "No user logged in, skipping transaction")
                        }
                    } catch (e: Exception) {
                        Log.e("SmsReceiver", "Error processing SMS: ${e.message}", e)
                        e.printStackTrace()
                    }
                }
            }
        } else {
            Log.d("SmsReceiver", "Intent action does not match SMS_RECEIVED_ACTION")
        }
    }
}


