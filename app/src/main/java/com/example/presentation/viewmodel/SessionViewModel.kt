package com.example.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.data.crypto.CryptoService
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel orchestrating security constraints, vault access, and interactive state flows.
 */
class SessionViewModel : ViewModel() {

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    val isLocked: StateFlow<Boolean> = SessionManager.isLocked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _errorState = MutableStateFlow<String?>(null)
    val errorState: StateFlow<String?> = _errorState.asStateFlow()

    private val _successState = MutableStateFlow<String?>(null)
    val successState: StateFlow<String?> = _successState.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(false)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    private val _autoLockTimeoutMinutes = MutableStateFlow(2)
    val autoLockTimeoutMinutes: StateFlow<Int> = _autoLockTimeoutMinutes.asStateFlow()

    /**
     * Initializes base directories and security states.
     */
    fun initSecurityState(context: Context) {
        FileService.initialize(context)
        _isInitialized.value = CryptoService.isInitialized(context)

        // Read preferences for biometric or locks
        val prefs = context.getSharedPreferences("savix_user_prefs", Context.MODE_PRIVATE)
        _biometricEnabled.value = prefs.getBoolean("biometric_enabled", false)
        _autoLockTimeoutMinutes.value = prefs.getInt("autolock_minutes", 2)
        SessionManager.updateAutoLockTimeout(_autoLockTimeoutMinutes.value)
    }

    /**
     * Performs first-run master password creation, deriving initial key states.
     */
    fun setupMasterPassword(context: Context, pass: String): Boolean {
        _errorState.value = null
        if (pass.length < 8) {
            _errorState.value = "Master password must be at least 8 characters."
            return false
        }
        return try {
            val key = CryptoService.initializeWithPassword(context, pass)
            SessionManager.unlock(key)
            _isInitialized.value = true
            _successState.value = "Vault successfully initialized!"
            true
        } catch (e: VaultException) {
            _errorState.value = "Cryptological setup failed: ${e.message}"
            false
        }
    }

    /**
     * Verifies master password to unlock the encrypted dashboard.
     */
    fun unlockWithPassword(context: Context, pass: String): Boolean {
        _errorState.value = null
        return try {
            val key = CryptoService.verifyAndUnlock(context, pass)
            SessionManager.unlock(key)
            _errorState.value = null
            true
        } catch (e: VaultException) {
            _errorState.value = if (e.type == VaultExceptionType.INVALID_PASSWORD) {
                "Invalid password. Access denied."
            } else {
                "Verification error: ${e.message}"
            }
            false
        }
    }

    /**
     * Updates simulated/hardware biometric preferences.
     */
    fun toggleBiometric(context: Context, enabled: Boolean) {
        _biometricEnabled.value = enabled
        val prefs = context.getSharedPreferences("savix_user_prefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("biometric_enabled", enabled).apply()
    }

    /**
     * Updates and reschedule auto-lock timeout routines.
     */
    fun updateAutoLockTimeout(context: Context, minutes: Int) {
        _autoLockTimeoutMinutes.value = minutes
        val prefs = context.getSharedPreferences("savix_user_prefs", Context.MODE_PRIVATE)
        prefs.edit().putInt("autolock_minutes", minutes).apply()
        SessionManager.updateAutoLockTimeout(minutes)
    }

    /**
     * Resets any active cryptographic key memory handles, manually locking app.
     */
    fun manualLock() {
        SessionManager.lock()
    }

    /**
     * Erases all security vectors, resetting the application.
     */
    fun clearAllData(context: Context) {
        _errorState.value = null
        try {
            SessionManager.lock()
            CryptoService.clearCredentials(context)
            FileService.clearAllVaultData()

            val prefs = context.getSharedPreferences("savix_user_prefs", Context.MODE_PRIVATE)
            prefs.edit().clear().apply()

            _isInitialized.value = false
            _successState.value = "All secure data wiped successfully."
        } catch (e: Exception) {
            _errorState.value = "Data wipe collapsed: ${e.message}"
        }
    }

    fun clearErrors() {
        _errorState.value = null
    }

    fun clearSuccessMessage() {
        _successState.value = null
    }

    /**
     * Triggers active lock timers, keeping key refreshed on click.
     */
    fun tapUserActivity() {
        SessionManager.resetLockTimer()
    }
}
