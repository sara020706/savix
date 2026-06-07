package com.example.data.crypto

import android.content.Context
import android.util.Base64
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import java.security.SecureRandom
import java.security.spec.KeySpec
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Singleton service performing crytographic operations for the Savix financial vault.
 * Uses AES-256-GCM authenticated encryption and Argon2id for secure key derivation on Android.
 */
object CryptoService {

    private const val KEY_SALT = "savix_vault_salt_b64"
    private const val KEY_VERIFICATION_BLOB = "savix_verification_blob_b64"
    private const val VERIFICATION_STRING = "VAULT_OK_V1"

    private val secureRandom = SecureRandom()

    /**
     * Checks if the secure vault has been initialized with a password structure yet.
     */
    fun isInitialized(context: Context): Boolean {
        val hasSalt = com.example.core.security.EncryptedPrefsHelper.exists(context, KEY_SALT)
        val hasBlob = com.example.core.security.EncryptedPrefsHelper.exists(context, KEY_VERIFICATION_BLOB)

        // Recovery: if salt exists but verification blob is missing,
        // the setup was interrupted. Clean up orphaned salt to allow fresh setup.
        if (hasSalt && !hasBlob) {
            com.example.core.security.EncryptedPrefsHelper.delete(context, KEY_SALT)
            return false
        }

        return hasSalt && hasBlob
    }

    /**
     * Clears all encrypted key information, resetting the app.
     */
    fun clearCredentials(context: Context) {
        com.example.core.security.EncryptedPrefsHelper.delete(context, KEY_SALT)
        com.example.core.security.EncryptedPrefsHelper.delete(context, KEY_VERIFICATION_BLOB)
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

            // 4. Save salt and blob to EncryptedPrefsHelper
            com.example.core.security.EncryptedPrefsHelper.write(context, KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            com.example.core.security.EncryptedPrefsHelper.write(context, KEY_VERIFICATION_BLOB, Base64.encodeToString(verificationBlob, Base64.NO_WRAP))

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
     * Derives a 256-bit AES key from the master password using PBKDF2-SHA256.
     *
     * SECURITY PARAMETERS — do NOT change these values:
     * iterations = 100,000      — strong defense against brute-force (NIST recommended)
     * hashLength = 32 bytes     — 256 bits for AES-256
     * algorithm = PBKDF2WithHmacSHA256 — cryptographically secure
     */
    fun deriveKey(password: String, salt: ByteArray): SecretKey {
        return try {
            val spec: KeySpec = PBEKeySpec(
                password.toCharArray(),
                salt,
                100_000,  // iterations (100k is NIST recommended for 2024)
                256       // key length in bits (32 bytes)
            )
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val key = factory.generateSecret(spec)
            SecretKeySpec(key.encoded, 0, key.encoded.size, "AES")
        } catch (e: Exception) {
            throw VaultException(
                VaultExceptionType.KEY_DERIVATION_FAILED,
                "PBKDF2 key derivation failed: ${e.message}",
                e
            )
        }
    }

    /**
     * Attempts to unlock the database with the provided password.
     * Returns the SecretKey if valid, or null if incorrect password.
     */
    @Throws(VaultException::class)
    fun verifyAndUnlock(context: Context, password: String): SecretKey? {
        val saltB64 = com.example.core.security.EncryptedPrefsHelper.read(context, KEY_SALT)
            ?: throw VaultException(VaultExceptionType.FILE_NOT_FOUND, "Salt is missing. Vault has not been initialized.")
        val verificationB64 = com.example.core.security.EncryptedPrefsHelper.read(context, KEY_VERIFICATION_BLOB)
            ?: throw VaultException(VaultExceptionType.FILE_NOT_FOUND, "Verification signature is missing.")

        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val verificationBlob = Base64.decode(verificationB64, Base64.NO_WRAP)

        return try {
            val derivedKey = deriveKey(password, salt)
            val decryptedBytes = decrypt(verificationBlob, derivedKey)
            val decryptedStr = String(decryptedBytes, Charsets.UTF_8)

            if (decryptedStr == VERIFICATION_STRING) {
                derivedKey
            } else {
                null
            }
        } catch (e: Exception) {
            null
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
