package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repositories.AccountRepository
import com.example.data.repositories.CategoryRepository
import com.example.data.repositories.TransactionRepository
import com.example.domain.models.Account
import com.example.domain.models.Category
import com.example.domain.models.Transaction
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.data.crypto.SessionManager
import com.example.data.repositories.SummaryRepository
import com.example.data.repositories.BillRepository
import com.example.core.errors.VaultException

sealed class TransactionsState {
    object Loading : TransactionsState()
    data class Success(
        val transactions: List<Transaction>,
        val accounts: List<Account>,
        val categories: List<Category>
    ) : TransactionsState()
    data class Error(val message: String) : TransactionsState()
}

/**
 * ViewModel governing transaction list filtering, text searches, and monthly lazy loading.
 */
class TransactionsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<TransactionsState>(TransactionsState.Loading)
    val uiState: StateFlow<TransactionsState> = _uiState.asStateFlow()

    // Filter properties
    private val _selectedMonth = MutableStateFlow(java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1)
    val selectedMonth: StateFlow<Int> = _selectedMonth.asStateFlow()

    private val _selectedYear = MutableStateFlow(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
    val selectedYear: StateFlow<Int> = _selectedYear.asStateFlow()

    private val _selectedAccountId = MutableStateFlow<String?>(null)
    val selectedAccountId: StateFlow<String?> = _selectedAccountId.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _selectedType = MutableStateFlow<String?>(null) // "debit" | "credit"
    val selectedType: StateFlow<String?> = _selectedType.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /**
     * Re-queries transaction streams applying selected filters.
     */
    fun loadTransactions() {
        viewModelScope.launch {
            _uiState.value = TransactionsState.Loading
            try {
                val accounts = AccountRepository.loadAccounts()
                val categories = CategoryRepository.loadCategories()
                val rawTransactions = TransactionRepository.loadMonthlyTransactions(
                    _selectedYear.value,
                    _selectedMonth.value
                )

                // Apply on-device memory filtrations
                var filtered = rawTransactions

                // Search query matching
                val query = _searchQuery.value.trim().lowercase()
                if (query.isNotEmpty()) {
                    filtered = filtered.filter { tx ->
                        tx.merchant.lowercase().contains(query) ||
                                tx.description.lowercase().contains(query) ||
                                (tx.notes?.lowercase()?.contains(query) == true)
                    }
                }

                // Account match
                _selectedAccountId.value?.let { accId ->
                    filtered = filtered.filter { it.accountId == accId }
                }

                // Category match
                _selectedCategoryId.value?.let { catId ->
                    filtered = filtered.filter { it.categoryId == catId }
                }

                // Debit/Credit toggle
                _selectedType.value?.let { type ->
                    filtered = filtered.filter { it.type.equals(type, ignoreCase = true) }
                }

                // Sort transactions chronically (Latest first)
                filtered = filtered.sortedWith(compareByDescending<Transaction> { it.date }
                    .thenByDescending { it.createdAt })

                _uiState.value = TransactionsState.Success(filtered, accounts, categories)
            } catch (e: Exception) {
                _uiState.value = TransactionsState.Error("Failed to fetch logs: ${e.message}")
            }
        }
    }

    fun changeMonth(month: Int) {
        _selectedMonth.value = month
        loadTransactions()
    }

    fun changeYear(year: Int) {
        _selectedYear.value = year
        loadTransactions()
    }

    fun filterByAccount(accountId: String?) {
        _selectedAccountId.value = accountId
        loadTransactions()
    }

    fun filterByCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
        loadTransactions()
    }

    fun filterByType(type: String?) {
        _selectedType.value = type
        loadTransactions()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        loadTransactions()
    }

    /**
     * Helper to clear filters back to base.
     */
    fun clearAllFilters() {
        _selectedAccountId.value = null
        _selectedCategoryId.value = null
        _selectedType.value = null
        _searchQuery.value = ""
        loadTransactions()
    }

    fun deleteTransaction(context: Context, transactionId: String) {
        viewModelScope.launch {
            try {
                val key = SessionManager.getActiveKey()
                TransactionRepository.deleteTransaction(context, transactionId, key)
                loadTransactions()
                SummaryRepository.loadSummary()
            } catch (e: VaultException) {
                _uiState.value = TransactionsState.Error(e.message ?: "Delete failed")
            }
        }
    }

    fun editTransaction(
        context: Context,
        oldTx: Transaction,
        newTx: Transaction
    ) {
        viewModelScope.launch {
            _uiState.value = TransactionsState.Loading
            try {
                val accountsWithReverted = AccountRepository.loadAccounts().map { acc ->
                    if (acc.id == oldTx.accountId) {
                        val adjustment = if (oldTx.type.equals("credit", ignoreCase = true)) {
                            -oldTx.amount
                        } else {
                            oldTx.amount
                        }
                        acc.copy(balance = acc.balance + adjustment)
                    } else {
                        acc
                    }
                }
                
                val accountsWithNew = accountsWithReverted.map { acc ->
                    if (acc.id == newTx.accountId) {
                        val adjustment = if (newTx.type.equals("credit", ignoreCase = true)) {
                            newTx.amount
                        } else {
                            -newTx.amount
                        }
                        acc.copy(balance = acc.balance + adjustment)
                    } else {
                        acc
                    }
                }
                AccountRepository.saveAccounts(accountsWithNew)

                val oldDateParts = oldTx.date.split("-")
                val oldYear = oldDateParts[0].toIntOrNull() ?: 2026
                val oldMonth = oldDateParts[1].toIntOrNull() ?: 6
                
                val oldMonthlyList = TransactionRepository.loadMonthlyTransactions(oldYear, oldMonth).toMutableList()
                oldMonthlyList.removeAll { it.id == oldTx.id }
                TransactionRepository.saveMonthlyTransactions(oldYear, oldMonth, oldMonthlyList)

                val newDateParts = newTx.date.split("-")
                val newYear = newDateParts[0].toIntOrNull() ?: 2026
                val newMonth = newDateParts[1].toIntOrNull() ?: 6
                
                val newMonthlyList = TransactionRepository.loadMonthlyTransactions(newYear, newMonth).toMutableList()
                newMonthlyList.removeAll { it.id == newTx.id }
                newMonthlyList.add(newTx)
                TransactionRepository.saveMonthlyTransactions(newYear, newMonth, newMonthlyList)

                val bills = BillRepository.loadBills()
                val linkedBill = bills.find { it.linkedTransactionId == oldTx.id }
                if (linkedBill != null) {
                    val updatedBills = bills.map { bill ->
                        if (bill.id == linkedBill.id) {
                            bill.copy(
                                amount = newTx.amount,
                                accountId = newTx.accountId,
                                categoryId = newTx.categoryId,
                                name = newTx.merchant,
                                linkedTransactionId = newTx.id
                            )
                        } else {
                            bill
                        }
                    }
                    BillRepository.saveBills(updatedBills)
                }

                SummaryRepository.generateAndSaveNewSummary()
                loadTransactions()
            } catch (e: Exception) {
                _uiState.value = TransactionsState.Error("Failed to edit transaction: ${e.message}")
            }
        }
    }
}
