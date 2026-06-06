package com.example.data.crypto

import android.content.Context
import android.util.Base64
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Singleton service performing crytographic operations for the Savix financial vault.
 * Uses AES-256-GCM authenticated encryption and PBKDF2WithHmacSHA256 for secure key derivation on Android.
 */
object CryptoService {

    private const val PREFS_NAME = "savix_security_prefs"
    private const val KEY_SALT = "savix_vault_salt_b64"
    private const val KEY_VERIFICATION_BLOB = "savix_verification_blob_b64"
    private const val VERIFICATION_STRING = "VAULT_OK_V1"

    private const val KEY_LENGTH_BITS = 256
    private const val PBKDF2_ITERATIONS = 20000 // Balanced iterations for instant load + strong defense

    private val secureRandom = SecureRandom()

    /**
     * Checks if the secure vault has been initialized with a password structure yet.
     */
    fun isInitialized(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.contains(KEY_SALT) && prefs.contains(KEY_VERIFICATION_BLOB)
    }

    /**
     * Clears all encrypted key information, resetting the app.
     */
    fun clearCredentials(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }

    /**
     * Set up the vault with a new master password.
     */
    @Throws(VaultException::class)
    fun initializeWithPassword(context: Context, password: String): SecretKey {
        try {
            // 1. Generate 16 bytes of cryptographically secure random salt
            val salt = ByteArray(16)
            secureRandom.nextBytes(salt)

            // 2. Derive 256-bit key from password
            val derivedKey = deriveKey(password, salt)

            // 3. Encrypt validation payload "VAULT_OK_V1" using AES-256-GCM
            val validationBytes = VERIFICATION_STRING.toByteArray(Charsets.UTF_8)
            val verificationBlob = encrypt(validationBytes, derivedKey)

            // 4. Save salt and blob to SharedPreferences
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_VERIFICATION_BLOB, Base64.encodeToString(verificationBlob, Base64.NO_WRAP))
                .apply()

            return derivedKey
        } catch (e: Exception) {
            if (e is VaultException) throw e
            throw VaultException(
                VaultExceptionType.KEY_DERIVATION_FAILED,
                "Failed to initialize secure vault cryptography layers",
                e
            )
        }
    }

    /**
     * Derives a 256-bit SecretKey using PBKDF2 with HMAC-SHA256 from a given password.
     */
    @Throws(VaultException::class)
    fun deriveKey(password: String, salt: ByteArray): SecretKey {
        return try {
            val spec = PBEKeySpec(
                password.toCharArray(),
                salt,
                PBKDF2_ITERATIONS,
                KEY_LENGTH_BITS
            )
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val pbeKey = factory.generateSecret(spec)
            SecretKeySpec(pbeKey.encoded, "AES")
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.KEY_DERIVATION_FAILED,
                "Cryptographic derivative pipeline failed",
                e
            )
        }
    }

    /**
     * Attempts to unlock the database with the provided password.
     * Returns the SecretKey if valid, or throws a VaultException if failed.
     */
    @Throws(VaultException::class)
    fun verifyAndUnlock(context: Context, password: String): SecretKey {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saltB64 = prefs.getString(KEY_SALT, null)
            ?: throw VaultException(VaultExceptionType.FILE_NOT_FOUND, "Salt is missing. Vault has not been initialized.")
        val verificationB64 = prefs.getString(KEY_VERIFICATION_BLOB, null)
            ?: throw VaultException(VaultExceptionType.FILE_NOT_FOUND, "Verification signature is missing.")

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val verificationBlob = Base64.decode(verificationB64, Base64.NO_WRAP)

        try {
            val derivedKey = deriveKey(password, salt)
            val decryptedBytes = decrypt(verificationBlob, derivedKey)
            val decryptedStr = String(decryptedBytes, Charsets.UTF_8)

            if (decryptedStr == VERIFICATION_STRING) {
                return derivedKey
            } else {
                throw VaultException(VaultExceptionType.INVALID_PASSWORD, "Incorrect master password entered")
            }
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.INVALID_PASSWORD,
                "Unlock authorization failed: invalid credentials",
                e
            )
        }
    }

    /**
     * Encrypts plaintext bytes using AES-256-GCM.
     * Returns: 12-byte nonce prefixed to the MAC-tagged ciphertext.
     */
    @Throws(VaultException::class)
    fun encrypt(plaintext: ByteArray, key: SecretKey): ByteArray {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val nonce = ByteArray(12)
            secureRandom.nextBytes(nonce)
            val gcmSpec = GCMParameterSpec(128, nonce)
            cipher.init(Cipher.ENCRYPT_MODE, key, gcmSpec)

            val ciphertextAndTag = cipher.doFinal(plaintext)
            val result = ByteArray(nonce.size + ciphertextAndTag.size)

            System.arraycopy(nonce, 0, result, 0, nonce.size)
            System.arraycopy(ciphertextAndTag, 0, result, nonce.size, ciphertextAndTag.size)
            result
        } catch (e: java.security.GeneralSecurityException) {
            throw VaultException(
                VaultExceptionType.ENCRYPTION_FAILED,
                "AES block encryption pipeline collapsed",
                e
            )
        }
    }

    /**
     * Decrypts AES-256-GCM encrypted bytes.
     * Expects: [12-byte nonce][ciphertext_and_tag]
     */
    @Throws(VaultException::class)
    fun decrypt(encryptedBytes: ByteArray, key: SecretKey): ByteArray {
        if (encryptedBytes.size < 13) {
            throw VaultException(
                VaultExceptionType.DECRYPTION_FAILED,
                "Corrupt secure payload stream: size under minimum block limits"
            )
        }

        return try {
            val nonce = ByteArray(12)
            System.arraycopy(encryptedBytes, 0, nonce, 0, 12)

            val ciphertextAndTag = ByteArray(encryptedBytes.size - 12)
            System.arraycopy(encryptedBytes, 12, ciphertextAndTag, 0, ciphertextAndTag.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            val gcmSpec = GCMParameterSpec(128, nonce)
            cipher.init(Cipher.DECRYPT_MODE, key, gcmSpec)

            cipher.doFinal(ciphertextAndTag)
        } catch (e: java.security.GeneralSecurityException) {
            throw VaultException(
                VaultExceptionType.DECRYPTION_FAILED,
                "AES integrity decryption validation failed (MAC mismatch/tampering)",
                e
            )
        }
    }
}
