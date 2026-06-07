package com.example.data.repositories

import com.example.core.constants.StorageConstants
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.core.utils.DateFormatter
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.*
import java.util.Calendar
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Repository orchestrating dashboard metrics and driving the transactional write pipeline.
 * Ensures the ledger, balance sheets, bill trackers, and summary aggregation are written atomically together.
 */
object SummaryRepository {
    private val writeMutex = Mutex()

    /**
     * Loads the dashboard summary sheet. If summary.enc doesn't exist, derives it
     * from loaded accounts, bills, and transactions, writing the cache file atomically.
     */
    fun loadSummary(): Summary {
        val key = SessionManager.getActiveKey()
        if (!FileService.fileExists(StorageConstants.FILE_SUMMARY)) {
            return generateAndSaveNewSummary()
        }
        return try {
            val decryptedBytes = FileService.readEncrypted(StorageConstants.FILE_SUMMARY, key)
            val json = String(decryptedBytes, Charsets.UTF_8)
            MoshiHelper.fromJson<Summary>(json) ?: generateAndSaveNewSummary()
        } catch (e: Exception) {
            generateAndSaveNewSummary()
        }
    }

    /**
     * Commits summary file atomically to disk.
     */
    fun saveSummary(summary: Summary) {
        val key = SessionManager.getActiveKey()
        val json = MoshiHelper.toJson(summary)
        FileService.writeEncrypted(
            StorageConstants.FILE_SUMMARY,
            json.toByteArray(Charsets.UTF_8),
            key
        )
    }

    /**
     * Queries all files in the vault matching transactions_*.enc to aggregate and save a unified system summary state.
     */
    fun generateAndSaveNewSummary(): Summary {
        val accounts = AccountRepository.loadAccounts()
        val bills = BillRepository.loadBills()
        val categories = CategoryRepository.loadCategories()
        val allTx = loadAllTransactionsFromVault()

        val summary = recalculateSummary(accounts, bills, categories, allTx)
        saveSummary(summary)
        return summary
    }

    /**
     * Loads all transactions from all monthly chunk files on disk.
     */
    fun loadAllTransactionsFromVault(): List<Transaction> {
        val key = SessionManager.getActiveKey()
        val allTx = mutableListOf<Transaction>()
        try {
            val vaultDir = FileService.getVaultDirectory()
            val files = vaultDir.listFiles() ?: return emptyList()
            for (file in files) {
                if (file.name.startsWith("transactions_") && file.name.endsWith(".enc")) {
                    val decryptedBytes = FileService.readEncrypted(file.name, key)
                    val json = String(decryptedBytes, Charsets.UTF_8)
                    val txs = MoshiHelper.fromJsonList<Transaction>(json) ?: emptyList()
                    allTx.addAll(txs)
                }
            }
        } catch (e: Exception) {
            // Ignore
        }
        return allTx
    }

    /**
     * Re-aggregates transaction streams, calculating credit/debit balances,
     * net worth indexes, category spending caps, recent ledgers, and overdue notifications.
     */
    fun recalculateSummary(
        accounts: List<Account>,
        bills: List<Bill>,
        categories: List<Category>,
        allTransactions: List<Transaction>
    ): Summary {
        val currentMonthStr = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.US).format(java.util.Date())

        // 1. Rollup totals
        val totalBalances = mutableMapOf("cash" to 0.0, "bank" to 0.0, "upi" to 0.0, "credit" to 0.0)
        var netWorth = 0.0
        accounts.forEach { acc ->
            val type = acc.type.lowercase().trim()
            val bal = acc.balance
            totalBalances[type] = (totalBalances[type] ?: 0.0) + bal
            // Credit cards represent liabilities — subtract their outstanding balance from net worth
            if (type == "credit") {
                netWorth -= Math.abs(bal)
            } else {
                netWorth += bal
            }
        }

        // 2. Rollup Monthly volumes (YYYY-MM to debit/credit maps)
        val monthlyTotals = mutableMapOf<String, MonthlyTotal>()
        allTransactions.forEach { tx ->
            val dateKey = if (tx.date.length >= 7) tx.date.substring(0, 7) else currentMonthStr
            val currentTotal = monthlyTotals[dateKey] ?: MonthlyTotal(0.0, 0.0)
            if (tx.type.equals("debit", ignoreCase = true)) {
                monthlyTotals[dateKey] = currentTotal.copy(debit = currentTotal.debit + tx.amount)
            } else {
                monthlyTotals[dateKey] = currentTotal.copy(credit = currentTotal.credit + tx.amount)
            }
        }

        // 3. Rollup Category Limits (YYYY-MM to Category to SpentCap)
        val categoryTotals = mutableMapOf<String, MutableMap<String, CategorySpentCap>>()
        allTransactions.forEach { tx ->
            val dateKey = if (tx.date.length >= 7) tx.date.substring(0, 7) else currentMonthStr
            val monthMap = categoryTotals.getOrPut(dateKey) { mutableMapOf() }

            val matchCat = categories.find { it.id == tx.categoryId }
            val cap = matchCat?.budgetCap
            val currentSpentCap = monthMap[tx.categoryId] ?: CategorySpentCap(0.0, cap)

            if (tx.type.equals("debit", ignoreCase = true)) {
                monthMap[tx.categoryId] = currentSpentCap.copy(spent = currentSpentCap.spent + tx.amount)
            }
        }

