package com.example.data.crypto

import android.content.Context
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.crypto.SecretKey

/**
 * Singleton managing active cryptographic key sessions in volatile RAM.
 * Does not write the session key to disk, ensuring auto-lock wiping and secure garbage collection.
 */
object SessionManager {

    private val _activeKey = MutableStateFlow<SecretKey?>(null)
    val activeKey: StateFlow<SecretKey?> = _activeKey

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked

    private val handler = Handler(Looper.getMainLooper())
    private var lockRunnable: Runnable? = null
    private var lockTimeoutMs: Long = 120_000L // Default auto-lock is 2 minutes (120,000 ms)

    /**
     * Stores the session key in memory and transitions lock status.
     */
    fun unlock(key: SecretKey) {
        _activeKey.value = key
        _isLocked.value = false
        resetLockTimer()
    }

    /**
     * Wipes any active key pointers from memory and locks the secure dashboard views.
     */
    fun lock() {
        _activeKey.value = null
        _isLocked.value = true
        cancelLockTimer()
    }

    /**
     * Resolves the current active key pointer. Throws if session is locked.
     */
    fun getActiveKey(): SecretKey {
        return _activeKey.value ?: throw IllegalStateException("Cryptographic key is currently locked in memory.")
    }

    /**
     * Resolves the current auto-lock duration in minutes.
     */
    fun getAutoLockTimeoutMinutes(): Int {
        return (lockTimeoutMs / 60000L).toInt()
    }
    fun updateAutoLockTimeout(minutes: Int) {
        lockTimeoutMs = minutes * 60 * 1000L
        resetLockTimer()
    }

    /**
     * Resets/postpones the auto-lock schedule.
     */
    fun resetLockTimer() {
        cancelLockTimer()
        if (_activeKey.value == null) return

        val task = Runnable {
            lock()
        }
        lockRunnable = task
        handler.postDelayed(task, lockTimeoutMs)
    }

    /**
     * Cancels any pending auto-lock routines.
     */
    fun cancelLockTimer() {
        lockRunnable?.let {
            handler.removeCallbacks(it)
        }
        lockRunnable = null
    }
}
