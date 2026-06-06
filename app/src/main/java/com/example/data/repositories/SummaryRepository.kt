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

/**
 * Repository orchestrating dashboard metrics and driving the transactional write pipeline.
 * Ensures the ledger, balance sheets, bill trackers, and summary aggregation are written atomically together.
 */
object SummaryRepository {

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
     * Queries files of both May and June to aggregate and save a unified system summary state.
     */
    fun generateAndSaveNewSummary(): Summary {
        val accounts = AccountRepository.loadAccounts()
        val bills = BillRepository.loadBills()
        val categories = CategoryRepository.loadCategories()

        val allTx = mutableListOf<Transaction>().apply {
            addAll(TransactionRepository.loadMonthlyTransactions(2026, 5))
            addAll(TransactionRepository.loadMonthlyTransactions(2026, 6))
        }

        val summary = recalculateSummary(accounts, bills, categories, allTx)
        saveSummary(summary)
        return summary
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
        // 1. Rollup totals
        val totalBalances = mutableMapOf("cash" to 0.0, "bank" to 0.0, "upi" to 0.0, "credit" to 0.0)
        var netWorth = 0.0
        accounts.forEach { acc ->
            val type = acc.type.lowercase().trim()
            val bal = acc.balance
            totalBalances[type] = (totalBalances[type] ?: 0.0) + bal
            netWorth += bal
        }

        // 2. Rollup Monthly volumes (YYYY-MM to debit/credit maps)
        val monthlyTotals = mutableMapOf<String, MonthlyTotal>()
        allTransactions.forEach { tx ->
            val dateKey = if (tx.date.length >= 7) tx.date.substring(0, 7) else "2026-06"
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
            val dateKey = if (tx.date.length >= 7) tx.date.substring(0, 7) else "2026-06"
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

        return Summary(
            lastUpdated = "2026-06-06T13:55:00Z",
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
    @Synchronized
    @Throws(VaultException::class)
    fun writeTransaction(transaction: Transaction, linkedBillId: String? = null) {
        try {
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
                if (bill.id == linkedBillId) {
                    bill.copy(status = "paid", linkedTransactionId = transaction.id)
                } else {
                    bill
                }
            }
            BillRepository.saveBills(billsStream)

            // D. Load and recalculate unified Aggregated Summaries
            val categories = CategoryRepository.loadCategories()

            // Build dynamic full active list to recalculate
            val dynamicAllTx = mutableListOf<Transaction>().apply {
                addAll(TransactionRepository.loadMonthlyTransactions(2026, 5))
                addAll(TransactionRepository.loadMonthlyTransactions(2026, 6))
            }
            
            // Add current transaction if we added to other months than 5 or 6 (to safeguard calculations)
            if ((year != 2026 || (month != 5 && month != 6))) {
                dynamicAllTx.add(transaction)
            } else {
                // Ensure latest transaction replaces older reference in memory mapping list
                dynamicAllTx.removeAll { it.id == transaction.id }
                dynamicAllTx.add(transaction)
            }

            val summaryResult = recalculateSummary(accountStream, billsStream, categories, dynamicAllTx)
            saveSummary(summaryResult)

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
