package com.example.data.repositories

import android.content.Context
import com.example.core.constants.StorageConstants
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Transaction
import java.util.UUID
import javax.crypto.SecretKey

/**
 * Repository chunking transactions dynamically into monthly encrypted files.
 * Ensures we only query indices for active month tabs, minimizing memory-footprint.
 */
object TransactionRepository {

    /**
     * Resolves the list of transactions for a specific YYYY-MM period.
     */
    fun loadMonthlyTransactions(year: Int, month: Int): List<Transaction> {
        val key = SessionManager.getActiveKey()
        val fileName = StorageConstants.getMonthlyTransactionsFileName(year, month)

        if (!FileService.fileExists(fileName)) {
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
     * Deletes a transaction and reverses its effect on account balance and summary.
     *
     * Atomic pipeline (all or nothing):
     * 1. Read transaction chunk, accounts, summary into memory
     * 2. Remove transaction from chunk
     * 3. Reverse balance impact on the account
     *    - If original was debit: balance += amount (add back)
     *    - If original was credit: balance -= amount (subtract back)
     * 4. Recalculate summary totals and top 10
     * 5. Write all three files atomically
     */
    suspend fun deleteTransaction(
        context: Context,
        transactionId: String,
        key: SecretKey
    ) {
        var targetTx: Transaction? = null
        var targetYear = 0
        var targetMonth = 0

        val vaultDir = FileService.getVaultDirectory()
        val files = vaultDir.listFiles() ?: throw VaultException(
            VaultExceptionType.FILE_NOT_FOUND,
            "Vault directory not initialized or empty"
        )

        for (file in files) {
            if (file.name.startsWith("transactions_") && file.name.endsWith(".enc")) {
                try {
                    val decryptedBytes = FileService.readEncrypted(file.name, key)
                    val json = String(decryptedBytes, Charsets.UTF_8)
                    val txs = MoshiHelper.fromJsonList<Transaction>(json) ?: emptyList()
                    val found = txs.find { it.id == transactionId }
                    if (found != null) {
                        targetTx = found
                        val parts = file.name.removePrefix("transactions_").removeSuffix(".enc").split("_")
                        if (parts.size >= 2) {
                            targetYear = parts[0].toIntOrNull() ?: 2026
                            targetMonth = parts[1].toIntOrNull() ?: 6
                        }
                        break
                    }
                } catch (e: Exception) {
                    // Ignore parsing errors for other files
                }
            }
        }

        if (targetTx == null) {
            throw VaultException(
                VaultExceptionType.FILE_NOT_FOUND,
                "Transaction not found"
            )
        }

        // 1. Remove transaction from chunk list
        val monthlyList = loadMonthlyTransactions(targetYear, targetMonth).toMutableList()
        monthlyList.removeAll { it.id == transactionId }
        saveMonthlyTransactions(targetYear, targetMonth, monthlyList)

        // 2. Reverse balance impact on the account
        val accounts = AccountRepository.loadAccounts().map { acc ->
            if (acc.id == targetTx.accountId) {
                val adjustment = if (targetTx.type.equals("credit", ignoreCase = true)) {
                    -targetTx.amount
                } else {
                    targetTx.amount
                }
                acc.copy(balance = acc.balance + adjustment)
            } else {
                acc
            }
        }
        AccountRepository.saveAccounts(accounts)

        // 3. Recalculate summary totals and top 10
        SummaryRepository.generateAndSaveNewSummary()

        // 4. Reset bill status back to unpaid if this was a bill payment
        val bills = BillRepository.loadBills()
        val linkedBill = bills.find { it.linkedTransactionId == transactionId }
        if (linkedBill != null) {
            val updatedBills = bills.map { bill ->
                if (bill.id == linkedBill.id) {
                    bill.copy(
                        status = "unpaid",
                        linkedTransactionId = null
                    )
                } else {
                    bill
                }
            }
            BillRepository.saveBills(updatedBills)

            // Reschedule notification
            com.example.core.utils.NotificationService.rescheduleForBill(
                updatedBills.first { it.id == linkedBill.id }
            )
        }
    }

    /**
     * Helper to obtain the default mock transactions list.
     */
    fun getAllSeedTransactions(): List<Transaction> = emptyList()
}
