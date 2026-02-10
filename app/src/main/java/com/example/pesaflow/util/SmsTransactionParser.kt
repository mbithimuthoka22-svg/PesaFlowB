package com.example.pesaflow.util

import android.util.Log
import com.example.pesaflow.data.model.Transaction
import com.example.pesaflow.data.model.TransactionSource
import com.example.pesaflow.data.model.TransactionType

/**
 * PesaFlow SMS Parser
 * Specifically optimized for Kenyan M-Pesa formats to ensure automated tracking.
 */
object SmsTransactionParser {

    private val expenseKeywords = listOf(
        "paid", "sent", "withdrawn", "debited", "purchase", "payment",
        "transfer out", "withdrawal", "spent", "charged", "buy goods",
        "paybill", "till number", "airtime", "top up"
    )

    private val incomeKeywords = listOf(
        "received", "credited", "deposit", "transfer in", "salary",
        "payment received", "refund", "sent to you", "from"
    )

    /**
     * Main function called by the SmsReceiver.
     * Extracts data from the SMS and maps it to a Room Database Transaction entity.
     */
    fun parseTransaction(smsBody: String, userId: Long): Transaction? {
        val normalizedBody = smsBody.trim()
        Log.d("SmsParser", "Parsing SMS: ${normalizedBody.take(100)}...")

        // 1. Validate if it's an M-Pesa Message
        val isMpesa = isMpesaMessage(normalizedBody)
        Log.d("SmsParser", "Is M-Pesa message: $isMpesa")
        if (!isMpesa) {
            Log.d("SmsParser", "SMS rejected - not recognized as M-Pesa")
            return null // Ignore non-M-Pesa SMS
        }

        // 2. Extract Amount (The first KES amount in Safaricom SMS is the transacted value)
        val amount = extractMpesaAmount(normalizedBody)
        Log.d("SmsParser", "Extracted amount: $amount")
        if (amount == null) {
            Log.w("SmsParser", "Failed to extract amount from SMS")
            return null
        }

        // 3. Determine Transaction Type (Income vs Expense)
        val type = determineTransactionType(normalizedBody, isMpesa = true)
        Log.d("SmsParser", "Transaction type: ${type.name}")

        // 4. Categorize based on keywords (Paybill, Till, Airtime)
        val category = extractCategory(normalizedBody, type, isMpesa = true)
        Log.d("SmsParser", "Category: $category")

        // 5. Create a clean description for the UI
        val description = createDescription(normalizedBody, type, isMpesa = true)
        Log.d("SmsParser", "Description: $description")

        val transaction = Transaction(
            userId = userId,
            amount = amount,
            type = type,
            category = category,
            description = description,
            source = TransactionSource.SMS,
            smsBody = smsBody,
            isProcessed = false
        )
        Log.d("SmsParser", "Transaction created successfully")
        return transaction
    }

    /**
     * Detects M-Pesa confirmation messages by looking for the 10-character
     * Reference ID followed by "Confirmed".
     */
    private fun isMpesaMessage(smsBody: String): Boolean {
        if (smsBody.isBlank()) return false
        
        val lowerBody = smsBody.lowercase()

        // Kenyan M-Pesa IDs: Starts with a letter, 10 chars total, followed by "Confirmed"
        // Example: "SAB1234567 Confirmed." - removed ^ to allow text before the reference
        val hasMpesaRef = Regex("[A-Z][A-Z0-9]{9}\\s+Confirmed", RegexOption.IGNORE_CASE).containsMatchIn(smsBody)

        // Check for M-Pesa keywords
        val hasMpesaKeyword = lowerBody.contains("mpesa") || lowerBody.contains("safaricom")
        val hasKes = lowerBody.contains("kes")
        val hasConfirmed = lowerBody.contains("confirmed")
        
        // Check for common M-Pesa transaction keywords
        val hasTransactionKeywords = lowerBody.contains("sent") || 
                                    lowerBody.contains("received") || 
                                    lowerBody.contains("paid") || 
                                    lowerBody.contains("withdraw") ||
                                    lowerBody.contains("balance")

        // Very flexible detection:
        // 1. Has the reference pattern (most reliable)
        // 2. Has M-Pesa keyword AND KES (very common pattern)
        // 3. Has confirmed AND KES (likely M-Pesa confirmation)
        // 4. Has M-Pesa keyword AND transaction keywords (fallback for edge cases)
        // 5. Has KES AND transaction keywords (very lenient fallback)
        val result = hasMpesaRef || 
                    (hasMpesaKeyword && hasKes) || 
                    (hasConfirmed && hasKes) || 
                    (hasMpesaKeyword && hasConfirmed) ||
                    (hasMpesaKeyword && hasTransactionKeywords) ||
                    (hasKes && hasTransactionKeywords && hasConfirmed)
        
        Log.d("SmsParser", "M-Pesa check - hasRef: $hasMpesaRef, hasKeyword: $hasMpesaKeyword, hasKes: $hasKes, hasConfirmed: $hasConfirmed, hasTxKeywords: $hasTransactionKeywords, result: $result")
        return result
    }

