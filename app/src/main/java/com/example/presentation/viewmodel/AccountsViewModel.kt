package com.example.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repositories.AccountRepository
import com.example.data.repositories.SummaryRepository
import com.example.domain.models.Account
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed class AccountsState {
    object Loading : AccountsState()
    data class Success(val accounts: List<Account>) : AccountsState()
    data class Error(val message: String) : AccountsState()
}

/**
 * ViewModel managing user holdings, credit capacities, and sparkline trends.
 */
class AccountsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<AccountsState>(AccountsState.Loading)
    val uiState: StateFlow<AccountsState> = _uiState.asStateFlow()

    /**
     * Reads account nodes from accounts.enc.
     */
    fun loadAccounts() {
        viewModelScope.launch {
            _uiState.value = AccountsState.Loading
            try {
                val accounts = AccountRepository.loadAccounts()
                _uiState.value = AccountsState.Success(accounts)
            } catch (e: Exception) {
                _uiState.value = AccountsState.Error("Failed to query accounts: ${e.message}")
            }
        }
    }

    /**
     * Appends a brand new financial account (cash vault, bank node, wallet).
     */
    fun addAccount(name: String, type: String, balance: Double, creditLimit: Double? = null, billGen: Int? = null, dueIdx: Int? = null, description: String? = null) {
        viewModelScope.launch {
            _uiState.value = AccountsState.Loading
            try {
                val accounts = AccountRepository.loadAccounts().toMutableList()
                val utcTimeFormatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                val utcStr = utcTimeFormatter.format(Date())

                val newAcc = Account(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    type = type,
                    balance = balance,
                    creditLimit = creditLimit,
                    billGenerationDate = billGen,
                    dueDate = dueIdx,
                    description = description,
                    createdAt = utcStr
                )

                accounts.add(newAcc)
                AccountRepository.saveAccounts(accounts)

                // Rebuild aggregates summary
                SummaryRepository.generateAndSaveNewSummary()

                loadAccounts()
            } catch (e: Exception) {
                _uiState.value = AccountsState.Error("Failed to instantiate account model: ${e.message}")
            }
        }
    }

    /**
     * Overrides and saves edits to an existing account.
     */
    fun editAccount(id: String, newName: String, newBalance: Double, creditLimit: Double? = null, description: String? = null) {
        viewModelScope.launch {
            _uiState.value = AccountsState.Loading
            try {
                val accounts = AccountRepository.loadAccounts().map { acc ->
                    if (acc.id == id) {
                        acc.copy(
                            name = newName,
                            balance = newBalance,
                            creditLimit = creditLimit ?: acc.creditLimit,
                            description = description ?: acc.description
                        )
                    } else {
                        acc
                    }
                }
                AccountRepository.saveAccounts(accounts)

                // Rebuild aggregates summary
                SummaryRepository.generateAndSaveNewSummary()

                loadAccounts()
            } catch (e: Exception) {
                _uiState.value = AccountsState.Error("Failed to mutate account: ${e.message}")
            }
        }
    }

    fun deleteAccount(context: Context, accountId: String) {
        viewModelScope.launch {
            try {
                val key = com.example.data.crypto.SessionManager.getActiveKey()
                AccountRepository.deleteAccount(context, accountId, key)
                loadAccounts()
            } catch (e: com.example.core.errors.VaultException) {
                when (e.type) {
                    com.example.core.errors.VaultExceptionType.OPERATION_NOT_ALLOWED ->
                        _uiState.value = AccountsState.Error(
                            "Cannot delete — account has existing transactions or bills. " +
                            "Delete all transactions from this account first."
                        )
                    else ->
                        _uiState.value = AccountsState.Error(
                            e.message ?: "Delete failed"
                        )
                }
            }
        }
    }

    fun checkAccountSafeToDelete(context: Context, accountId: String): Boolean {
        return try {
            val key = com.example.data.crypto.SessionManager.getActiveKey()
            !AccountRepository.hasTransactionsOrBills(context, accountId, key)
        } catch (e: Exception) {
            false
        }
    }
}
