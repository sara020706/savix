package com.example.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType

/**
 * Secure key-value storage backed by Android Keystore via EncryptedSharedPreferences.
 *
 * SECURITY: All values encrypted with AES256-GCM before writing to
 * disk. Keys encrypted with AES256-SIV. Backed by Android Keystore
 * hardware key — inaccessible even on rooted devices without the
 * hardware key.
 *
 * Use this for: salt, verification blob, biometric password.
 * Never use raw SharedPreferences for security-sensitive data.
 */
object EncryptedPrefsHelper {

    private const val PREFS_FILE = "savix_secure_prefs"

    /**
     * Returns EncryptedSharedPreferences instance backed by
     * Android Keystore AES256-GCM master key.
     */
    private fun getPrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Writes a string value securely.
     * @throws VaultException if write fails
     */
    fun write(context: Context, key: String, value: String) {
        try {
            getPrefs(context).edit().putString(key, value).apply()
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.STORAGE_ERROR,
                "EncryptedPrefs write failed for key: $key",
                cause = e
            )
        }
    }

    /**
     * Reads a string value. Returns null if key does not exist.
     * @throws VaultException if read fails unexpectedly
     */
    fun read(context: Context, key: String): String? {
        return try {
            getPrefs(context).getString(key, null)
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.STORAGE_ERROR,
                "EncryptedPrefs read failed for key: $key",
                cause = e
            )
        }
    }

    /**
     * Returns true if the key exists in secure storage.
     */
    fun exists(context: Context, key: String): Boolean {
        return try {
            getPrefs(context).contains(key)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Deletes a single key from secure storage.
     */
    fun delete(context: Context, key: String) {
        try {
            getPrefs(context).edit().remove(key).apply()
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.STORAGE_ERROR,
                "EncryptedPrefs delete failed for key: $key",
                cause = e
            )
        }
    }

    /**
     * Clears ALL secure storage.
     * Use only for "Clear all data" in Settings.
     */
    fun clearAll(context: Context) {
        try {
            getPrefs(context).edit().clear().apply()
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.STORAGE_ERROR,
                "EncryptedPrefs clearAll failed",
                cause = e
            )
        }
    }
}