    /**
     * Captures the numeric amount following the "KES" currency identifier.
     */
    private fun extractMpesaAmount(smsBody: String): Double? {
        // Try multiple patterns to catch different formats
        // Pattern 1: KES 1,000.00 or KES1000.00
        var amountPattern = Regex("KES\\s*([\\d,]+(?:\\.\\d{2})?)", RegexOption.IGNORE_CASE)
        var match = amountPattern.find(smsBody)
        
        if (match != null) {
            try {
                val amountStr = match.groupValues[1].replace(",", "")
                val amount = amountStr.toDouble()
                Log.d("SmsParser", "Amount extracted with pattern 1: $amount")
                return amount
            } catch (e: Exception) {
                Log.w("SmsParser", "Failed to parse amount from pattern 1: ${e.message}")
            }
        }
        
        // Pattern 2: Just numbers with commas (KES might be separated)
        amountPattern = Regex("([\\d,]+(?:\\.\\d{2})?)\\s*KES", RegexOption.IGNORE_CASE)
        match = amountPattern.find(smsBody)
        
        if (match != null) {
            try {
                val amountStr = match.groupValues[1].replace(",", "")
                val amount = amountStr.toDouble()
                Log.d("SmsParser", "Amount extracted with pattern 2: $amount")
                return amount
            } catch (e: Exception) {
                Log.w("SmsParser", "Failed to parse amount from pattern 2: ${e.message}")
            }
        }
        
        // Pattern 3: Any number with 2 decimal places (common in M-Pesa)
        amountPattern = Regex("([\\d,]+\\.[\\d]{2})")
        match = amountPattern.find(smsBody)
        
        if (match != null) {
            try {
                val amountStr = match.groupValues[1].replace(",", "")
                val amount = amountStr.toDouble()
                Log.d("SmsParser", "Amount extracted with pattern 3: $amount")
                return amount
            } catch (e: Exception) {
                Log.w("SmsParser", "Failed to parse amount from pattern 3: ${e.message}")
            }
        }
        
        Log.w("SmsParser", "No amount pattern matched in SMS")
        return null
    }

    /**
     * Uses specific Safaricom verbs to identify the flow of money.
     */
    private fun determineTransactionType(smsBody: String, isMpesa: Boolean): TransactionType {
        val lowerBody = smsBody.lowercase()

        if (isMpesa) {
            return when {
                // Income wording
                lowerBody.contains("received") || (lowerBody.contains("from") && !lowerBody.contains("sent to")) ->
                    TransactionType.INCOME
                // Expense wording
                lowerBody.contains("sent") || lowerBody.contains("paid") ||
                        lowerBody.contains("withdraw") || lowerBody.contains("buy goods") ||
                        lowerBody.contains("airtime") ->
                    TransactionType.EXPENSE
                else -> TransactionType.EXPENSE
            }
        }

        val expenseCount = expenseKeywords.count { lowerBody.contains(it) }
        val incomeCount = incomeKeywords.count { lowerBody.contains(it) }
        return if (incomeCount > expenseCount) TransactionType.INCOME else TransactionType.EXPENSE
    }

    /**
     * Categorizes the transaction into Utilities, Shopping, or Transfers.
     */
    private fun extractCategory(smsBody: String, type: TransactionType, isMpesa: Boolean): String {
        val lowerBody = smsBody.lowercase()

        if (isMpesa) {
            return when {
                lowerBody.contains("paybill") -> "Utilities"
                lowerBody.contains("till number") || lowerBody.contains("buy goods") -> "Shopping"
                lowerBody.contains("airtime") || lowerBody.contains("top up") -> "Airtime"
                lowerBody.contains("withdraw") -> "Banking"
                lowerBody.contains("sent to") -> "Transfer"
                else -> if (type == TransactionType.INCOME) "Income" else "Other"
            }
        }
        return if (type == TransactionType.INCOME) "Income" else "Other"
    }

    /**
     * Generates a user-friendly description (e.g., "M-Pesa: Sent to JOHN DOE")
     * instead of showing the raw SMS block.
     */
    private fun createDescription(smsBody: String, type: TransactionType, isMpesa: Boolean): String {
        if (!isMpesa) return smsBody.take(50)

        val lowerBody = smsBody.lowercase()
        return when {
            lowerBody.contains("sent to") -> {
                val match = Regex("sent to ([A-Z\\s]+) on", RegexOption.IGNORE_CASE).find(smsBody)
                val name = match?.groupValues?.get(1)?.trim() ?: "Recipient"
                "M-Pesa: Sent to $name"
            }
            lowerBody.contains("received from") || lowerBody.contains("from") -> {
                val match = Regex("(?:received from|from) ([A-Z\\s]+) on", RegexOption.IGNORE_CASE).find(smsBody)
                val name = match?.groupValues?.get(1)?.trim() ?: "Sender"
                "M-Pesa: Received from $name"
            }
            lowerBody.contains("paid to") -> {
                val match = Regex("paid to ([A-Z\\s]+) on", RegexOption.IGNORE_CASE).find(smsBody)
                val name = match?.groupValues?.get(1)?.trim() ?: "Merchant"
                "M-Pesa: Paid to $name"
            }
            else -> "M-Pesa Transaction"
        }
    }
}