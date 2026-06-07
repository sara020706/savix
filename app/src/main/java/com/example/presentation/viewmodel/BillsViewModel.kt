package com.example.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.errors.VaultException
import com.example.core.utils.NotificationService
import com.example.data.crypto.SessionManager
import com.example.data.repositories.AccountRepository
import com.example.data.repositories.BillRepository
import com.example.data.repositories.CategoryRepository
import com.example.data.repositories.SummaryRepository
import com.example.domain.models.Account
import com.example.domain.models.Bill
import com.example.domain.models.Category
import com.example.domain.models.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class BillsState {
    object Loading : BillsState()
    data class Success(
        val bills: List<Bill>,
        val accounts: List<Account>,
        val categories: List<Category>,
        val unpaidCount: Int,
        val totalUnpaidAmount: Double
    ) : BillsState()
    data class Error(val message: String) : BillsState()
}

/**
 * ViewModel managing active utility bills, automated recharge reminders, and EMI loan tracking.
 */
class BillsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<BillsState>(BillsState.Loading)
    val uiState: StateFlow<BillsState> = _uiState.asStateFlow()

    private val _filterType = MutableStateFlow("All") // "All" | "subscription" | "recharge" | "creditcard" | "loan" | "utility"
    val filterType: StateFlow<String> = _filterType.asStateFlow()

    fun updateFilter(type: String) {
        _filterType.value = type
        loadBills()
    }

    /**
     * Reads all bills, active loans, accounts, and categories to compute totals.
     */
    fun loadBills() {
        viewModelScope.launch {
            _uiState.value = BillsState.Loading
            try {
                val rawBills = BillRepository.loadBills()
                val accounts = AccountRepository.loadAccounts()
                val categories = CategoryRepository.loadCategories()

                // Filter by tab type
                val filtered = if (_filterType.value == "All") {
                    rawBills
                } else {
                    rawBills.filter { it.type.lowercase().trim() == _filterType.value.lowercase().trim() }
                }

                // Compute total unpaid statistics
                val unpaidList = rawBills.filter { it.status.lowercase() == "unpaid" || it.status.lowercase() == "overdue" }
                val unpaidCount = unpaidList.size
                val totalUnpaidSum = unpaidList.sumOf { it.amount }

                _uiState.value = BillsState.Success(
                    bills = filtered,
                    accounts = accounts,
                    categories = categories,
                    unpaidCount = unpaidCount,
                    totalUnpaidAmount = totalUnpaidSum
                )
            } catch (e: Exception) {
                _uiState.value = BillsState.Error("Failed to load bills sheet: ${e.message}")
            }
        }
    }

    /**
     * Executes atomic bill payment:
     * Constructs a Transaction on behalf of this bill, launches the Write pipeline, and forces status update.
     */
    fun markBillAsPaid(bill: Bill, payAccountId: String) {
        viewModelScope.launch {
            try {
                val apiDateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val utcTimeFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                val todayStr = apiDateFormatter.format(Date())
                val utcStr = utcTimeFormatter.format(Date())

                // 1. Create a matching transaction debit representation
                val tx = Transaction(
                    id = UUID.randomUUID().toString(),
                    amount = bill.amount,
                    type = "debit",
                    mode = "upi",
                    merchant = bill.name,
                    description = "Bill payment: ${bill.name}",
                    notes = "Marked as paid from bills manager.",
                    accountId = payAccountId,
                    categoryId = bill.categoryId,
                    date = todayStr,
                    createdAt = utcStr
                )

                // 2. Determine advanced bill parameters if recurring, otherwise mark paid
                val updatedBill = if (bill.recurring.lowercase() != "onetime") {
                    val nextDueDate = BillRepository.scheduleNextOccurrence(
                        bill.dueDate, bill.recurring, bill.dayOfMonth
                    )
                    val newRemainingEmis = bill.remainingEmis?.let { it - 1 }
                    val newStatus = if (newRemainingEmis != null && newRemainingEmis <= 0) "paid" else "unpaid"
                    bill.copy(
                        dueDate = nextDueDate,
                        status = newStatus,
                        linkedTransactionId = tx.id,
                        remainingEmis = newRemainingEmis?.coerceAtLeast(0)
                    )
                } else {
                    bill.copy(
                        status = "paid",
                        linkedTransactionId = tx.id
                    )
                }

                // 3. Commit transaction and update bill link atomically in repository
                SummaryRepository.writeTransaction(transaction = tx, updatedBill = updatedBill)

                // 4. Reload list
                loadBills()
            } catch (e: Exception) {
                _uiState.value = BillsState.Error("Bill settlement failed: ${e.message}")
            }
        }
    }

    /**
     * Saves a brand new bill configuration inside our encrypted stack.
     */
    fun addBill(
        name: String,
        type: String,
        amount: Double,
        dueDate: String,
        dayOfMonth: Int,
        recurring: String,
        accountId: String,
        categoryId: String,
        principal: Double? = null,
        interestRate: Double? = null,
        tenureMonths: Int? = null,
        emiAmount: Double? = null,
        remainingEmis: Int? = null,
        lender: String? = null
    ) {
        viewModelScope.launch {
            _uiState.value = BillsState.Loading
            try {
                val bills = BillRepository.loadBills().toMutableList()
                val utcTimeFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                val utcStr = utcTimeFormatter.format(Date())

                val newBill = Bill(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    type = type,
                    amount = amount,
                    dueDate = dueDate,
                    dayOfMonth = dayOfMonth,
                    recurring = recurring,
                    status = "unpaid",
                    accountId = accountId,
                    categoryId = categoryId,
                    createdAt = utcStr,
                    principal = principal,
                    interestRate = interestRate,
                    tenureMonths = tenureMonths,
                    emiAmount = emiAmount,
                    remainingEmis = remainingEmis,
                    lender = lender
                )

                bills.add(newBill)
                BillRepository.saveBills(bills)
                
                // Recalculate summary.enc since we added a bill which may appear in upcoming bills
                SummaryRepository.generateAndSaveNewSummary()

                loadBills()
            } catch (e: Exception) {
                _uiState.value = BillsState.Error("Failed to add bill node: ${e.message}")
            }
        }
    }

    /**
     * Updates an existing bill's configuration and reschedules notifications if due date changed.
     */
    fun editBill(context: Context, updatedBill: Bill) {
        viewModelScope.launch {
            _uiState.value = BillsState.Loading
            try {
                val bills = BillRepository.loadBills().map {
                    if (it.id == updatedBill.id) updatedBill else it
                }
                BillRepository.saveBills(bills)

                // Reschedule notification for the updated bill
                NotificationService.cancelForBill(updatedBill.id)
                // Summary recalc since upcoming bills may have changed
                SummaryRepository.generateAndSaveNewSummary()

                loadBills()
            } catch (e: Exception) {
                _uiState.value = BillsState.Error("Failed to update bill: ${e.message}")
            }
        }
    }

    fun deleteBill(context: Context, billId: String) {
        viewModelScope.launch {
            try {
                val key = SessionManager.getActiveKey()
                NotificationService.cancelForBill(billId)
                BillRepository.deleteBill(context, billId, key)
                loadBills()
            } catch (e: VaultException) {
                _uiState.value = BillsState.Error(e.message ?: "Delete failed")
            }
        }
    }
}
