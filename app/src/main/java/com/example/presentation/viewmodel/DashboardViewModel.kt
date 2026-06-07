package com.example.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.crypto.SessionManager
import com.example.data.repositories.SummaryRepository
import com.example.domain.models.Summary
import com.example.domain.models.Transaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/**
 * States representing the lock checking and loading metrics dashboard.
 */
sealed class DashboardState {
    object Loading : DashboardState()
    data class Success(val summary: Summary) : DashboardState()
    data class Error(val message: String) : DashboardState()
}

/**
 * ViewModel feeding summary analytics to the primary Dashboard screen.
 */
class DashboardViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardState>(DashboardState.Loading)
    val uiState: StateFlow<DashboardState> = _uiState.asStateFlow()

    init {
        // Reload dashboard data whenever the session transitions from locked to unlocked
        viewModelScope.launch {
            SessionManager.isLocked
                .distinctUntilChanged()
                .filter { !it } // Only react when isLocked becomes false
                .collect {
                    loadDashboard()
                }
        }
    }

    /**
     * Triggers dynamic regeneration/loading of summary stats.
     */
    fun loadDashboard() {
        viewModelScope.launch {
            _uiState.value = DashboardState.Loading
            try {
                val summary = SummaryRepository.loadSummary()
                _uiState.value = DashboardState.Success(summary)
            } catch (e: Exception) {
                _uiState.value = DashboardState.Error(e.message ?: "Failed to read decrypted summary.")
            }
        }
    }

    /**
     * Executes atomic writes for user transactions, recalculates accounts, and updates state.
     */
    fun addTransaction(transaction: Transaction, linkedBillId: String? = null) {
        viewModelScope.launch {
            try {
                SummaryRepository.writeTransaction(transaction, linkedBillId)
                // Reload summary cache after write pipeline finishes
                val summary = SummaryRepository.loadSummary()
                _uiState.value = DashboardState.Success(summary)
            } catch (e: Exception) {
                _uiState.value = DashboardState.Error("Failed to save entry: ${e.message}")
            }
        }
    }
}