        // 4. Prune Recent transactions (latest 10 entries)
        val sortedList = allTransactions.sortedWith(compareByDescending<Transaction> { it.date }
            .thenByDescending { it.createdAt })
        val top10 = sortedList.take(10)

        // 5. Select bills with impending due dates inside 7 days
        val upcomingBills = bills.filter { bill ->
            if (bill.status.equals("paid", ignoreCase = true)) return@filter false
            val remainingDays = getDaysRemaining(bill.dueDate)
            remainingDays in 0..7
        }

        val utcTimestamp = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date())

        return Summary(
            lastUpdated = utcTimestamp,
            totalBalances = totalBalances,
            netWorth = netWorth,
            monthlyTotals = monthlyTotals,
            categoryTotals = categoryTotals,
            recentTransactionIds = top10.map { it.id },
            recentTransactions = top10,
            upcomingBills = upcomingBills
        )
    }

    private fun getDaysRemaining(dueDateStr: String): Long {
        val parsed = DateFormatter.parseDateString(dueDateStr) ?: return 999L
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val target = Calendar.getInstance().apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diff = target.timeInMillis - today.timeInMillis
        return diff / (24 * 60 * 60 * 1000)
    }

    /**
     * The Write pipeline rule: Executes transaction write, updates balance of target account,
     * updates billing statuses when link is provided, and updates summary.enc cache atomically.
     */
    @Throws(VaultException::class)
    suspend fun writeTransaction(
        transaction: Transaction,
        linkedBillId: String? = null,
        updatedBill: Bill? = null
    ) {
        try {
            writeMutex.withLock {
                // Idempotency: reject duplicate transactions (same amount, account, merchant within 2s)
                val existingMonthTx = TransactionRepository.loadMonthlyTransactions(
                    transaction.date.split("-")[0].toIntOrNull() ?: 2026,
                    transaction.date.split("-")[1].toIntOrNull() ?: 6
                )
                val isDuplicate = existingMonthTx.any { existing ->
                    existing.id != transaction.id &&
                    existing.amount == transaction.amount &&
                    existing.accountId == transaction.accountId &&
                    existing.merchant == transaction.merchant &&
                    existing.createdAt.isNotEmpty() && transaction.createdAt.isNotEmpty() &&
                    kotlin.math.abs(
                        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
                            .let { fmt -> (fmt.parse(transaction.createdAt)?.time ?: 0L) - (fmt.parse(existing.createdAt)?.time ?: 0L) }
                    ) < 2000L
                }
                if (isDuplicate) return@withLock

                val dateParts = transaction.date.split("-")
                if (dateParts.size < 2) {
                    throw VaultException(
                        VaultExceptionType.UNKNOWN,
                        "Format of date parameter is invalid: ${transaction.date}"
                    )
                }
                val year = dateParts[0].toIntOrNull() ?: 2026
                val month = dateParts[1].toIntOrNull() ?: 6

                // A. Update monthly transaction chuck
                val monthlyList = TransactionRepository.loadMonthlyTransactions(year, month).toMutableList()
                monthlyList.removeAll { it.id == transaction.id } // Replace if existing
                monthlyList.add(transaction)
                TransactionRepository.saveMonthlyTransactions(year, month, monthlyList)

                // B. Increment or decrement account balances based on transaction type
                val accountStream = AccountRepository.loadAccounts().map { acc ->
                    if (acc.id == transaction.accountId) {
                        val adjustment = if (transaction.type.equals("credit", ignoreCase = true)) {
                            transaction.amount
                        } else {
                            -transaction.amount
                        }
                        acc.copy(balance = acc.balance + adjustment)
                    } else {
                        acc
                    }
                }
                AccountRepository.saveAccounts(accountStream)

                // C. Synchronize due status of bills if transaction is mapped to bills
                val billsStream = BillRepository.loadBills().map { bill ->
                    if (updatedBill != null && bill.id == updatedBill.id) {
                        updatedBill
                    } else if (bill.id == linkedBillId) {
                        bill.copy(status = "paid", linkedTransactionId = transaction.id)
                    } else {
                        bill
                    }
                }
                BillRepository.saveBills(billsStream)

                // D. Load and recalculate unified Aggregated Summaries
                val categories = CategoryRepository.loadCategories()

                // Build dynamic full active list to recalculate
                val dynamicAllTx = loadAllTransactionsFromVault().toMutableList()
                dynamicAllTx.removeAll { it.id == transaction.id }
                dynamicAllTx.add(transaction)

                val summaryResult = recalculateSummary(accountStream, billsStream, categories, dynamicAllTx)
                saveSummary(summaryResult)
            }
        } catch (e: Exception) {
            if (e is VaultException) throw e
            throw VaultException(
                VaultExceptionType.FILE_WRITE_FAILED,
                "Atomic transaction write pipeline suffered general failure: ${e.message}",
                e
            )
        }
    }
}
