package com.example.data.repositories

import com.example.core.constants.StorageConstants
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Transaction
import java.util.UUID

/**
 * Repository chunking transactions dynamically into monthly encrypted files.
 * Ensures we only query indices for active month tabs, minimizing memory-footprint.
 */
object TransactionRepository {

    // May 2026 default items matching the user's Indian Rupee budget profile
    private val seedTransactionsMay2026 = listOf(
        Transaction(
            id = "tx1",
            amount = 320.50,
            type = "debit",
            mode = "upi",
            merchant = "Swiggy",
            description = "Friday dinner",
            notes = "Shared with Rahul",
            tags = listOf("food", "social"),
            referenceNumber = "UPI123456789",
            accountId = "upi_account_id",
            categoryId = "category_food_id",
            date = "2026-05-31",
            createdAt = "2026-05-31T19:45:00Z"
        ),
        Transaction(
            id = "tx2",
            amount = 50000.00,
            type = "credit",
            mode = "netbanking",
            merchant = "HDFC Salary",
            description = "Monthly Corp Base Salary Payment",
            accountId = "bank_account_id",
            categoryId = "category_savings_id",
            date = "2026-05-30",
            createdAt = "2026-05-30T09:00:00Z"
        ),
        Transaction(
            id = "tx3",
            amount = 1500.00,
            type = "debit",
            mode = "card",
            merchant = "Amazon India",
            description = "Buy tech hardcover books",
            accountId = "credit_account_id",
            categoryId = "category_shopping_id",
            date = "2026-05-28",
            createdAt = "2026-05-28T15:20:00Z"
        ),
        Transaction(
            id = "tx4",
            amount = 8000.00,
            type = "debit",
            mode = "upi",
            merchant = "ICICI Card Pay",
            description = "Credit card outstanding payment",
            accountId = "bank_account_id",
            categoryId = "category_bills_id",
            date = "2026-05-15",
            createdAt = "2026-05-15T11:00:00Z"
        )
    )

    // June 2026 default seed items
    private val seedTransactionsJune2026 = listOf(
        Transaction(
            id = "tx5",
            amount = 120.00,
            type = "debit",
            mode = "cash",
            merchant = "Chai Tapri",
            description = "Evening tea and snacks",
            accountId = "cash_account_id",
            categoryId = "category_food_id",
            date = "2026-06-05",
            createdAt = "2026-06-05T17:30:00Z"
        ),
        Transaction(
            id = "tx6",
            amount = 2500.00,
            type = "debit",
            mode = "upi",
            merchant = "Shell Fuel",
            description = "Fuel up car petrol tank",
            accountId = "upi_account_id",
            categoryId = "category_transport_id",
            date = "2026-06-04",
            createdAt = "2026-06-04T12:15:00Z"
        )
    )

    /**
     * Resolves the list of transactions for a specific YYYY-MM period.
     * Seeds historical mock records for May and June 2026 if no local database exists yet.
     */
    fun loadMonthlyTransactions(year: Int, month: Int): List<Transaction> {
        val key = SessionManager.getActiveKey()
        val fileName = StorageConstants.getMonthlyTransactionsFileName(year, month)

        if (!FileService.fileExists(fileName)) {
            // Seed defaults for historical months
            if (year == 2026 && month == 5) {
                saveMonthlyTransactions(year, month, seedTransactionsMay2026)
                return seedTransactionsMay2026
            } else if (year == 2026 && month == 6) {
                saveMonthlyTransactions(year, month, seedTransactionsJune2026)
                return seedTransactionsJune2026
            }
            return emptyList()
        }

        return try {
            val decryptedBytes = FileService.readEncrypted(fileName, key)
            val json = String(decryptedBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Transaction>(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Encrypts and writes the transactions of a dynamic month back into its respective file chunk.
     */
    fun saveMonthlyTransactions(year: Int, month: Int, transactions: List<Transaction>) {
        val key = SessionManager.getActiveKey()
        val fileName = StorageConstants.getMonthlyTransactionsFileName(year, month)
        val json = MoshiHelper.toJsonList(transactions)
        FileService.writeEncrypted(fileName, json.toByteArray(Charsets.UTF_8), key)
    }

    /**
     * Helper to load ALL seeds from both May and June to initialize summaries correctly.
     */
    fun getAllSeedTransactions(): List<Transaction> {
        return seedTransactionsMay2026 + seedTransactionsJune2026
    }
}
